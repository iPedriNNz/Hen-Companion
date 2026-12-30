package br.com.ps4companion.poc;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.view.View;
import android.widget.RemoteViews;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;

/**
 * Widget da tela inicial (test7): capa do jogo atual (cache
 * covers/<id>.png, reduzida), status honesto (jogando / sem
 * confirmacao / sem jogo), tempo de sessao, ultima temperatura
 * recente do historico persistido e botoes Abrir/Biblioteca
 * que abrem o app ja na pagina certa. Sem jogo ou sem
 * confirmacao recente, diz isso em vez de fingir estado atual.
 */
public class HenWidgetProvider extends AppWidgetProvider {

    private static final long STALE_MS = 15L * 60 * 1000;
    private static final long TEMP_FRESH_MS = 15L * 60 * 1000;

    @Override
    public void onUpdate(Context context,
            AppWidgetManager manager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            manager.updateAppWidget(id, buildViews(context));
        }
    }

    /** Atualiza todos os widgets colocados; sem widget, nada. */
    public static void updateAll(Context context) {
        try {
            AppWidgetManager manager =
                    AppWidgetManager.getInstance(context);
            int[] ids = manager.getAppWidgetIds(new ComponentName(
                    context, HenWidgetProvider.class));
            if (ids == null || ids.length == 0) return;
            RemoteViews views = buildViews(context);
            for (int id : ids) {
                manager.updateAppWidget(id, views);
            }
        } catch (Throwable ignored) {
            // Widget nunca derruba o app/servico.
        }
    }

    private static PendingIntent pageIntent(Context context,
            int page, int requestCode) {
        Intent open = new Intent(context, MainActivity.class);
        open.setData(Uri.parse("hen://widget/" + page));
        open.putExtra("open_page", page);
        open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (android.os.Build.VERSION.SDK_INT >= 23) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getActivity(
                context, requestCode, open, flags);
    }

    /** Ultima temperatura do historico, se recente; senao "". */
    private static String recentTemp(Context context, long now) {
        try {
            SharedPreferences p = context.getSharedPreferences(
                    "ps4_companion", Context.MODE_PRIVATE);
            String raw = p.getString("temp_history_v1", "");
            if (raw == null || raw.isEmpty()) return "";
            String[] parts = raw.split(",");
            String[] kv = parts[parts.length - 1].split(":");
            if (kv.length != 2) return "";
            long t = Long.parseLong(kv[0]);
            int c = Integer.parseInt(kv[1]);
            if (now - t > TEMP_FRESH_MS) return "";
            return context.getString(R.string.widget_temp,
                    TempUnit.format(context, c));
        } catch (Throwable ignored) {
            return "";
        }
    }

    /** Capa do cache reduzida (RemoteViews tem limite de bitmap). */
    private static Bitmap coverBitmap(Context context, String id) {
        if (id == null || id.trim().isEmpty()) return null;
        try {
            File f = new File(context.getFilesDir(),
                    "covers/" + id.trim() + ".png");
            if (!f.exists()) return null;
            BitmapFactory.Options bounds =
                    new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getAbsolutePath(), bounds);
            int sample = 1;
            while (bounds.outWidth / sample > 160
                    || bounds.outHeight / sample > 160) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            Bitmap bmp = BitmapFactory.decodeFile(
                    f.getAbsolutePath(), opts);
            if (bmp == null) return null;
            int max = Math.max(bmp.getWidth(), bmp.getHeight());
            if (max > 160) {
                float scale = 160f / max;
                bmp = Bitmap.createScaledBitmap(bmp,
                        Math.max(1, Math.round(
                                bmp.getWidth() * scale)),
                        Math.max(1, Math.round(
                                bmp.getHeight() * scale)), true);
            }
            return bmp;
        } catch (Throwable ignored) {
            return null;
        }
    }


    private static Bitmap mascotCache;

    /**
     * Galinha mascote (asset base64, transparente) composta num
     * quadrado transparente: o slot da capa e centerCrop, entao
     * o bitmap ja vai quadrado pra nao cortar a galinha.
     * Estado vazio do widget (sem jogo) mostra ela no lugar do
     * placeholder "HC".
     */
    private static Bitmap mascotBitmap(Context context) {
        if (mascotCache != null) return mascotCache;
        try {
            InputStream in = context.getAssets()
                    .open("mascote_hen.png.b64");
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int n;
            while ((n = in.read(chunk)) > 0) raw.write(chunk, 0, n);
            in.close();
            byte[] png = android.util.Base64.decode(
                    raw.toString("UTF-8"),
                    android.util.Base64.DEFAULT);
            Bitmap src = BitmapFactory.decodeByteArray(
                    png, 0, png.length);
            if (src == null) return null;
            int size = 160;
            Bitmap square = Bitmap.createBitmap(size, size,
                    Bitmap.Config.ARGB_8888);
            android.graphics.Canvas canvas =
                    new android.graphics.Canvas(square);
            float scale = Math.min((float) size / src.getWidth(),
                    (float) size / src.getHeight());
            int w = Math.round(src.getWidth() * scale);
            int h = Math.round(src.getHeight() * scale);
            Bitmap scaled = Bitmap.createScaledBitmap(
                    src, w, h, true);
            canvas.drawBitmap(scaled, (size - w) / 2f,
                    (size - h) / 2f, null);
            mascotCache = square;
            return square;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static RemoteViews buildViews(Context context) {
        RemoteViews views = new RemoteViews(
                context.getPackageName(), R.layout.widget_hen);
        String name = SessionTracker.currentName(context);
        String id = SessionTracker.currentId(context);
        if (name == null || name.trim().isEmpty()) {
            name = id == null ? "" : id.trim();
        }
        long start = SessionTracker.currentStartMs(context);
        long lastSeen = SessionTracker.lastSeenMs(context);
        long now = System.currentTimeMillis();
        String title;
        String subtitle;
        String status;
        int statusColor;
        String temp = recentTemp(context, now);
        if (name.isEmpty()) {
            title = context.getString(R.string.widget_no_game);
            subtitle = temp.isEmpty()
                    ? context.getString(R.string.widget_tap_open)
                    : temp;
            status = context.getString(
                    R.string.widget_status_idle);
            statusColor = Color.parseColor("#C7D5F2");
        } else if (lastSeen > 0 && now - lastSeen > STALE_MS) {
            title = context.getString(
                    R.string.widget_last_game, name);
            subtitle = context.getString(R.string.widget_stale);
            status = context.getString(
                    R.string.widget_status_stale);
            statusColor = Color.parseColor("#FBBF24");
        } else {
            title = name;
            long mins = start > 0
                    ? Math.max(0, (now - start) / 60000) : 0;
            String elapsed = mins >= 60
                    ? context.getString(R.string.widget_elapsed_h,
                            mins / 60, mins % 60)
                    : context.getString(
                            R.string.widget_elapsed, mins);
            subtitle = temp.isEmpty()
                    ? elapsed : elapsed + " · " + temp;
            boolean isApp = KnownTitles.classify(context, id,
                    "", name) == KnownTitles.KIND_APP;
            status = context.getString(isApp
                    ? R.string.widget_status_open
                    : R.string.widget_status_playing);
            statusColor = Color.parseColor("#4ADE80");
        }
        views.setTextViewText(R.id.widget_game, title);
        views.setTextViewText(R.id.widget_subtitle, subtitle);
        views.setTextViewText(R.id.widget_status, status);
        views.setTextColor(R.id.widget_status, statusColor);
        Bitmap cover = coverBitmap(context, id);
        if (cover == null && name.isEmpty()) {
            // Estado vazio: galinha mascote no lugar do
            // placeholder de capa.
            cover = mascotBitmap(context);
        }
        if (cover != null) {
            views.setImageViewBitmap(R.id.widget_cover, cover);
            views.setViewVisibility(R.id.widget_cover,
                    View.VISIBLE);
            views.setViewVisibility(R.id.widget_initial,
                    View.GONE);
        } else {
            views.setViewVisibility(R.id.widget_cover, View.GONE);
            views.setViewVisibility(R.id.widget_initial,
                    View.VISIBLE);
            String initial = name.isEmpty() ? "HC"
                    : name.substring(0, 1).toUpperCase();
            views.setTextViewText(R.id.widget_initial, initial);
        }
        views.setOnClickPendingIntent(R.id.widget_root,
                pageIntent(context, 0, 0));
        views.setOnClickPendingIntent(R.id.widget_btn_open,
                pageIntent(context, 0, 1));
        views.setOnClickPendingIntent(R.id.widget_btn_library,
                pageIntent(context, 1, 2));
        return views;
    }
}
