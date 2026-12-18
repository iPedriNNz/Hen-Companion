package br.com.ps4companion.poc;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * Estrutura local das sessões de jogo monitoradas pelo HEN Companion.
 *
 * IMPORTANTE (honestidade do recurso): nesta versão o monitoramento
 * ainda NÃO está ativo — falta o payload próprio no console que diga
 * qual jogo está aberto. Esta classe só prepara o banco local para a
 * próxima fase; nenhum tempo é simulado ou inventado aqui.
 *
 * Quando o payload existir, o app registrará sessões (início/fim)
 * enquanto o celular estiver na mesma rede e monitorando. O total
 * resultante é o "tempo monitorado pelo HEN Companion": começa do
 * zero na ativação do recurso e NÃO é o tempo histórico total que a
 * pessoa já jogou antes disso.
 */
public class PlaytimeStore extends SQLiteOpenHelper {

    private static final String DB_NAME = "playtime.db";
    private static final int DB_VERSION = 1;

    public PlaytimeStore(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE play_sessions ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "title_id TEXT NOT NULL, "
                + "title_name TEXT NOT NULL DEFAULT '', "
                + "started_at INTEGER NOT NULL, "
                + "ended_at INTEGER NOT NULL, "
                + "source TEXT NOT NULL DEFAULT 'payload')");
        db.execSQL("CREATE INDEX idx_play_sessions_title "
                + "ON play_sessions(title_id)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Sem migrações ainda (versão 1).
    }

    /** Garante que o banco/esquema existe (sem gravar sessão nenhuma). */
    public void ensureSchema() {
        SQLiteDatabase db = getWritableDatabase();
        db.close();
    }

    /** Quantidade de sessões já registradas (0 até o payload existir). */
    public int sessionCount() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM play_sessions", null);
        int count = 0;
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        db.close();
        return count;
    }

    /**
     * Registra uma sessão monitorada. Será chamado pela próxima fase
     * (payload no console); nada chama isto ainda.
     */
    public void recordSession(String titleId, String titleName,
                              long startedAtMs, long endedAtMs) {
        if (titleId == null || endedAtMs <= startedAtMs) return;
        ContentValues values = new ContentValues();
        values.put("title_id", titleId);
        values.put("title_name", titleName == null ? "" : titleName);
        values.put("started_at", startedAtMs);
        values.put("ended_at", endedAtMs);
        values.put("source", "payload");
        SQLiteDatabase db = getWritableDatabase();
        db.insert("play_sessions", null, values);
        db.close();
    }

    /** Tempo monitorado acumulado de um jogo, em milissegundos. */
    public long totalMsForTitle(String titleId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT COALESCE(SUM(ended_at - started_at), 0) "
                        + "FROM play_sessions WHERE title_id = ?",
                new String[]{titleId});
        long total = 0;
        if (c.moveToFirst()) total = c.getLong(0);
        c.close();
        db.close();
        return total;
    }
}
