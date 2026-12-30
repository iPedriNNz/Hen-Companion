package br.com.ps4companion.poc;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Segundo plano OPCIONAL (desligado por padrão, ligado só pelo
 * usuário em Configurações): foreground service com notificação
 * visível que mantém o processo vivo e, a cada 30 s, faz uma
 * única sonda leve ao payload JÁ consentido (mesma regra de
 * consentimento por versão da MainActivity: sem consentimento
 * atual + chave ligada, não sonda nada). Nunca envia payload
 * nem herda consentimento. Atualiza a
 * notificação com jogo/temperatura quando o payload responde e
 * dispara o alerta de superaquecimento respeitando a mesma
 * preferência e o mesmo cooldown de 30 min do app aberto.
 * No intervalo configurado (padrao 1 min, desligavel) faz
 * tambem uma checagem leve so da biblioteca
 * (so LIST das pastas de titulos via FTP; metadado/capa so de
 * titulo novo) e notifica titulo que apareceu no console,
 * comparando com a base persistida (KnownTitles). Nunca envia
 * payload; a checagem da biblioteca nao precisa de payload.
 * Desligar nas Configurações (ou no botão da notificação) para
 * o serviço na hora.
 */
public class KeepAliveService extends Service {

    public static final String ACTION_STOP =
            "br.com.ps4companion.poc.KEEP_ALIVE_STOP";
    public static final String ACTION_REPOST =
            "br.com.ps4companion.poc.KEEP_ALIVE_REPOST";
    private static final String CHANNEL_ID = "hen_companion_keepalive";
    private static final int NOTIFICATION_ID = 4310;
    private static final long POLL_MS = 30000;
    // Deve casar com MainActivity.PAYLOAD_CONSENT_VERSION:
    // consentimento é por versão do payload (0.5.4, inalterado).
    private static final String PAYLOAD_CONSENT_VERSION =
            "payload-0.5.4";

    private final Handler handler =
            new Handler(Looper.getMainLooper());
    // Executores SEPARADOS: a checagem leve da biblioteca (FTP,
    // pode demorar/contender com as sessoes do app) nao pode
    // bloquear a sonda que atualiza a notificacao — era a
    // notificacao presa em "Aguardando conexao" com o app
    // conectado e funcionando.
    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();
    private final ExecutorService libraryExecutor =
            Executors.newSingleThreadExecutor();
    private volatile boolean libraryCheckRunning = false;
    private long lastProbeFailLogMs = 0;
    private volatile boolean running = false;
    private long lastLibraryCheckMs = 0;
    private volatile String lastText = "";
    // Ultimo estado postado: start() repetido (cada connect/
    // onCreate do app) NAO reseta a notificacao pra
    // "aguardando" — reposta o estado atual e sonda ja.
    private volatile String lastTitle = "";
    private volatile String lastBody = "";
    private volatile String lastState = "";
    private volatile boolean pollRunning = false;
    private long lastPollErrorLogMs = 0;

