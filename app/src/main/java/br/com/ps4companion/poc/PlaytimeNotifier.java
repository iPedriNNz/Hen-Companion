package br.com.ps4companion.poc;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

/**
 * Estrutura da notificação "jogando agora" do monitoramento de tempo.
 *
 * IMPORTANTE: nesta versão NADA chama showNowPlaying() — o payload no
 * console que informa o jogo aberto ainda não existe, e notificação
 * falsa não entra. A classe só deixa canal e formato prontos para a
 * próxima fase.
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

    /** Será chamado pela próxima fase (payload). Nada chama isto ainda. */
    public void showNowPlaying(String gameName, String elapsedLabel) {
        ensureChannel();
        NotificationManager nm = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Notification.Builder builder = Build.VERSION.SDK_INT
                >= Build.VERSION_CODES.O
                ? new Notification.Builder(context, CHANNEL_ID)
                : new Notification.Builder(context);
        builder.setSmallIcon(R.drawable.ic_stat_hen)
                .setContentTitle(context.getString(
                        R.string.notify_playing_title))
                .setContentText(context.getString(
                        R.string.notify_playing_text, gameName, elapsedLabel))
                .setOngoing(true);
        nm.notify(NOTIFICATION_ID, builder.build());
    }

    public void clear() {
        NotificationManager nm = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(NOTIFICATION_ID);
    }
}
