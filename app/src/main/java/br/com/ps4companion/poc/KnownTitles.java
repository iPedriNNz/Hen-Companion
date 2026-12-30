package br.com.ps4companion.poc;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;

import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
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
    private static final String KEY_VERSIONS =
            "known_title_versions";
    private static final String KEY_DEFERRED =
            "known_title_deferred";
    private static final long DEDUPE_MS = 30L * 60 * 1000;
    private static final Object LOCK = new Object();

    private KnownTitles() {}

    /**
     * Titulo interno/do sistema, nunca e instalacao do usuario:
     * CUSA00001 (placeholder interno que vive em /user/patch sem
     * estar na biblioteca) e a familia NPXS (shell do sistema).
     * Nunca notifica, nunca entra na base de conhecidos.
     */
    public static boolean isInternalTitle(String id) {
        if (id == null) return true;
        String u = id.trim().toUpperCase();
        return u.isEmpty() || u.equals("CUSA00001")
                || u.equals("CUSA00000") || u.startsWith("NPXS");
    }

    public static final int KIND_UNKNOWN = 0;
    public static final int KIND_GAME = 1;
    public static final int KIND_APP = 2;

    public static final class Entry {
        public final String id;
        public final String name;
        public final Bitmap cover;
        public final String version;
        public final int kind;

        public Entry(String id, String name, Bitmap cover) {
            this(id, name, cover, "");
        }

        public Entry(String id, String name, Bitmap cover,
                     String version) {
            this(id, name, cover, version, KIND_UNKNOWN);
        }

        public Entry(String id, String name, Bitmap cover,
                     String version, int kind) {
            this.id = id == null ? "" : id.trim().toUpperCase();
            this.name = name == null ? "" : name.trim();
            this.cover = cover;
            this.version = normalizeVersion(version);
            this.kind = kind;
        }

        /** Nome real quando conhecido; CUSA so como ultimo recurso. */
        public String label() {
            return !name.isEmpty()
                    && !name.equalsIgnoreCase(id) ? name : id;
        }
    }

    /**
     * Jogo ou app, mesma regra da biblioteca: correcao manual
     * manda; prefixos/nomes conhecidos de app; categoria gd/bd
     * = jogo, outra categoria = app; sem categoria, CUSA = jogo
     * e o resto = app. Sem nome nem categoria e ID fora do
     * padrao, KIND_UNKNOWN (texto neutro).
     */
    public static int classify(Context context, String id,
                               String category, String name) {
        String upperId = id == null ? ""
                : id.trim().toUpperCase();
        if (upperId.isEmpty()) return KIND_UNKNOWN;
        SharedPreferences p = prefs(context);
        java.util.Set<String> ovApp = p.getStringSet(
                "cat_override_app", null);
        java.util.Set<String> ovGame = p.getStringSet(
                "cat_override_game", null);
        if (ovApp != null && ovApp.contains(upperId)) {
            return KIND_APP;
        }
        if (ovGame != null && ovGame.contains(upperId)) {
            return KIND_GAME;
        }
        String[] appPrefixes = {"PSBX", "LSOI", "EHP", "APOL",
                "BREW", "CHTM", "NPXS", "PKGI", "HBRE", "ITEM",
                "ORBIS", "REACT", "DEBUG", "PS4X", "GOLD",
                "WEBR", "FTP"};
        for (String pre : appPrefixes) {
            if (upperId.startsWith(pre)) return KIND_APP;
        }
        if (upperId.equals("CUSA01015")) return KIND_APP;
        String n = name == null ? ""
                : name.toLowerCase(java.util.Locale.US);
        String[] appNames = {"youtube", "netflix", "spotify",
                "twitch", "disney+", "hbo max", "prime video",
                "crunchyroll", "cloud gaming",
                "plugin installer", "ehpit", "pkg store",
                "homebrew", "apollo", "cheats", "file manager",
                "media player", "web browser", "store installer",
                "theme installer", "save mounter", "ftp server",
                "remote package installer"};
        for (String a : appNames) {
            if (n.contains(a)) return KIND_APP;
        }
        if (n.trim().equals("rpi")) return KIND_APP;
        if (n.endsWith(" store") || n.contains(" store ")) {
            return KIND_APP;
        }
        String cat = category == null ? ""
                : category.trim().toLowerCase(
                        java.util.Locale.US);
        if (cat.equals("gd") || cat.equals("bd")) {
            return KIND_GAME;
        }
        if (!cat.isEmpty()) return KIND_APP;
        if (n.isEmpty()
                && !upperId.matches("[A-Z]{4}[0-9]{5}")) {
            return KIND_UNKNOWN;
        }
        return upperId.startsWith("CUSA")
                ? KIND_GAME : KIND_APP;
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

    /** Versoes conhecidas por titulo (APP_VER da biblioteca). */
    public static Map<String, String> knownVersions(
            Context context) {
        Map<String, String> out = new HashMap<>();
        String raw = prefs(context).getString(KEY_VERSIONS, "");
        if (raw != null) {
            for (String part : raw.split(";")) {
                int eq = part.indexOf('=');
                if (eq <= 0) continue;
                String id = part.substring(0, eq).trim()
                        .toUpperCase();
                String ver = normalizeVersion(
                        part.substring(eq + 1));
                if (!id.isEmpty() && !ver.isEmpty()) {
                    out.put(id, ver);
                }
            }
        }
        return out;
    }

    /** "01.09"/"v1.09" -> "1.09"; vazio continua vazio. */
    public static String normalizeVersion(String v) {
        if (v == null) return "";
        String n = v.trim();
        if (n.startsWith("v") || n.startsWith("V")) {
            n = n.substring(1).trim();
        }
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("0*(\\d+)\\.(\\d+)").matcher(n);
        if (m.matches()) return m.group(1) + "." + m.group(2);
        return n;
    }

    /** Compara versoes numericas por segmento; <0, 0, >0. */
    public static int compareVersion(String a, String b) {
        String[] pa = normalizeVersion(a).split("[^0-9]+");
        String[] pb = normalizeVersion(b).split("[^0-9]+");
        int len = Math.max(pa.length, pb.length);
        for (int i = 0; i < len; i++) {
            long va = i < pa.length && !pa[i].isEmpty()
                    ? Long.parseLong(pa[i]) : 0;
            long vb = i < pb.length && !pb[i].isEmpty()
                    ? Long.parseLong(pb[i]) : 0;
            if (va != vb) return va < vb ? -1 : 1;
        }
        return 0;
    }

    public static boolean hasBaseline(Context context) {
        return prefs(context).getBoolean(KEY_BASELINE, false);
    }

    private static void save(Context context, Set<String> ids) {
        save(context, ids, knownVersions(context));
    }

    private static void save(Context context, Set<String> ids,
                             Map<String, String> versions) {
        StringBuilder sb = new StringBuilder();
        for (String id : ids) {
            if (sb.length() > 0) sb.append(',');
            sb.append(id);
        }
        StringBuilder vs = new StringBuilder();
        for (String id : ids) {
            String ver = versions == null ? null
                    : versions.get(id);
            if (ver == null || ver.isEmpty()) continue;
            if (vs.length() > 0) vs.append(';');
            vs.append(id).append('=').append(ver);
        }
        prefs(context).edit()
                .putString(KEY_IDS, sb.toString())
                .putString(KEY_VERSIONS, vs.toString())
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
            if (hasBaseline(context)
                    && !knownVersions(context).isEmpty()) {
                return;
            }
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
                Map<String, String> versions =
                        new HashMap<>();
                String content = new String(out.toByteArray(),
                        StandardCharsets.UTF_8);
                for (String line : content.split("\n")) {
                    String[] parts = line.split("\t", -1);
                    if (parts.length >= 1
                            && parts[0].trim().matches(
                                    "[A-Z]{4}[0-9]{5}")) {
                        String id = parts[0].trim()
                                .toUpperCase();
                        if (isInternalTitle(id)) continue;
                        ids.add(id);
                        // Versao do cache (coluna 5): base
                        // silenciosa p/ detectar patch depois.
                        // Generica 1.00 sem confirmacao nao entra.
                        if (parts.length >= 5) {
                            String ver = normalizeVersion(
                                    parts[4]);
                            if (!ver.isEmpty()
                                    && !ver.equals("1.00")
                                    && !ver.equals("1.0")
                                    && !ver.equals("0.00")) {
                                versions.put(id, ver);
                            }
                        }
                    }
                }
                if (!ids.isEmpty()) {
                    if (hasBaseline(context)) {
                        // Base ja existia sem versoes (upgrade):
                        // completa do cache, sem mexer nos IDs.
                        Set<String> known = knownIds(context);
                        Map<String, String> fill =
                                new HashMap<>();
                        for (Map.Entry<String, String> e
                                : versions.entrySet()) {
                            if (known.contains(e.getKey())) {
                                fill.put(e.getKey(),
                                        e.getValue());
                            }
                        }
                        if (!fill.isEmpty()) {
                            save(context, known, fill);
                            ActionLog.record(context,
                                    "library",
                                    "versoes conhecidas "
                                            + "completadas do "
                                            + "cache local: "
                                            + fill.size()
                                            + " titulos");
                        }
                    } else {
                        save(context, ids, versions);
                        ActionLog.record(context, "library",
                                "base de titulos conhecidos "
                                        + "criada do cache "
                                        + "local: " + ids.size()
                                        + " titulos");
                    }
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

    /** Novo evento de instalacao do mesmo titulo (reinstalacao):
     *  limpa o dedupe antigo p/ o aviso de novo nao ser suprimido
     *  pela janela de 30 min de um evento anterior. */
    public static void clearNotified(Context context, String id) {
        if (id == null || id.trim().isEmpty()) return;
        synchronized (LOCK) {
            SharedPreferences p = prefs(context);
            String raw = p.getString(KEY_NOTIFIED, "");
            StringBuilder sb = new StringBuilder();
            if (raw != null) {
                for (String part : raw.split(";")) {
                    String[] kv = part.split("=", -1);
                    if (kv.length == 2 && !kv[0]
                            .equalsIgnoreCase(id.trim())) {
                        if (sb.length() > 0) sb.append(';');
                        sb.append(part);
                    }
                }
            }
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

    /** Titulo sem nome ja adiado numa leitura anterior? */
    private static boolean deferredSeenBefore(
            Context context, String id) {
        String raw = prefs(context).getString(KEY_DEFERRED, "");
        if (raw == null) return false;
        for (String part : raw.split(",")) {
            if (part.trim().equalsIgnoreCase(id)) return true;
        }
        return false;
    }

    private static void saveDeferred(Context context,
                                     Set<String> deferred) {
        StringBuilder sb = new StringBuilder();
        for (String id : deferred) {
            if (sb.length() > 0) sb.append(',');
            sb.append(id);
        }
        prefs(context).edit()
                .putString(KEY_DEFERRED, sb.toString())
                .apply();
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
            // NAO semear do cache aqui: a leitura que chamou o
            // diff pode ter acabado de gravar o cache ja com o
            // titulo novo, e a base nasceria consumindo ele em
            // silencio (manual reconhecia sem notificar). A
            // semeadura acontece na abertura do app/servico.
            Set<String> currentIds = new HashSet<>();
            Map<String, Entry> byId = new HashMap<>();
            for (Entry e : current) {
                if (!e.id.isEmpty()
                        && !isInternalTitle(e.id)) {
                    currentIds.add(e.id);
                    if (!byId.containsKey(e.id)) {
                        byId.put(e.id, e);
                    }
                }
            }
            if (currentIds.isEmpty()) return 0;
            if (!hasBaseline(context)) {
                Map<String, String> versions =
                        new HashMap<>();
                for (Entry e : byId.values()) {
                    if (!e.version.isEmpty()) {
                        versions.put(e.id, e.version);
                    }
                }
                save(context, currentIds, versions);
                ActionLog.record(context, "library",
                        "base de titulos conhecidos criada na "
                                + "primeira sincronizacao: "
                                + currentIds.size()
                                + " titulos (sem aviso)");
                return 0;
            }
            Set<String> known = knownIds(context);
            Map<String, String> knownVer =
                    knownVersions(context);
            List<Entry> fresh = new ArrayList<>();
            // Mudanca de versao: conhecido, versao antiga e nova
            // nao-vazias e diferentes. Versao aparecendo onde era
            // vazia entra em silencio; leitura vazia nunca apaga
            // nem avisa.
            List<Entry> changed = new ArrayList<>();
            Map<String, String> changedFrom =
                    new HashMap<>();
            java.util.Set<String> deferred =
                    new java.util.HashSet<>();
            for (Entry e : byId.values()) {
                if (!known.contains(e.id)) {
                    // Sem nome do param.sfo (vazio ou o proprio
                    // ID): pode ser pasta interna/residuo ou
                    // instalacao ainda sem metadados. Nao
                    // notifica e nao entra na base agora; se
                    // ganhar nome numa proxima leitura, avisa
                    // como novo entao.
                    if ((e.name.isEmpty()
                            || e.name.equalsIgnoreCase(e.id))
                            && !deferredSeenBefore(context,
                                    e.id)) {
                        // 1a vez sem nome: adia (metadados
                        // podem estar sendo escritos). Se
                        // continuar presente na proxima
                        // leitura, e titulo real instalado
                        // (arquivo pequeno/homebrew sem nome
                        // legivel) e avisa com o codigo em
                        // vez de sumir para sempre.
                        deferred.add(e.id);
                    } else {
                        fresh.add(e);
                    }
                } else {
                    String oldVer = knownVer.get(e.id);
                    // Patch em jogo que era 1.00/sem versao:
                    // versao aparecendo e atualizacao concluida
                    // e avisa igual instalacao (antes entrava
                    // em silencio). Base de versoes vazia
                    // (upgrade) nao gera spam.
                    if (!e.version.isEmpty()
                            && !knownVer.isEmpty()
                            && ((oldVer == null
                                    || oldVer.isEmpty())
                                    || compareVersion(oldVer,
                                            e.version) != 0)) {
                        changed.add(e);
                        changedFrom.put(e.id,
                                oldVer == null
                                        || oldVer.isEmpty()
                                        ? "1.00" : oldVer);
                    }
                }
            }
            // Nova base de versoes: leitura nao-vazia manda;
            // vazia mantem a conhecida.
            Map<String, String> versions =
                    new HashMap<>(knownVer);
            for (Entry e : byId.values()) {
                if (!e.version.isEmpty()) {
                    versions.put(e.id, e.version);
                }
            }
            if (!deferred.isEmpty()) {
                ActionLog.record(context, "library",
                        "titulos sem nome do param.sfo "
                                + "ignorados por ora: "
                                + join(new ArrayList<>(deferred)));
                currentIds.removeAll(deferred);
            }
            saveDeferred(context, deferred);
            if (authoritative) {
                List<String> removed = new ArrayList<>();
                for (String id : known) {
                    if (!currentIds.contains(id)
                            && !deferred.contains(id)
                            && !isInternalTitle(id)) {
                        removed.add(id);
                        versions.remove(id);
                        // Desinstalou: reinstalar e evento
                        // novo, dedupe antigo nao suprime.
                        clearNotified(context, id);
                    }
                }
                if (!removed.isEmpty()) {
                    ActionLog.record(context, "library",
                            "titulos removidos da biblioteca: "
                                    + join(removed));
                }
                Set<String> kept = new HashSet<>(currentIds);
                for (String id : deferred) {
                    if (known.contains(id)) kept.add(id);
                }
                save(context, kept, versions);
            } else {
                Set<String> merged = new HashSet<>(known);
                merged.addAll(currentIds);
                save(context, merged, versions);
            }
            // Reconciliacao: titulo presente na biblioteca com
            // nome legivel conclui qualquer acompanhamento do
            // vigia, mesmo se ja era conhecido (antes so novo/
            // atualizado confirmava e o progresso ficava preso).
            for (Entry e : byId.values()) {
                if (!e.name.isEmpty()
                        && !e.name.equalsIgnoreCase(e.id)) {
                    MainActivity.onLibraryTitleConfirmed(
                            e.id, e.label(), e.cover, false);
                }
            }
            if (!changed.isEmpty()) {
                for (Entry e : changed) {
                    MainActivity.onLibraryTitleConfirmed(
                            e.id, e.label(), e.cover);
                }
                notifyChanged(context, changed, changedFrom);
            }
            if (fresh.isEmpty()) return changed.size();
            List<Entry> toNotify = new ArrayList<>();
            for (Entry e : fresh) {
                if (MainActivity.isInstallBeingTracked(
                        e.id, e.label())) {
                    // Vigia/RPI ja acompanha e posta a
                    // conclusao: sem "novo app" duplicado.
                    ActionLog.record(context, "library",
                            "titulo novo ja acompanhado "
                                    + "pelo vigia/RPI: "
                                    + e.label() + " (" + e.id
                                    + ")");
                } else if (recentlyNotified(context, e.id)) {
                    ActionLog.record(context, "library",
                            "titulo novo ja notificado por "
                                    + "outro caminho: " + e.label()
                                    + " (" + e.id + ")");
                } else {
                    toNotify.add(e);
                }
            }
            for (Entry e : toNotify) {
                // So marca quem foi avisado: suprimido pelo
                // dedupe nao renova a janela de 30 min.
                markNotified(context, e.id);
            }
            for (Entry e : fresh) {
                MainActivity.onLibraryTitleConfirmed(
                        e.id, e.label(), e.cover);
            }
            if (!toNotify.isEmpty()) {
                notifyFresh(context, toNotify);
            }
            return fresh.size() + changed.size();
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

    private static void notifyChanged(Context context,
            List<Entry> changed,
            Map<String, String> changedFrom) {
        if (changed.size() <= 3) {
            for (Entry e : changed) {
                String from = changedFrom.get(e.id);
                boolean upgrade = compareVersion(from,
                        e.version) < 0;
                ActionLog.record(context, "library",
                        (upgrade ? "atualizado: "
                                : "versao alterada: ")
                                + e.label() + " (" + e.id
                                + ") v" + from + " -> v"
                                + e.version);
                int titleRes = upgrade
                        ? e.kind == KIND_GAME
                        ? R.string.library_updated_game_title
                        : e.kind == KIND_APP
                        ? R.string.library_updated_app_title
                        : R.string.library_updated_title
                        : e.kind == KIND_GAME
                        ? R.string.library_changed_game_title
                        : e.kind == KIND_APP
                        ? R.string.library_changed_app_title
                        : R.string.library_changed_title;
                TransferNotifier note = new TransferNotifier(
                        context, "notify_install", "library",
                        context.getString(titleRes));
                note.finish(context.getString(
                        R.string.library_updated_body,
                        e.label(), from, e.version), e.cover);
            }
        } else {
            List<String> parts = new ArrayList<>();
            for (Entry e : changed) {
                parts.add(e.label() + " v"
                        + changedFrom.get(e.id) + " -> v"
                        + e.version);
            }
            ActionLog.record(context, "library",
                    changed.size() + " titulos com versao "
                            + "alterada: " + join(parts));
            TransferNotifier note = new TransferNotifier(
                    context, "notify_install", "library",
                    context.getString(
                            R.string.library_updated_many_title,
                            changed.size()));
            note.finish(join(parts), changed.get(0).cover);
        }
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
                        context.getString(e.kind == KIND_GAME
                                ? R.string.library_new_game_title
                                : e.kind == KIND_APP
                                ? R.string.library_new_app_title
                                : R.string.library_new_title));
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
