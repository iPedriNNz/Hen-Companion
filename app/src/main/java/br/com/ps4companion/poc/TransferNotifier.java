package br.com.ps4companion.poc;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.os.Build;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Notificacoes de transferencia na area de notificacoes:
 * progresso em andamento (silencioso, canal proprio) e
 * conclusao/falha (canal padrao do app), sempre respeitando
 * a preferencia do usuario (ligada por padrao). Toque abre
 * o app. Atualizacoes com freio para nao virar spam.
 */
public class TransferNotifier {

    private static final AtomicInteger NEXT_ID =
            new AtomicInteger(4400);
    private static final String CHANNEL_PROGRESS =
            "hen_companion_transfers";
    private static final String CHANNEL_DONE = "hen_companion";

    private final Context context;
    private final String prefKey;
    private final String area;
    private final int id;
    private String title;
    private long startMs;
    private long startBytes = -1;
    private long lastPostMs;
    private int lastPct = -1;
    private boolean finished;

    public TransferNotifier(Context context, String prefKey,
                            String area, String title) {
        this(context, prefKey, area, title, null);
    }

    /** ID estavel por chave (ex.: instalacao de um titulo): o
     *  progresso postado por um processo anterior pode ser
     *  cancelado/concluido pelo processo novo, sem ficar preso. */
    public TransferNotifier(Context context, String prefKey,
                            String area, String title,
                            String stableKey) {
        this.context = context.getApplicationContext();
        this.prefKey = prefKey;
        this.area = area;
        this.title = title;
        this.id = stableKey == null
                ? NEXT_ID.incrementAndGet()
                : stableId(stableKey);
        this.startMs = System.currentTimeMillis();
    }

    public static int stableId(String key) {
        return 6000 + Math.abs(key.hashCode() % 2000);
    }

    public static void cancelByKey(Context context, String key) {
        try {
            NotificationManager nm = (NotificationManager)
                    context.getSystemService(
                            Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(stableId(key));
        } catch (Exception ignored) {}
    }

    private boolean enabled() {
        SharedPreferences prefs = context.getSharedPreferences(
                "ps4_companion", Context.MODE_PRIVATE);
        return prefs.getBoolean(prefKey, true);
    }

    private NotificationManager manager() {
        return (NotificationManager) context.getSystemService(
                Context.NOTIFICATION_SERVICE);
    }

    private void ensureChannels(NotificationManager nm) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        nm.createNotificationChannel(new NotificationChannel(
                CHANNEL_PROGRESS,
                context.getString(R.string.notify_channel_transfers),
                NotificationManager.IMPORTANCE_LOW));
        nm.createNotificationChannel(new NotificationChannel(
                CHANNEL_DONE,
                context.getString(R.string.notify_channel_app),
                NotificationManager.IMPORTANCE_DEFAULT));
    }

    private Notification.Builder builder(String channel) {
        Notification.Builder b = Build.VERSION.SDK_INT
                >= Build.VERSION_CODES.O
                ? new Notification.Builder(context, channel)
                : new Notification.Builder(context);
        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        b.setSmallIcon(R.drawable.ic_stat_hen)
                .setLargeIcon(HcIcon.bitmap())
                .setContentTitle(title)
                .setContentIntent(PendingIntent.getActivity(
                        context, id, open, flags))
                .setOnlyAlertOnce(true);
        return b;
    }

    /** Expandida mostra titulo/corpo completos, sem "...".
     *  Com capa, BigPicture; sem capa, BigText. */
    private void expanded(Notification.Builder b, String body,
                          Bitmap cover) {
        if (cover != null) {
            b.setStyle(new Notification.BigPictureStyle()
                    .bigPicture(cover)
                    .setBigContentTitle(title)
                    .setSummaryText(body));
        } else {
            b.setStyle(new Notification.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(body));
        }
    }

    private void post(Notification.Builder b) {
        if (!enabled()) return;
        try {
            NotificationManager nm = manager();
            if (nm == null) return;
            ensureChannels(nm);
            nm.notify(id, b.build());
        } catch (Exception ignored) {}
    }

    /** Inicio: notificacao em andamento indeterminada. */
    public void start(String body) {
        if (finished) return;
        startMs = System.currentTimeMillis();
        lastPostMs = startMs;
        ActionLog.record(context, area,
                "notificacao de transferencia iniciada: " + title);
        Notification.Builder b = builder(CHANNEL_PROGRESS);
        b.setContentText(body)
                .setProgress(0, 0, true)
                .setOngoing(true)
                .setAutoCancel(false);
        expanded(b, body, null);
        post(b);
    }

