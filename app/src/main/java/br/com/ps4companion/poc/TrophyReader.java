package br.com.ps4companion.poc;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lê uma cópia local do trophy_local.db do PS4 (baixada via FTP)
 * usando o SQLite nativo do Android, somente leitura.
 * Nunca escreve de volta no console.
 *
 * Introspecta tabelas/colunas e registra tudo no diagnóstico,
 * para o usuário mandar print se o esquema for diferente.
 */
public class TrophyReader {

    private static final int MAX_ROWS = 30000;

    /** Confere a assinatura "SQLite format 3" do arquivo baixado. */
    public static boolean looksLikeSqlite(File file) {
        FileInputStream in = null;
        try {
            byte[] header = new byte[16];
            in = new FileInputStream(file);
            int n = in.read(header);
            if (n < 16) return false;
            String magic = new String(header, 0, 15, "US-ASCII");
            return "SQLite format 3".equals(magic);
        } catch (Exception e) {
            return false;
        } finally {
            try { if (in != null) in.close(); } catch (Exception ignored) {}
        }
    }

    /**
     * Abre o banco somente leitura e monta os conjuntos de troféus.
     * O diagnóstico recebe tabelas e colunas encontradas.
     */
    public static TrophyData.Result read(File dbFile, String userId,
                                         StringBuilder diagnostics)
            throws IOException {
        SQLiteDatabase db = null;
        try {
            // Copia LOCAL (nunca volta pro console): abrir
            // gravavel pra o SQLite aplicar o -wal baixado junto
            // e fazer checkpoint. Somente-leitura ignorava o wal
            // e trofeu recem-ganho nao aparecia.
            db = SQLiteDatabase.openDatabase(dbFile.getAbsolutePath(), null,
                    SQLiteDatabase.OPEN_READWRITE);
            List<String> tables = listTables(db);
            diagnostics.append("tabelas: ").append(join(tables))
                    .append('\n');

            String titleTable = pickTable(tables, "trophy_title");
            String flagTable = pickTable(tables, "trophy_flag");
            if (titleTable == null && flagTable == null) {
                diagnostics.append("nenhuma tabela trophy_title/"
                        + "trophy_flag encontrada\n");
                return new TrophyData.Result();
            }

            List<Map<String, Object>> titleRows = new ArrayList<>();
            List<Map<String, Object>> flagRows = new ArrayList<>();
            if (titleTable != null) {
                diagnostics.append(titleTable).append(" colunas: ")
                        .append(join(columns(db, titleTable))).append('\n');
                titleRows = readRows(db, titleTable);
                diagnostics.append(titleTable).append(": ")
                        .append(titleRows.size()).append(" linha(s)\n");
            }
            if (flagTable != null) {
                diagnostics.append(flagTable).append(" colunas: ")
                        .append(join(columns(db, flagTable))).append('\n');
                flagRows = readRows(db, flagTable);
                diagnostics.append(flagTable).append(": ")
                        .append(flagRows.size()).append(" linha(s)\n");
            }
            return TrophyData.build(userId, titleRows, flagRows);
        } catch (Exception e) {
            throw new IOException(e.getMessage() == null
                    ? e.getClass().getSimpleName() : e.getMessage());
        } finally {
            if (db != null) db.close();
        }
    }

    private static List<String> listTables(SQLiteDatabase db) {
        List<String> tables = new ArrayList<>();
        Cursor c = db.rawQuery("SELECT name FROM sqlite_master "
                + "WHERE type='table' ORDER BY name", null);
        try {
            while (c.moveToNext()) {
                String name = c.getString(0);
                if (name != null && !name.startsWith("sqlite_")) {
                    tables.add(name);
                }
            }
        } finally {
            c.close();
        }
        return tables;
    }

    /** Tabela cujo nome contém o trecho, preferindo o nome exato tbl_*. */
    private static String pickTable(List<String> tables, String needle) {
        String fallback = null;
        for (String table : tables) {
            String lower = table.toLowerCase(Locale.US);
            if (lower.equals("tbl_" + needle)) return table;
            if (lower.contains(needle) && !lower.contains("entry")) {
                fallback = table;
            }
        }
        return fallback;
    }

    private static List<String> columns(SQLiteDatabase db, String table) {
        List<String> cols = new ArrayList<>();
        Cursor c = db.rawQuery("PRAGMA table_info(\"" + table + "\")", null);
        try {
            while (c.moveToNext()) {
                cols.add(c.getString(1));
            }
        } finally {
            c.close();
        }
        return cols;
    }

    private static List<Map<String, Object>> readRows(SQLiteDatabase db,
                                                      String table) {
        List<Map<String, Object>> rows = new ArrayList<>();
        Cursor c = db.rawQuery("SELECT * FROM \"" + table + "\" LIMIT "
                + MAX_ROWS, null);
        try {
            String[] names = c.getColumnNames();
            while (c.moveToNext() && rows.size() < MAX_ROWS) {
                Map<String, Object> row = new HashMap<>();
                for (int i = 0; i < names.length; i++) {
                    String key = names[i].toLowerCase(Locale.US);
                    switch (c.getType(i)) {
                        case Cursor.FIELD_TYPE_INTEGER:
                            row.put(key, c.getLong(i));
                            break;
                        case Cursor.FIELD_TYPE_FLOAT:
                            row.put(key, c.getDouble(i));
                            break;
                        case Cursor.FIELD_TYPE_STRING:
                            row.put(key, c.getString(i));
                            break;
                        default:
                            // NULL e BLOB não entram (ícone etc.)
                            break;
                    }
                }
                rows.add(row);
            }
        } finally {
            c.close();
        }
        return rows;
    }

    private static String join(List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(items.get(i));
        }
        return sb.toString();
    }
}
