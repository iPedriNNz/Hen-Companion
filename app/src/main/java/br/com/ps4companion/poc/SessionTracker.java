package br.com.ps4companion.poc;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Sessão "jogando agora" persistida em SharedPreferences.
 *
 * Antes o início da sessão vivia só na memória: se o Android
 * (Samsung, em especial) matava o processo em segundo plano, o
 * "jogando há" zerava ao voltar. Agora título, nome, início e
 * última observação ficam salvos. Ao reiniciar, se o mesmo jogo
 * continua em primeiro plano, o tempo continua do início salvo;
 * se o jogo fechou/trocou enquanto o app estava morto, a sessão
 * é encerrada na última observação (honesto: não inventa tempo
 * que ninguém monitorou) e gravada no PlaytimeStore.
 */
public final class SessionTracker {

    private static final String PREFS = "ps4_companion";
    private static final String KEY_ID = "session_title_id";
    private static final String KEY_NAME = "session_title_name";
    private static final String KEY_START = "session_start_ms";
    private static final String KEY_LAST = "session_last_seen_ms";
    // Lacuna maior que isto entre observações = app estava morto
    // ou sem sondar; sessão antiga fecha na última observação.
    private static final long GAP_MS = 10L * 60 * 1000;

    private SessionTracker() {}

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS,
                Context.MODE_PRIVATE);
    }

    public static String currentId(Context context) {
        return prefs(context).getString(KEY_ID, "");
    }

    public static String currentName(Context context) {
        return prefs(context).getString(KEY_NAME, "");
    }

    public static long currentStartMs(Context context) {
        return prefs(context).getLong(KEY_START, 0);
    }

    /** Ultima observacao do titulo atual (0 = nenhuma). */
    public static long lastSeenMs(Context context) {
        return prefs(context).getLong(KEY_LAST, 0);
    }

    /**
     * Registra uma observação do título em primeiro plano
     * (titleId vazio = nenhum jogo). Retorna os ms decorridos
     * da sessão atual, ou -1 se não há jogo/sessão.
     */
    public static synchronized long observe(Context context,
            String titleId, String titleName) {
        long now = System.currentTimeMillis();
        SharedPreferences prefs = prefs(context);
        String savedId = prefs.getString(KEY_ID, "");
        long start = prefs.getLong(KEY_START, 0);
        long last = prefs.getLong(KEY_LAST, 0);
        String id = titleId == null ? "" : titleId.trim();

        if (id.isEmpty()) {
            if (!savedId.isEmpty() && start > 0) {
                // Jogo fechou: se a lacuna é grande, fecha na
                // última observação; senão, fecha agora.
                long end = (last > 0 && now - last > GAP_MS)
                        ? last : now;
                record(context, savedId,
                        prefs.getString(KEY_NAME, ""), start, end);
                clear(prefs);
            }
            return -1;
        }
        if (id.equalsIgnoreCase(savedId) && start > 0) {
            // Mesmo jogo: retoma do início salvo (não zera).
            SharedPreferences.Editor ed = prefs.edit()
                    .putLong(KEY_LAST, now);
            if (titleName != null && !titleName.trim().isEmpty()
                    && !titleName.trim().equalsIgnoreCase(id)) {
                ed.putString(KEY_NAME, titleName.trim());
            }
            ed.apply();
            return Math.max(0, now - start);
        }
        // Jogo novo (ou primeiro): fecha o anterior, se houver.
        if (!savedId.isEmpty() && start > 0) {
            long end = (last > 0 && now - last > GAP_MS)
                    ? last : now;
            record(context, savedId,
                    prefs.getString(KEY_NAME, ""), start, end);
        }
        prefs.edit()
                .putString(KEY_ID, id)
                .putString(KEY_NAME, titleName == null
                        ? "" : titleName.trim())
                .putLong(KEY_START, now)
                .putLong(KEY_LAST, now)
                .apply();
        return 0;
    }

    /** Encerra a sessão salva (ex.: payload desligado pelo
     *  usuário), gravando até a última observação se a lacuna
     *  for grande, ou até agora se estava sendo observada. */
    public static synchronized void close(Context context) {
        SharedPreferences prefs = prefs(context);
        String savedId = prefs.getString(KEY_ID, "");
        long start = prefs.getLong(KEY_START, 0);
        long last = prefs.getLong(KEY_LAST, 0);
        if (!savedId.isEmpty() && start > 0) {
            long now = System.currentTimeMillis();
            long end = (last > 0 && now - last > GAP_MS)
                    ? last : now;
            record(context, savedId,
                    prefs.getString(KEY_NAME, ""), start, end);
        }
        clear(prefs);
    }

    private static void record(Context context, String id,
            String name, long start, long end) {
        if (end <= start) return;
        try {
            new PlaytimeStore(context).recordSession(id,
                    name == null ? "" : name, start, end);
        } catch (Throwable ignored) {}
    }

    private static void clear(SharedPreferences prefs) {
        prefs.edit().remove(KEY_ID).remove(KEY_NAME)
                .remove(KEY_START).remove(KEY_LAST).apply();
    }
}