    /** Progresso com % / MB / velocidade / ETA quando da. */
    public void progress(long done, long total) {
        if (finished || done < 0) return;
        long now = System.currentTimeMillis();
        int pct = total > 0
                ? (int) Math.min(100, done * 100 / total) : -1;
        if (now - lastPostMs < 1000 && pct == lastPct) return;
        if (now - lastPostMs < 500) return;
        lastPostMs = now;
        lastPct = pct;
        if (startBytes < 0) {
            startBytes = done;
            startMs = now;
        }
        StringBuilder body = new StringBuilder();
        if (pct >= 0) body.append(pct).append("% · ");
        body.append(mb(done));
        if (total > 0) body.append(" / ").append(mb(total));
        long elapsed = now - startMs;
        if (elapsed > 2000 && done > startBytes) {
            double speed = (done - startBytes) * 1000.0 / elapsed;
            if (speed > 1024) {
                body.append(" · ").append(mb((long) speed))
                        .append("/s");
                if (total > done) {
                    long etaSec = (long) ((total - done) / speed);
                    body.append(" · ").append(context.getString(
                            R.string.transfer_eta, etaLabel(etaSec)));
                }
            }
        }
        Notification.Builder b = builder(CHANNEL_PROGRESS);
        b.setContentText(body.toString())
                .setOngoing(true)
                .setAutoCancel(false);
        if (total > 0) {
            b.setProgress(100, Math.max(0, pct), false);
        } else {
            b.setProgress(0, 0, true);
        }
        expanded(b, body.toString(), null);
        post(b);
    }

    /** Atualiza o titulo (nome resolvido durante a instalacao). */
    public void setTitle(String newTitle) {
        if (newTitle != null && !newTitle.isEmpty()) {
            title = newTitle;
            lastPostMs = 0;
        }
    }

    /** Texto livre em andamento (ex.: instalando no PS4). */
    public void indeterminate(String body) {
        if (finished) return;
        long now = System.currentTimeMillis();
        if (now - lastPostMs < 2000) return;
        lastPostMs = now;
        Notification.Builder b = builder(CHANNEL_PROGRESS);
        b.setContentText(body)
                .setProgress(0, 0, true)
                .setOngoing(true)
                .setAutoCancel(false);
        expanded(b, body, null);
        post(b);
    }

    public void finish(String body) { finish(body, null); }

    public void finish(String body, Bitmap cover) {
        if (finished) return;
        finished = true;
        ActionLog.record(context, area,
                "notificacao de conclusao: " + title);
        Notification.Builder b = builder(CHANNEL_DONE);
        b.setContentText(body)
                .setProgress(0, 0, false)
                .setOngoing(false)
                .setAutoCancel(true);
        if (cover != null) b.setLargeIcon(cover);
        expanded(b, body, cover);
        post(b);
    }

    public void fail(String body) {
        if (finished) return;
        finished = true;
        ActionLog.record(context, area,
                "notificacao de falha: " + title);
        Notification.Builder b = builder(CHANNEL_DONE);
        b.setContentText(body)
                .setProgress(0, 0, false)
                .setOngoing(false)
                .setAutoCancel(true);
        expanded(b, body, null);
        post(b);
    }

    /**
     * Limpa notificacoes de progresso travadas de sessao/versao
     * anterior (ex.: vigia da v0.18.3 preso no CUSA00001 apos
     * atualizar o app). Na primeira abertura de uma versao nova,
     * cancela todo progresso ativo do canal de transferencias;
     * na mesma versao, so o que esta postado ha mais de 15 min
     * (transferencia viva se reposta sozinha no proximo update).
     */
    public static void cancelStaleProgress(Context context) {
        try {
            Context app = context.getApplicationContext();
            NotificationManager nm = (NotificationManager)
                    app.getSystemService(
                            Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            SharedPreferences prefs =
                    app.getSharedPreferences("ps4_companion",
                            Context.MODE_PRIVATE);
            int versionCode = 0;
            try {
                versionCode = app.getPackageManager()
                        .getPackageInfo(app.getPackageName(), 0)
                        .versionCode;
            } catch (Exception ignored) {}
            int seen = prefs.getInt(
                    "notifier_version_code", -1);
            boolean newVersion = seen != versionCode;
            long cutoff = System.currentTimeMillis()
                    - 15L * 60 * 1000;
            int cancelled = 0;
            for (android.service.notification
                    .StatusBarNotification sbn
                    : nm.getActiveNotifications()) {
                Notification n = sbn.getNotification();
                if (n == null || !CHANNEL_PROGRESS.equals(
                        n.getChannelId())) {
                    continue;
                }
                if (newVersion
                        || sbn.getPostTime() < cutoff) {
                    nm.cancel(sbn.getId());
                    cancelled++;
                }
            }
            prefs.edit().putInt("notifier_version_code",
                    versionCode).apply();
            if (cancelled > 0) {
                ActionLog.record(app, "notify",
                        "progresso travado de sessao anterior "
                                + "cancelado: " + cancelled
                                + " notificacao(oes)");
            }
        } catch (Throwable ignored) {}
    }

    /** Ja encerrou (conclusao/falha/cancelamento por outro
     *  caminho, ex.: vigia): quem acompanha nao posta de novo. */
    public boolean isFinished() { return finished; }

    /** Some sem concluir (ex.: fallback trocou de caminho). */
    public void cancel() {
        finished = true;
        try {
            NotificationManager nm = manager();
            if (nm != null) nm.cancel(id);
        } catch (Exception ignored) {}
    }

    private String etaLabel(long sec) {
        if (sec < 60) return sec + "s";
        if (sec < 3600) return (sec / 60) + "min";
        return (sec / 3600) + "h" + ((sec % 3600) / 60) + "min";
    }

    static String mb(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return (bytes / 1024) + " KB";
        if (bytes < 1024L * 1024 * 1024) {
            return String.format(Locale.US, "%.1f MB",
                    bytes / (1024.0 * 1024.0));
        }
        return String.format(Locale.US, "%.2f GB",
                bytes / (1024.0 * 1024.0 * 1024.0));
    }
}
