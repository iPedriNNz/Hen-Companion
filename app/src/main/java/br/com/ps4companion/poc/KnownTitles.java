package br.com.ps4companion.poc;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;

import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Titulos conhecidos da biblioteca, persistidos entre aberturas.
 * E a base do aviso "novo na biblioteca": toda leitura completa
 * (manual ou automatica) e toda checagem leve de fundo compara
 * os IDs atuais com este conjunto; titulo que nao estava nele
 * gera UMA notificacao (nome + capa quando houver) e entra no
 * conjunto. Primeira sincronizacao de verdade (sem cache e sem
 * base) grava a base em silencio, sem spam da biblioteca toda.
 * Na atualizacao do app, a base nasce do cache local ja existente
 * (library_cache.txt), entao jogo instalado depois da ultima
 * leitura aparece como novo na proxima sincronizacao.
 * Removidos: so log, sem notificacao.
 * Dedupe com o vigia de instalacao: quem notifica primeiro marca
 * o titulo (janela de 30 min) e o outro caminho nao repete.
 */
public final class KnownTitles {

    private static final String PREFS = "ps4_companion";
    private static final String KEY_IDS = "known_title_ids";
    private static final String KEY_BASELINE =
            "known_titles_baseline";
    private static final String KEY_NOTIFIED =
            "new_title_notified";
    private static final long DEDUPE_MS = 30L * 60 * 1000;
    private static final Object LOCK = new Object();

    private KnownTitles() {}

    public static final class Entry {
        public final String id;
        public final String name;
        public final Bitmap cover;

        public Entry(String id, String name, Bitmap cover) {
            this.id = id == null ? "" : id.trim().toUpperCase();
            this.name = name == null ? "" : name.trim();
            this.cover = cover;
        }

        /** Nome real quando conhecido; CUSA so como ultimo recurso. */
        public String label() {
            return !name.isEmpty()
                    && !name.equalsIgnoreCase(id) ? name : id;
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS,
                Context.MODE_PRIVATE);
    }

    public static Set<String> knownIds(Context context) {
        Set<String> out = new HashSet<>();
        String raw = prefs(context).getString(KEY_IDS, "");
        if (raw != null) {
            for (String id : raw.split(",")) {
                id = id.trim().toUpperCase();
                if (!id.isEmpty()) out.add(id);
            }
        }
        return out;
    }

    public static boolean hasBaseline(Context context) {
        return prefs(context).getBoolean(KEY_BASELINE, false);
    }

    private static void save(Context context, Set<String> ids) {
        StringBuilder sb = new StringBuilder();
        for (String id : ids) {
            if (sb.length() > 0) sb.append(',');
            sb.append(id);
        }
        prefs(context).edit()
                .putString(KEY_IDS, sb.toString())
                .putBoolean(KEY_BASELINE, true)
                .apply();
    }

    /**
     * Base inicial a partir do cache local da biblioteca (upgrade
     * de versao / primeira abertura com cache): silenciosa.
     * Sem cache, nao cria base: a primeira leitura completa vira
     * a base, tambem em silencio.
     */
    public static void seedFromLibraryCache(Context context) {
        synchronized (LOCK) {
            if (hasBaseline(context)) return;
            try {
                File meta = new File(context.getFilesDir(),
                        "library_cache.txt");
                if (!meta.exists()) return;
                FileInputStream in = new FileInputStream(meta);
                java.io.ByteArrayOutputStream out =
                        new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
                in.close();
                Set<String> ids = new HashSet<>();
                String content = new String(out.toByteArray(),
                        StandardCharsets.UTF_8);
                for (String line : content.split("\n")) {
                    String[] parts = line.split("\t", -1);
                    if (parts.length >= 1
                            && parts[0].trim().matches(
                                    "[A-Z]{4}[0-9]{5}")) {
                        ids.add(parts[0].trim().toUpperCase());
                    }
                }
                if (!ids.isEmpty()) {
                    save(context, ids);
                    ActionLog.record(context, "library",
                            "base de titulos conhecidos criada "
                                    + "do cache local: "
                                    + ids.size() + " titulos");
                }
            } catch (Throwable ignored) {}
        }
    }

    /** Marca titulo como ja notificado (dedupe entre caminhos). */
    public static void markNotified(Context context, String id) {
        if (id == null || id.trim().isEmpty()) return;
        synchronized (LOCK) {
            SharedPreferences p = prefs(context);
            String raw = p.getString(KEY_NOTIFIED, "");
            long now = System.currentTimeMillis();
            StringBuilder sb = new StringBuilder();
            if (raw != null) {
                for (String part : raw.split(";")) {
                    String[] kv = part.split("=", -1);
                    if (kv.length != 2) continue;
                    try {
                        long at = Long.parseLong(kv[1]);
                        if (now - at < DEDUPE_MS
                                && !kv[0].equalsIgnoreCase(
                                        id.trim())) {
                            if (sb.length() > 0) sb.append(';');
                            sb.append(kv[0]).append('=')
                                    .append(at);
                        }
                    } catch (NumberFormatException ignored) {}
                }
            }
            if (sb.length() > 0) sb.append(';');
            sb.append(id.trim().toUpperCase()).append('=')
                    .append(now);
            p.edit().putString(KEY_NOTIFIED, sb.toString())
                    .apply();
        }
    }

