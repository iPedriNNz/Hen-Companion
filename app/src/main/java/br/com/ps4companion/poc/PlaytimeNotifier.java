package br.com.ps4companion.poc;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * Estrutura da notificação "jogando agora" do monitoramento de tempo.
 *
 * Chamado pela MainActivity quando o payload informa um jogo
 * novo aberto. Toque na notificação abre o app (contentIntent
 * para a MainActivity, mesmo padrão das outras notificações).
 */
public class PlaytimeNotifier {

    private static final String CHANNEL_ID = "now_playing";
    private static final int NOTIFICATION_ID = 4201;

    private final Context context;

    public PlaytimeNotifier(Context context) {
        this.context = context.getApplicationContext();
    }

    /** Cria o canal (Android 8+). Seguro chamar a qualquer momento. */
    public void ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                context.getString(R.string.notify_channel),
                NotificationManager.IMPORTANCE_LOW);
        nm.createNotificationChannel(channel);
    }

    /** Notificação ongoing "jogando agora"; toque abre o app. */
    public void showNowPlaying(String gameName, String elapsedLabel) {
        showNowPlaying(gameName, elapsedLabel, null);
    }

    /** Capa do jogo/app aberto como icone grande; sem capa,
     *  o HC colorido. */
    public void showNowPlaying(String gameName,
                               String elapsedLabel,
                               android.graphics.Bitmap cover) {
        showNowPlaying(gameName, elapsedLabel, cover, false);
    }

    /** App aberto nao e "jogando": titulo vira "Aberto agora". */
    public void showNowPlaying(String gameName,
                               String elapsedLabel,
                               android.graphics.Bitmap cover,
                               boolean isApp) {
        ensureChannel();
        NotificationManager nm = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Notification.Builder builder = Build.VERSION.SDK_INT
                >= Build.VERSION_CODES.O
                ? new Notification.Builder(context, CHANNEL_ID)
                : new Notification.Builder(context);
        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT
                | (Build.VERSION.SDK_INT >= 23
                        ? PendingIntent.FLAG_IMMUTABLE : 0);
        String title = context.getString(isApp
                ? R.string.notify_open_title
                : R.string.notify_playing_title);
        String text = context.getString(
                R.string.notify_playing_text, gameName, elapsedLabel);
        builder.setSmallIcon(R.drawable.ic_stat_hen)
                .setContentTitle(title)
                .setContentText(text)
                .setLargeIcon(cover != null ? cover
                        : HcIcon.bitmap())
                .setContentIntent(PendingIntent.getActivity(
                        context, NOTIFICATION_ID, open, piFlags))
                .setOngoing(true)
                .setOnlyAlertOnce(true);
        // Expandida mostra titulo/corpo completos, sem "..."
        if (cover != null) {
            builder.setStyle(new Notification.BigPictureStyle()
                    .bigPicture(cover)
                    .setBigContentTitle(title)
                    .setSummaryText(text));
        } else {
            builder.setStyle(new Notification.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(text));
        }
        nm.notify(NOTIFICATION_ID, builder.build());
        ActionLog.record(context, "notify",
                "jogando agora: " + gameName
                        + " (toque abre o app)");
    }

    public void clear() {
        NotificationManager nm = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(NOTIFICATION_ID);
    }
}
