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
 * atual + chave ligada, não sonda nada). Nunca envia payload,
 * nunca abre FTP, nunca herda consentimento. Atualiza a
 * notificação com jogo/temperatura quando o payload responde e
 * dispara o alerta de superaquecimento respeitando a mesma
 * preferência e o mesmo cooldown de 30 min do app aberto.
 * Desligar nas Configurações (ou no botão da notificação) para
 * o serviço na hora.
 */
public class KeepAliveService extends Service {

    public static final String ACTION_STOP =
            "br.com.ps4companion.poc.KEEP_ALIVE_STOP";
    private static final String CHANNEL_ID = "hen_companion_keepalive";
    private static final int NOTIFICATION_ID = 4310;
    private static final long POLL_MS = 30000;
    // Deve casar com MainActivity.PAYLOAD_CONSENT_VERSION:
    // consentimento é por versão do payload (0.5.4, inalterado).
    private static final String PAYLOAD_CONSENT_VERSION =
            "payload-0.5.4";

    private final Handler handler =
            new Handler(Looper.getMainLooper());
    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();
    private volatile boolean running = false;
    private volatile String lastText = "";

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
        } catch (Exception e) {
            ErrorLog.record(context, "background",
                    "keep-alive nao iniciou: "
                            + e.getClass().getSimpleName());
        }
    }

    public static void stop(Context context) {
        try {
            context.stopService(new Intent(context,
                    KeepAliveService.class));
        } catch (Exception ignored) {}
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
        lastText = getString(R.string.keepalive_waiting);
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIFICATION_ID,
                        buildNotification(lastText),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
            } else {
                startForeground(NOTIFICATION_ID,
                        buildNotification(lastText));
            }
        } catch (Exception e) {
            ErrorLog.record(this, "background",
                    "keep-alive foreground falhou: "
                            + e.getClass().getSimpleName());
            stopSelf();
            return START_NOT_STICKY;
        }
        // START_STICKY: se o sistema matar e ressuscitar o
        // serviço, a notificação é repostada aqui e a sondagem
        // retoma; a sessão vem do SessionTracker persistido.
        lastText = "";
        updateNotification(getString(
                R.string.keepalive_waiting));
        if (!running) {
            running = true;
            handler.post(pollRunnable);
            ActionLog.record(this, "background",
                    "segundo plano ativo (sondando a cada 30 s)");
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        handler.removeCallbacks(pollRunnable);
        executor.shutdownNow();
        super.onDestroy();
    }

    private final Runnable pollRunnable = new Runnable() {
        @Override public void run() {
            if (!running) return;
            SharedPreferences prefs = getSharedPreferences(
                    "ps4_companion", MODE_PRIVATE);
            if (!prefs.getBoolean("keep_alive_background",
                    false)) {
                stopSelf();
                return;
            }
            executor.execute(new Runnable() {
                @Override public void run() {
                    pollOnce();
                }
            });
            handler.postDelayed(this, POLL_MS);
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
            if (ip == null || ip.isEmpty() || !payloadAllowed) {
                updateNotification(getString(
                        R.string.keepalive_waiting));
                return;
            }
            PayloadClient.Status status =
                    PayloadClient.probe(ip.trim());
            if (status == null) {
                updateNotification(getString(
                        R.string.keepalive_no_payload));
                return;
            }
            StringBuilder text = new StringBuilder();
            String gameLabel = resolveGameLabel(
                    status.titleId, status.titleName);
            // Sessão persistida: mesmo jogo após o processo
            // morrer continua do início salvo (não zera);
            // trocado/fechado fecha na última observação.
            long sessionElapsed = SessionTracker.observe(this,
                    status.titleId == null ? ""
                            : status.titleId.trim(),
                    gameLabel);
            if (!gameLabel.isEmpty()) {
                text.append(gameLabel);
                if (sessionElapsed >= 0) {
                    text.append(" · ").append(getString(
                            R.string.now_playing_elapsed,
                            sessionElapsed / 60000));
                }
            } else {
                text.append(getString(
                        R.string.keepalive_connected));
            }
            int hot = Math.max(status.tempC, status.socTempC);
            if (hot >= 0) {
                text.append(" · ").append(hot).append(" °C");
            }
            updateNotification(text.toString());
            maybeOverheat(prefs, hot);
        } catch (Throwable ignored) {
            // Segundo plano nunca derruba o app.
        }
    }


    // Nome do jogo pra notificação: o payload nem sempre manda
    // title_name (e às vezes manda o próprio CUSA), então resolve
    // pelo cache local da biblioteca (library_cache.txt, mesmo
    // arquivo que a MainActivity grava: id \t nome \t ...).
    // Só cai pro title ID se o jogo não estiver no cache.
    private Map<String, String> libraryNames;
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

    private String libraryNameFor(String titleId) {
        try {
            File meta = new File(getFilesDir(),
                    "library_cache.txt");
            if (!meta.exists()) return "";
            long mtime = meta.lastModified();
            if (libraryNames == null
                    || mtime != libraryNamesMtime) {
                Map<String, String> map = new HashMap<>();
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
                    }
                }
                libraryNames = map;
                libraryNamesMtime = mtime;
            }
            String name = libraryNames.get(
                    titleId.toUpperCase());
            return name == null ? "" : name;
        } catch (Throwable ignored) {
            return "";
        }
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
        builder.setContentTitle(getString(
                        R.string.overheat_title))
                .setContentText(getString(
                        R.string.overheat_body, hot, threshold))
                .setAutoCancel(true)
                .setPriority(Notification.PRIORITY_HIGH);
        try {
            nm.notify(4305, builder.build());
        } catch (Exception ignored) {}
        ActionLog.record(this, "overheat",
                getString(R.string.overheat_title) + " — "
                        + getString(R.string.overheat_body,
                                hot, threshold));
    }

    private void updateNotification(final String text) {
        if (text == null || text.equals(lastText)) return;
        lastText = text;
        handler.post(new Runnable() {
            @Override public void run() {
                NotificationManager nm = (NotificationManager)
                        getSystemService(NOTIFICATION_SERVICE);
                if (nm == null || !running) return;
                try {
                    nm.notify(NOTIFICATION_ID,
                            buildNotification(text));
                } catch (Exception ignored) {}
            }
        });
    }

    private Notification buildNotification(String text) {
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
        Notification.Builder builder = builderFor(CHANNEL_ID);
        builder.setContentTitle(getString(
                        R.string.keepalive_title))
                .setContentText(text)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(openPi)
                .addAction(R.drawable.ic_stat_hen,
                        getString(R.string.keepalive_stop),
                        stopPi);
        return builder.build();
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