    public static boolean recentlyNotified(Context context,
                                           String id) {
        if (id == null || id.trim().isEmpty()) return false;
        String raw = prefs(context).getString(KEY_NOTIFIED, "");
        if (raw == null) return false;
        long now = System.currentTimeMillis();
        for (String part : raw.split(";")) {
            String[] kv = part.split("=", -1);
            if (kv.length == 2
                    && kv[0].equalsIgnoreCase(id.trim())) {
                try {
                    return now - Long.parseLong(kv[1])
                            < DEDUPE_MS;
                } catch (NumberFormatException ignored) {
                    return false;
                }
            }
        }
        return false;
    }

    /**
     * Compara a leitura atual com a base e notifica os novos.
     * authoritative=true (leitura completa da biblioteca): a base
     * vira exatamente a leitura atual (removidos saem, so com log).
     * authoritative=false (checagem leve de fundo, so lista de
     * pastas): a base so cresce, nunca encolhe por leitura parcial.
     * Retorna quantos titulos novos foram detectados.
     */
    public static int diffAndNotify(Context context,
                                    List<Entry> current,
                                    boolean authoritative) {
        if (current == null || current.isEmpty()) return 0;
        synchronized (LOCK) {
            seedFromLibraryCache(context);
            Set<String> currentIds = new HashSet<>();
            for (Entry e : current) {
                if (!e.id.isEmpty()) currentIds.add(e.id);
            }
            if (currentIds.isEmpty()) return 0;
            if (!hasBaseline(context)) {
                save(context, currentIds);
                ActionLog.record(context, "library",
                        "base de titulos conhecidos criada na "
                                + "primeira sincronizacao: "
                                + currentIds.size()
                                + " titulos (sem aviso)");
                return 0;
            }
            Set<String> known = knownIds(context);
            List<Entry> fresh = new ArrayList<>();
            for (Entry e : current) {
                if (!e.id.isEmpty() && !known.contains(e.id)
                        && !containsId(fresh, e.id)) {
                    fresh.add(e);
                }
            }
            if (authoritative) {
                List<String> removed = new ArrayList<>();
                for (String id : known) {
                    if (!currentIds.contains(id)) {
                        removed.add(id);
                    }
                }
                if (!removed.isEmpty()) {
                    ActionLog.record(context, "library",
                            "titulos removidos da biblioteca: "
                                    + join(removed));
                }
                save(context, currentIds);
            } else {
                Set<String> merged = new HashSet<>(known);
                merged.addAll(currentIds);
                save(context, merged);
            }
            if (fresh.isEmpty()) return 0;
            List<Entry> toNotify = new ArrayList<>();
            for (Entry e : fresh) {
                if (recentlyNotified(context, e.id)) {
                    ActionLog.record(context, "library",
                            "titulo novo ja notificado por "
                                    + "outro caminho: " + e.label()
                                    + " (" + e.id + ")");
                } else {
                    toNotify.add(e);
                }
            }
            for (Entry e : fresh) markNotified(context, e.id);
            if (!toNotify.isEmpty()) {
                notifyFresh(context, toNotify);
            }
            return fresh.size();
        }
    }

    private static boolean containsId(List<Entry> list,
                                      String id) {
        for (Entry e : list) {
            if (e.id.equals(id)) return true;
        }
        return false;
    }

    private static String join(List<String> items) {
        StringBuilder sb = new StringBuilder();
        for (String s : items) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(s);
        }
        return sb.toString();
    }

    private static void notifyFresh(Context context,
                                    List<Entry> fresh) {
        if (fresh.size() <= 3) {
            for (Entry e : fresh) {
                ActionLog.record(context, "library",
                        "novo na biblioteca: " + e.label()
                                + " (" + e.id + ")");
                TransferNotifier note = new TransferNotifier(
                        context, "notify_install", "library",
                        context.getString(
                                R.string.library_new_title));
                note.finish(context.getString(
                        R.string.library_new_body, e.label()),
                        e.cover);
            }
        } else {
            List<String> names = new ArrayList<>();
            for (Entry e : fresh) names.add(e.label());
            ActionLog.record(context, "library",
                    fresh.size() + " novos na biblioteca: "
                            + join(names));
            TransferNotifier note = new TransferNotifier(
                    context, "notify_install", "library",
                    context.getString(
                            R.string.library_new_many_title,
                            fresh.size()));
            note.finish(join(names), fresh.get(0).cover);
        }
    }
}