    public static void start(Context context) {
        try {
            Intent intent = new Intent(context,
                    KeepAliveService.class);
            if (Build.VERSION.SDK_INT
                    >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent);
            } else {
                context.startService(intent);
            }
        } catch (Throwable e) {
            // startForegroundService fora da janela permitida
            // (app em fundo) lanca excecao: nunca derruba o app.
            ErrorLog.record(context, "background",
                    "keep-alive nao iniciou: "
                            + e.getClass().getSimpleName());
        }
    }

    public static void stop(Context context) {
        try {
            context.stopService(new Intent(context,
                    KeepAliveService.class));
        } catch (Throwable ignored) {}
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags,
                              int startId) {
        SharedPreferences prefs = getSharedPreferences(
                "ps4_companion", MODE_PRIVATE);
        if (intent != null
                && ACTION_STOP.equals(intent.getAction())) {
            prefs.edit().putBoolean("keep_alive_background",
                    false).apply();
            ActionLog.record(this, "background",
                    "segundo plano desligado pela notificacao");
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!prefs.getBoolean("keep_alive_background", false)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null
                && ACTION_REPOST.equals(intent.getAction())) {
            // Usuario limpou as notificacoes: no Android 14 a
            // persistente do foreground service pode ser
            // dispensada mesmo ongoing. Conectado, ela volta;
            // desconectado (waiting/no_payload) continua pausada.
            boolean disconnected = "waiting".equals(lastState)
                    || "no_payload".equals(lastState)
                    || lastState.isEmpty();
            ActionLog.record(this, "background",
                    "notificacao persistente dispensada; "
                            + (disconnected
                                    ? "desconectado, segue pausada"
                                    : "conectado, repostando"));
            if (disconnected) {
                // Servico segue sondando sem icone; startForeground
                // rapido e exigido por startForegroundService,
                // entao posta e pausa em seguida.
                try {
                    startForeground(NOTIFICATION_ID,
                            buildNotification(
                                    getString(R.string.keepalive_title),
                                    getString(R.string.keepalive_waiting)));
                    stopForeground(true);
                    NotificationManager nm = (NotificationManager)
                            getSystemService(NOTIFICATION_SERVICE);
                    if (nm != null) nm.cancel(NOTIFICATION_ID);
                } catch (Throwable ignored) {}
                if (!running) {
                    running = true;
                    handler.post(pollRunnable);
                }
                return START_STICKY;
            }
            lastText = ""; // forca repost mesmo sem mudanca
            updateNotification(lastTitle, lastBody, lastState);
            if (!running) {
                running = true;
                handler.post(pollRunnable);
            }
            return START_STICKY;
        }
        // A persistente absorve o "jogando agora": mata a
        // notificacao separada pra nao duplicar.
        try { new PlaytimeNotifier(this).clear(); }
        catch (Throwable ignored) {}
        // startForegroundService exige startForeground rapido
        // em TODA chamada, mesmo com o servico ja rodando —
        // mas repostando o estado ATUAL, nunca resetando pra
        // "aguardando" (era a notificacao presa/errada apos
        // cada reconexao do app).
        String title = lastTitle.isEmpty()
                ? getString(R.string.keepalive_title)
                : lastTitle;
        String body = lastBody.isEmpty()
                ? getString(R.string.keepalive_waiting)
                : lastBody;
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIFICATION_ID,
                        buildNotification(title, body),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
            } else {
                startForeground(NOTIFICATION_ID,
                        buildNotification(title, body));
            }
        } catch (Throwable e) {
            ErrorLog.record(this, "background",
                    "keep-alive foreground falhou: "
                            + e.getClass().getSimpleName());
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!running) {
            running = true;
            handler.post(pollRunnable);
            ActionLog.record(this, "background",
                    "segundo plano ativo (sondando a cada 30 s)");
        } else {
            // Ja rodando: sonda ja pra sair de qualquer estado
            // velho sem esperar o ciclo de 30 s.
            submitPoll();
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        handler.removeCallbacks(pollRunnable);
        try { stopForeground(true); }
        catch (Throwable ignored) {}
        executor.shutdownNow();
        libraryExecutor.shutdownNow();
        super.onDestroy();
    }

    /** Submissao blindada: executor encerrado (onDestroy)
     *  nunca vira RejectedExecutionException na thread
     *  principal = crash. Uma sonda por vez. */
    private void submitPoll() {
        if (!running || pollRunning) return;
        pollRunning = true;
        try {
            executor.execute(new Runnable() {
                @Override public void run() {
                    try { pollOnce(); }
                    finally { pollRunning = false; }
                }
            });
        } catch (Throwable e) {
            pollRunning = false;
        }
    }

    private final Runnable pollRunnable = new Runnable() {
        @Override public void run() {
            if (!running) return;
            try {
                SharedPreferences prefs =
                        getSharedPreferences(
                                "ps4_companion", MODE_PRIVATE);
                if (!prefs.getBoolean(
                        "keep_alive_background", false)) {
                    stopSelf();
                    return;
                }
                int syncMinutes = prefs.getInt(
                        "library_sync_minutes", 1);
                long now = System.currentTimeMillis();
                final boolean libraryCheck = syncMinutes > 0
                        && now - lastLibraryCheckMs
                                >= syncMinutes * 60000L;
                if (libraryCheck) lastLibraryCheckMs = now;
                submitPoll();
                if (libraryCheck && !libraryCheckRunning) {
                    libraryCheckRunning = true;
                    try {
                        libraryExecutor.execute(new Runnable() {
                            @Override public void run() {
                                try {
                                    libraryLightCheck();
                                } finally {
                                    libraryCheckRunning =
                                            false;
                                }
                            }
                        });
                    } catch (Throwable e) {
                        libraryCheckRunning = false;
                    }
                }
            } catch (Throwable e) {
                ActionLog.record(KeepAliveService.this,
                        "background",
                        "ciclo de fundo falhou: "
                                + e.getClass().getSimpleName());
            } finally {
                if (running) {
                    handler.postDelayed(this, POLL_MS);
                }
            }
        }
    };

    /** Uma sonda leve, só com consentimento atual do payload. */
    private void pollOnce() {
        try {
            SharedPreferences prefs = getSharedPreferences(
                    "ps4_companion", MODE_PRIVATE);
            String ip = prefs.getString("ip", "");
            boolean payloadAllowed = PAYLOAD_CONSENT_VERSION
                    .equals(prefs.getString(
                            "payload_consent_version", ""))
                    && prefs.getBoolean("payload_auto", false)
                    && !PAYLOAD_CONSENT_VERSION.equals(
                            prefs.getString(
                                    "payload_declined_version",
                                    ""));
            // Estado compartilhado do app principal: conectado
            // ha pouco (heartbeat) manda na notificacao, sem
            // sonda brigando com as sessoes do app aberto.
            long mainMs = prefs.getLong("main_connected_ms", 0);
            boolean mainRecent = mainMs > 0
                    && System.currentTimeMillis() - mainMs
                            < 90000;
            if (ip == null || ip.isEmpty()) {
                updateNotification(
                        getString(R.string.keepalive_title),
                        getString(R.string.keepalive_waiting),
                        "waiting");
                return;
            }
            if (!payloadAllowed) {
                if (mainRecent) {
                    showSharedConnected(prefs);
                } else {
                    updateNotification(
                            getString(R.string.keepalive_title),
                            getString(
                                    R.string.keepalive_waiting),
                            "waiting");
                }
                return;
            }
            PayloadClient.Status status =
                    PayloadClient.probe(ip.trim());
            if (status == null) {
                // Uma nova tentativa com socket fresco antes de
                // declarar sem resposta (sessao fantasma).
                try { Thread.sleep(800); }
                catch (InterruptedException ignored) {}
                status = PayloadClient.probe(ip.trim());
            }
            if (status == null) {
                long nowMs = System.currentTimeMillis();
                if (nowMs - lastProbeFailLogMs > 5 * 60 * 1000) {
                    lastProbeFailLogMs = nowMs;
                    ActionLog.record(this, "background",
                            "sonda do payload sem resposta em "
                                    + ip.trim()
                                    + ":9023 (2 tentativas)"
                                    + (mainRecent
                                            ? "; app principal "
                                                    + "conectado, "
                                                    + "usando estado "
                                                    + "compartilhado"
                                            : ""));
                }
                if (mainRecent) {
                    showSharedConnected(prefs);
                } else {
                    updateNotification(
                            getString(R.string.keepalive_title),
                            getString(
                                    R.string.keepalive_no_payload),
                            "no_payload");
                }
                return;
            }
            StringBuilder text = new StringBuilder();
            String gameLabel = resolveGameLabel(
                    status.titleId, status.titleName);
            String title = getString(
                    R.string.keepalive_connected_title);
            // Sessão persistida: mesmo jogo após o processo
            // morrer continua do início salvo (não zera);
            // trocado/fechado fecha na última observação.
            long sessionElapsed = SessionTracker.observe(this,
                    status.titleId == null ? ""
                            : status.titleId.trim(),
                    gameLabel);
            HenWidgetProvider.updateAll(this);
            if (!gameLabel.isEmpty()) {
                loadCover(status.titleId);
                int kind = KnownTitles.classify(this,
                        status.titleId,
                        libraryCategoryFor(
                                status.titleId == null ? ""
                                        : status.titleId.trim()),
                        gameLabel);
                title = getString(kind == KnownTitles.KIND_APP
                        ? R.string.now_app_title
                        : R.string.now_game_title, gameLabel);
                if (sessionElapsed >= 0) {
                    text.append(getString(
                            R.string.now_playing_elapsed,
                            sessionElapsed / 60000));
                }
            }
            int hot = Math.max(status.tempC, status.socTempC);
            if (hot >= 0) {
                if (text.length() > 0) text.append(" \u00b7 ");
                text.append(TempUnit.format(this, hot));
            }
            if (text.length() == 0) {
                text.append(getString(
                        R.string.keepalive_connected));
            }
            updateNotification(title, text.toString(),
                    gameLabel.isEmpty() ? "connected" : "now");
            maybeOverheat(prefs, hot);
        } catch (Throwable e) {
            // Segundo plano nunca derruba o app, mas tambem
            // nao falha em silencio: log com freio de 5 min.
            long nowMs = System.currentTimeMillis();
            if (nowMs - lastPollErrorLogMs > 5 * 60 * 1000) {
                lastPollErrorLogMs = nowMs;
                ActionLog.record(this, "background",
                        "sonda de fundo falhou: "
                                + e.getClass().getSimpleName()
                                + (e.getMessage() == null ? ""
                                        : " " + e.getMessage()));
            }
        }
    }


    private void showSharedConnected(
            SharedPreferences prefs) {
        int temp = prefs.getInt("main_temp_c", -1);
        String body = temp >= 0
                ? TempUnit.format(this, temp)
                : getString(R.string.keepalive_connected);
        updateNotification(getString(
                R.string.keepalive_connected_title), body,
                "connected");
    }

    // Nome do jogo pra notificação: o payload nem sempre manda
    // title_name (e às vezes manda o próprio CUSA), então resolve
    // pelo cache local da biblioteca (library_cache.txt, mesmo
    // arquivo que a MainActivity grava: id \t nome \t ...).
    // Só cai pro title ID se o jogo não estiver no cache.
    private String coverTitleId = "";
    private android.graphics.Bitmap coverBitmap;
    private Map<String, String> libraryNames;
    private Map<String, String> libraryCategories;
    private long libraryNamesMtime = -1;

    private String resolveGameLabel(String titleId,
            String titleName) {
        if (titleName != null && !titleName.trim().isEmpty()
                && !titleName.trim().equalsIgnoreCase(
                        titleId == null ? "" : titleId.trim())
                && !titleName.trim().matches(
                        "[A-Z]{4}[0-9]{5}(_00)?")) {
            return titleName.trim();
        }
        if (titleId == null || titleId.trim().isEmpty()) {
            return "";
        }
        String name = libraryNameFor(titleId.trim());
        return name.isEmpty() ? titleId.trim() : name;
    }

    /** Capa em cache local (covers/<id>.png, gravada pela
     *  biblioteca); sem capa, a notificacao usa o HC colorido. */
    private void loadCover(String titleId) {
        String id = titleId == null ? "" : titleId.trim();
        if (id.equals(coverTitleId)) return;
        coverTitleId = id;
        coverBitmap = null;
        if (id.isEmpty()) return;
        try {
            java.io.File f = new java.io.File(getFilesDir(),
                    "covers/" + id + ".png");
            if (f.exists()) {
                coverBitmap = android.graphics.BitmapFactory
                        .decodeFile(f.getAbsolutePath());
            }
        } catch (Throwable ignored) {}
    }

    private android.graphics.Bitmap hcLargeIcon() {
        return HcIcon.bitmap();
    }

    private String libraryNameFor(String titleId) {
        try {
            File meta = new File(getFilesDir(),
                    "library_cache.txt");
            if (!meta.exists()) return "";
            long mtime = meta.lastModified();
            if (libraryNames == null
                    || mtime != libraryNamesMtime) {
                Map<String, String> map = new HashMap<>();
                Map<String, String> cats = new HashMap<>();
                FileInputStream in = new FileInputStream(meta);
                java.io.ByteArrayOutputStream out =
                        new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
                in.close();
                String content = new String(out.toByteArray(),
                        StandardCharsets.UTF_8);
                for (String line : content.split("\n")) {
                    String[] parts = line.split("\t", -1);
                    if (parts.length >= 2
                            && !parts[0].isEmpty()
                            && !parts[1].trim().isEmpty()
                            && !parts[1].trim().equalsIgnoreCase(
                                    parts[0].trim())) {
                        map.put(parts[0].trim().toUpperCase(),
                                parts[1].trim());
                        if (parts.length >= 4) {
                            cats.put(parts[0].trim()
                                    .toUpperCase(),
                                    parts[3].trim());
                        }
                    }
                }
                libraryNames = map;
                libraryCategories = cats;
                libraryNamesMtime = mtime;
            }
            String name = libraryNames.get(
                    titleId.toUpperCase());
            return name == null ? "" : name;
        } catch (Throwable ignored) {
            return "";
        }
    }

    private String libraryCategoryFor(String titleId) {
        libraryNameFor(titleId); // garante cache carregado
        if (libraryCategories == null) return "";
        String cat = libraryCategories.get(
                titleId.toUpperCase());
        return cat == null ? "" : cat;
    }

    /**
     * Checagem leve da biblioteca em segundo plano (intervalo
     * configurado nas Configuracoes, padrao 1 min):
     * LIST das pastas de titulos e diff contra a base conhecida.
     * Titulo novo: resolve nome (param.sfo) e capa (icon0.png)
     * so dele e notifica uma vez (KnownTitles, respeitando a
     * preferencia de notificacao de instalacao). Leitura parcial
     * nunca encolhe a base. Falha de FTP so registra e tenta no
     * proximo ciclo; nunca derruba o servico.
     */
    private void libraryLightCheck() {
        try {
            SharedPreferences prefs = getSharedPreferences(
                    "ps4_companion", MODE_PRIVATE);
            String ip = prefs.getString("ip", "");
            if (ip == null || ip.trim().isEmpty()) return;
            // App principal aberto/conectado ja faz a
            // sincronizacao: nao abrir FTP concorrente aqui.
            long mainMs = prefs.getLong("main_connected_ms", 0);
            if (mainMs > 0 && System.currentTimeMillis()
                    - mainMs < 120000) {
                return;
            }
            KnownTitles.seedFromLibraryCache(this);
            if (!KnownTitles.hasBaseline(this)) return;
            java.util.Set<String> known =
                    KnownTitles.knownIds(this);
            java.util.Map<String, String> knownVer =
                    KnownTitles.knownVersions(this);
            FtpClient ftp = new FtpClient(this, ip.trim(), 2121);
            ftp.setQueueLabel("library");
            try {
                ftp.connect();
                java.util.Map<String, String> patchRoots =
                        new java.util.HashMap<>();
                for (String root : new String[]{"/user/patch",
                        "/mnt/ext0/user/patch"}) {
                    try {
                        for (String name : ftp.listNames(root)) {
                            if (name.matches("[A-Z]{4}[0-9]{5}")
                                    && !KnownTitles
                                            .isInternalTitle(name)
                                    && !patchRoots
                                            .containsKey(name)) {
                                patchRoots.put(name, root);
                            }
                        }
                    } catch (Exception ignored) {}
                }
                java.util.List<KnownTitles.Entry> entries =
                        new java.util.ArrayList<>();
                java.util.Set<String> seen =
                        new java.util.HashSet<>();
                for (String root : new String[]{"/user/app",
                        "/mnt/ext0/user/app"}) {
                    try {
                        for (String name : ftp.listNames(root)) {
                            if (!name.matches("[A-Z]{4}[0-9]{5}")
                                    || KnownTitles
                                            .isInternalTitle(name)
                                    || !seen.add(name)) {
                                continue;
                            }
                            // Versao minima: APP_VER do patch,
                            // so de quem tem pasta de patch.
                            String patchVer = patchRoots
                                    .containsKey(name)
                                    ? readPatchVersionAt(ftp,
                                            patchRoots.get(name),
                                            name)
                                    : "";
                            if (known.contains(name)) {
                                String oldVer =
                                        knownVer.get(name);
                                boolean changed =
                                        oldVer != null
                                        && !oldVer.isEmpty()
                                        && !patchVer.isEmpty()
                                        && KnownTitles
                                                .compareVersion(
                                                        oldVer,
                                                        patchVer)
                                                != 0;
                                String label =
                                        libraryNameFor(name);
                                entries.add(
                                        new KnownTitles.Entry(
                                                name, label,
                                                changed
                                                ? resolveNewTitleCover(
                                                        ftp, name)
                                                : null,
                                                patchVer,
                                                KnownTitles.classify(
                                                        this, name,
                                                        libraryCategoryFor(
                                                                name),
                                                        label)));
                            } else {
                                String[] meta =
                                        resolveNewTitleMeta(ftp,
                                                name);
                                String ver = !patchVer.isEmpty()
                                        ? patchVer : meta[2];
                                entries.add(
                                        new KnownTitles.Entry(
                                                name, meta[0],
                                                resolveNewTitleCover(
                                                        ftp, name),
                                                ver,
                                                KnownTitles.classify(
                                                        this, name,
                                                        meta[1],
                                                        meta[0])));
                            }
                        }
                    } catch (Exception ignored) {}
                }
                if (!entries.isEmpty()) {
                    KnownTitles.diffAndNotify(this, entries,
                            false);
                }
            } finally {
                ftp.close();
            }
        } catch (Throwable e) {
            ActionLog.record(this, "library",
                    "checagem de fundo da biblioteca falhou: "
                            + e.getClass().getSimpleName());
        }
    }

    private String[] resolveNewTitleMeta(FtpClient ftp, String id) {
        String title = "";
        String category = "";
        String version = "";
        for (String path : new String[]{
                "/user/appmeta/" + id + "/param.sfo",
                "/system_data/priv/appmeta/" + id
                        + "/param.sfo",
                "/user/app/" + id + "/sce_sys/param.sfo"}) {
            try {
                java.util.Map<String, String> map =
                        SfoParser.parse(ftp.download(path,
                                512 * 1024));
                String lang = java.util.Locale.getDefault()
                        .getLanguage();
                String[] preferred = "pt".equals(lang)
                        ? new String[]{"TITLE_12", "TITLE",
                                "TITLE_01"}
                        : "es".equals(lang)
                        ? new String[]{"TITLE_09", "TITLE",
                                "TITLE_01"}
                        : new String[]{"TITLE_01", "TITLE"};
                if (title.isEmpty()) {
                    for (String key : preferred) {
                        String v = map.get(key);
                        if (v != null && !v.trim().isEmpty()) {
                            title = v.trim();
                            break;
                        }
                    }
                }
                if (category.isEmpty()
                        && map.get("CATEGORY") != null) {
                    category = map.get("CATEGORY").trim();
                }
                if (version.isEmpty()) {
                    for (String key : new String[]{"APP_VER",
                            "APP_VERSION"}) {
                        String v = map.get(key);
                        if (v != null && !v.trim().isEmpty()) {
                            version = v.trim();
                            break;
                        }
                    }
                }
                if (!title.isEmpty() && !category.isEmpty()
                        && !version.isEmpty()) break;
            } catch (Exception ignored) {}
        }
        return new String[]{title, category, version};
    }

    /** APP_VER do patch numa raiz conhecida (leitura minima). */
    private String readPatchVersionAt(FtpClient ftp,
                                      String root, String id) {
        for (String path : new String[]{
                root + "/" + id + "/sce_sys/param.sfo",
                root + "/" + id + "/param.sfo"}) {
            try {
                Map<String, String> map = SfoParser.parse(
                        ftp.download(path, 512 * 1024));
                for (String key : new String[]{"APP_VER",
                        "APP_VERSION"}) {
                    String v = map.get(key);
                    if (v != null && !v.trim().isEmpty()) {
                        return v.trim();
                    }
                }
            } catch (Exception ignored) {}
        }
        return "";
    }

    private android.graphics.Bitmap resolveNewTitleCover(
            FtpClient ftp, String id) {
        for (String path : new String[]{
                "/user/appmeta/" + id + "/icon0.png",
                "/user/app/" + id + "/sce_sys/icon0.png",
                "/system_data/priv/appmeta/" + id
                        + "/icon0.png"}) {
            try {
                byte[] png = ftp.download(path, 4 * 1024 * 1024);
                android.graphics.Bitmap bmp = android.graphics
                        .BitmapFactory.decodeByteArray(png, 0,
                                png.length);
                if (bmp != null) return bmp;
            } catch (Exception ignored) {}
        }
        return null;
    }

    /** Mesmo limiar/cooldown/preferência do app aberto. */
    private void maybeOverheat(SharedPreferences prefs, int hot) {
        if (hot < 0) return;
        if (!prefs.getBoolean("notify_overheat", true)) return;
        int threshold = prefs.getInt("overheat_threshold_c", 75);
        if (hot < threshold) return;
        long now = System.currentTimeMillis();
        long last = prefs.getLong("overheat_last_notify_ms", 0);
        if (now - last < 30L * 60 * 1000) return;
        prefs.edit().putLong("overheat_last_notify_ms", now)
                .apply();
        NotificationManager nm = (NotificationManager)
                getSystemService(NOTIFICATION_SERVICE);
        if (nm == null) return;
        ensureChannel(nm, "hen_companion_alerts",
                NotificationManager.IMPORTANCE_HIGH);
        Notification.Builder builder = builderFor(
                "hen_companion_alerts");
        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT
                | (Build.VERSION.SDK_INT >= 23
                        ? PendingIntent.FLAG_IMMUTABLE : 0);
        builder.setContentIntent(PendingIntent.getActivity(
                        this, 4305, open, piFlags));
        builder.setLargeIcon(hcLargeIcon());
        String overheatTitle = getString(R.string.overheat_title);
        String overheatBody = getString(
                R.string.overheat_body,
                TempUnit.format(this, hot),
                TempUnit.format(this, threshold));
        builder.setContentTitle(overheatTitle)
                .setContentText(overheatBody)
                .setStyle(new Notification.BigTextStyle()
                        .setBigContentTitle(overheatTitle)
                        .bigText(overheatBody))
                .setAutoCancel(true)
                .setPriority(Notification.PRIORITY_HIGH);
        try {
            nm.notify(4305, builder.build());
        } catch (Throwable ignored) {}
        ActionLog.record(this, "overheat",
                getString(R.string.overheat_title) + " — "
                        + getString(R.string.overheat_body,
                                TempUnit.format(this, hot),
                                TempUnit.format(this,
                                        threshold)));
    }

    /** Estado honesto e autocuravel: guarda titulo/corpo/
     *  estado atuais (onStartCommand reposta ESTES, nunca
     *  reseta pra "aguardando"), limpa a capa fora do estado
     *  "now" (sem capa fantasma de jogo fechado) e loga cada
     *  transicao de estado. */
    private void updateNotification(final String title,
                                    final String text,
                                    final String state) {
        if (text == null) return;
        if (!"now".equals(state)) {
            coverBitmap = null;
            coverTitleId = "";
        }
        String key = state + "\n" + title + "\n" + text;
        if (key.equals(lastText)) {
            // Mesmo estado, mas a persistente sumiu (limpar
            // notificacoes no Android 14 dispensa ate ongoing):
            // conectado, reposta no proximo ciclo de sonda.
            boolean disconnected = "waiting".equals(state)
                    || "no_payload".equals(state);
            if (disconnected || notificationPresent()) return;
            ActionLog.record(this, "background",
                    "notificacao persistente ausente com PS4 "
                            + "conectado; repostando");
        }
        lastText = key;
        lastTitle = title;
        lastBody = text;
        if (!state.equals(lastState)) {
            ActionLog.record(this, "background",
                    "notificacao de fundo: "
                            + (lastState.isEmpty()
                                    ? "(inicio)" : lastState)
                            + " -> " + state + " (" + title
                            + " / " + text + ")");
            lastState = state;
        }
        handler.post(new Runnable() {
            @Override public void run() {
                NotificationManager nm = (NotificationManager)
                        getSystemService(NOTIFICATION_SERVICE);
                if (nm == null || !running) return;
                try {
                    boolean disconnected = "waiting".equals(state)
                            || "no_payload".equals(state);
                    if (disconnected) {
                        // PS4 desconectado: icone/notificacao pausam.
                        // Servico segue sondando leve e volta ao conectar.
                        try { stopForeground(true); } catch (Throwable ignored) {}
                        nm.cancel(NOTIFICATION_ID);
                    } else if (Build.VERSION.SDK_INT >= 29) {
                        startForeground(NOTIFICATION_ID,
                                buildNotification(title, text),
                                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
                    } else {
                        startForeground(NOTIFICATION_ID,
                                buildNotification(title, text));
                    }
                } catch (Throwable ignored) {}
            }
        });
    }

    private boolean notificationPresent() {
        try {
            NotificationManager nm = (NotificationManager)
                    getSystemService(NOTIFICATION_SERVICE);
            if (nm == null) return true;
            for (android.service.notification
                    .StatusBarNotification sbn
                    : nm.getActiveNotifications()) {
                if (sbn.getId() == NOTIFICATION_ID) return true;
            }
            return false;
        } catch (Throwable ignored) {
            return true;
        }
    }

    private Notification buildNotification(String title,
                                           String text) {
        NotificationManager nm = (NotificationManager)
                getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) {
            ensureChannel(nm, CHANNEL_ID,
                    NotificationManager.IMPORTANCE_LOW);
        }
        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT
                | (Build.VERSION.SDK_INT >= 23
                        ? PendingIntent.FLAG_IMMUTABLE : 0);
        PendingIntent openPi = PendingIntent.getActivity(
                this, 4311, open, piFlags);
        Intent stop = new Intent(this, KeepAliveService.class);
        stop.setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(
                this, 4312, stop, piFlags);
        Intent repost = new Intent(this, KeepAliveService.class);
        repost.setAction(ACTION_REPOST);
        // ForegroundService: deleteIntent roda com app em fundo;
        // getService comum seria barrado no Android 12+.
        PendingIntent repostPi = PendingIntent.getForegroundService(
                this, 4313, repost, piFlags);
        Notification.Builder builder = builderFor(CHANNEL_ID);
        builder.setContentTitle(title)
                .setLargeIcon(coverBitmap != null
                        ? coverBitmap : hcLargeIcon())
                .setContentText(text)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setAutoCancel(false)
                .setDeleteIntent(repostPi)
                .setContentIntent(openPi)
                .addAction(R.drawable.ic_stat_hen,
                        getString(R.string.keepalive_stop),
                        stopPi);
        // Expandida: titulo completo (ex.: nome longo do jogo)
        // e corpo inteiro, sem truncar com "..."
        if (coverBitmap != null) {
            builder.setStyle(new Notification.BigPictureStyle()
                    .bigPicture(coverBitmap)
                    .setBigContentTitle(title)
                    .setSummaryText(text));
        } else {
            builder.setStyle(new Notification.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(text));
        }
        Notification notification = builder.build();
        notification.flags |= Notification.FLAG_ONGOING_EVENT
                | Notification.FLAG_NO_CLEAR;
        return notification;
    }

    private Notification.Builder builderFor(String channelId) {
        Notification.Builder builder = Build.VERSION.SDK_INT
                >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, channelId)
                : new Notification.Builder(this);
        builder.setSmallIcon(R.drawable.ic_stat_hen);
        return builder;
    }

    private void ensureChannel(NotificationManager nm,
                               String id, int importance) {
        if (Build.VERSION.SDK_INT
                < Build.VERSION_CODES.O) return;
        NotificationChannel channel = new NotificationChannel(
                id, getString(R.string.notify_channel_app),
                importance);
        nm.createNotificationChannel(channel);
    }
}
