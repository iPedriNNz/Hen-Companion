package br.com.ps4companion.poc;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Lê uma cópia local do app.db do PS4 (/system_data/priv/mms/app.db,
 * baixada via FTP) somente leitura. É a fonte mais confiável de nome
 * e categoria dos títulos instalados:
 *  - tbl_appbrowse_XX: titleId, titleName, category, contentSize
 *  - tbl_contentinfo (quando existe): titleId, size
 *  - tbl_appinfo: titleId, key, val (TITLE, TITLE_xx, CATEGORY...)
 * O tamanho cru do banco é guardado sem presumir a unidade: quem
 * chama valida bytes × KB contra os pacotes medidos via FTP (o
 * comando SIZE de alguns servidores FTP trunca acima de 4 GiB).
 * Nunca escreve de volta no console.
 */
public class AppDbReader {

    public static class Meta {
        public String name = "";
        public String category = "";
        /** APP_VER real do título (versão do app/patch). */
        public String version = "";
        /** VERSION/CONTENT_VERSION: revisão do pacote, NÃO é a
         *  versão do jogo (costuma ser 01.00 para tudo). Nunca
         *  mostrar como versão instalada. */
        public String packageVersion = "";
        /** Tamanho total cru reportado pelo console no app.db
         *  (contentSize/size), unidade não presumida aqui. */
        public long contentSizeRaw = -1;
    }

    public static Map<String, Meta> read(File dbFile, StringBuilder diag) {
        Map<String, Meta> out = new HashMap<>();
        SQLiteDatabase db = null;
        try {
            db = SQLiteDatabase.openDatabase(dbFile.getAbsolutePath(), null,
                    SQLiteDatabase.OPEN_READONLY);
            Cursor tables = db.rawQuery("SELECT name FROM sqlite_master "
                    + "WHERE type='table'", null);
            java.util.List<String> names = new java.util.ArrayList<>();
            while (tables.moveToNext()) names.add(tables.getString(0));
            tables.close();
            for (String table : names) {
                String lower = table.toLowerCase(Locale.US);
                try {
                    if (lower.startsWith("tbl_appbrowse")
                            || lower.equals("tbl_contentinfo")) {
                        readBrowse(db, table, out);
                    } else if (lower.equals("tbl_appinfo")) {
                        readInfo(db, table, out);
                    }
                } catch (Exception e) {
                    if (diag != null) diag.append("app.db ").append(table)
                            .append(": ").append(e.getMessage()).append('\n');
                }
            }
            if (diag != null) diag.append("app.db: ").append(out.size())
                    .append(" título(s) com metadados\n");
        } catch (Exception e) {
            if (diag != null) diag.append("app.db: ")
                    .append(e.getMessage()).append('\n');
        } finally {
            if (db != null) db.close();
        }
        return out;
    }

    private static Meta meta(Map<String, Meta> out, String id) {
        Meta m = out.get(id);
        if (m == null) { m = new Meta(); out.put(id, m); }
        return m;
    }

    private static void readBrowse(SQLiteDatabase db, String table,
                                   Map<String, Meta> out) {
        Cursor c = db.rawQuery("SELECT * FROM \"" + table + "\"", null);
        try {
            String[] cols = c.getColumnNames();
            int idI = find(cols, "titleid", "title_id");
            int nameI = find(cols, "titlename", "title_name", "name");
            int catI = find(cols, "category");
            int verI = find(cols, "appver", "app_ver", "appversion",
                    "app_version");
            int pkgI = find(cols, "version", "contentversion",
                    "content_version");
            int sizeI = find(cols, "contentsize", "content_size",
                    "size", "totalsize", "total_size");
            if (idI < 0) return;
            while (c.moveToNext()) {
                String id = str(c, idI);
                if (id.isEmpty()) continue;
                Meta m = meta(out, id);
                String name = nameI >= 0 ? str(c, nameI) : "";
                if (!name.isEmpty() && !name.equals(id)) m.name = name;
                String cat = catI >= 0 ? str(c, catI) : "";
                if (!cat.isEmpty()) m.category = cat;
                String ver = verI >= 0 ? str(c, verI) : "";
                if (!ver.isEmpty()) m.version = ver;
                String pkg = pkgI >= 0 ? str(c, pkgI) : "";
                if (!pkg.isEmpty()) m.packageVersion = pkg;
                long size = sizeI >= 0 ? lng(c, sizeI) : -1;
                if (size > m.contentSizeRaw) m.contentSizeRaw = size;
            }
        } finally { c.close(); }
    }

    private static void readInfo(SQLiteDatabase db, String table,
                                 Map<String, Meta> out) {
        Cursor c = db.rawQuery("SELECT * FROM \"" + table + "\"", null);
        try {
            String[] cols = c.getColumnNames();
            int idI = find(cols, "titleid", "title_id");
            int keyI = find(cols, "key");
            int valI = find(cols, "val", "value");
            if (idI < 0 || keyI < 0 || valI < 0) return;
            // TITLE localizado tem prioridade sobre TITLE genérico;
            // guardamos o melhor encontrado por título.
            Map<String, Integer> titleScore = new HashMap<>();
            while (c.moveToNext()) {
                String id = str(c, idI);
                String key = str(c, keyI).toUpperCase(Locale.US);
                String val = str(c, valI);
                if (id.isEmpty() || val.isEmpty()) continue;
                Meta m = meta(out, id);
                if (key.equals("CATEGORY")) {
                    m.category = val;
                } else if (key.equals("APP_VER")
                        || key.equals("APP_VERSION")) {
                    if (!val.isEmpty()) m.version = val;
                } else if (key.equals("VERSION")
                        || key.equals("CONTENT_VERSION")) {
                    // Revisão do pacote (01.00 genérica): guardar
                    // separado, nunca exibir como versão do jogo.
                    if (!val.isEmpty()) m.packageVersion = val;
                } else if (key.equals("CONTENTSIZE")
                        || key.equals("CONTENT_SIZE")
                        || key.equals("SIZE") || key.equals("_SIZE")
                        || key.equals("TOTALSIZE")
                        || key.equals("TOTAL_SIZE")) {
                    try {
                        long size = Long.parseLong(val.trim());
                        if (size > m.contentSizeRaw) {
                            m.contentSizeRaw = size;
                        }
                    } catch (Exception ignored) {}
                } else if (key.equals("TITLE") || key.matches("TITLE_[0-9]{2}")) {
                    int score = key.equals("TITLE") ? 1 : 2;
                    Integer prev = titleScore.get(id);
                    if (prev == null || score >= prev) {
                        if (!val.equals(id)) m.name = val;
                        titleScore.put(id, score);
                    }
                }
            }
        } finally { c.close(); }
    }

    private static int find(String[] cols, String... wanted) {
        for (String w : wanted) {
            for (int i = 0; i < cols.length; i++) {
                if (cols[i].toLowerCase(Locale.US).equals(w)) return i;
            }
        }
        return -1;
    }

    private static String str(Cursor c, int i) {
        if (c.isNull(i)) return "";
        String s = c.getString(i);
        return s == null ? "" : s.trim();
    }

    private static long lng(Cursor c, int i) {
        try {
            if (c.isNull(i)) return -1;
            return c.getLong(i);
        } catch (Exception e) {
            try { return Long.parseLong(str(c, i)); }
            catch (Exception ignored) { return -1; }
        }
    }
}
