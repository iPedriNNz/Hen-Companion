package br.com.ps4companion.poc;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Modelo e interpretação do banco de troféus do PS4 (trophy_local.db).
 *
 * O esquema exato varia entre firmwares/ferramentas da cena, então a
 * leitura é flexível: tabelas tbl_trophy_title / tbl_trophy_flag (ou
 * nomes parecidos) e colunas procuradas por uma lista de candidatos.
 * Nada aqui inventa número: sem coluna reconhecida, o campo fica vazio
 * e o diagnóstico mostra as tabelas/colunas encontradas.
 *
 * Graus conhecidos: 1=platina, 2=ouro, 3=prata, 4=bronze
 * (algumas bases usam 0=platina..3=bronze; detectado e normalizado).
 *
 * Classe pura (sem Android) para poder testar fora do aparelho.
 */
public class TrophyData {

    public static final int GRADE_PLATINUM = 1;
    public static final int GRADE_GOLD = 2;
    public static final int GRADE_SILVER = 3;
    public static final int GRADE_BRONZE = 4;

    private static final Pattern NP_COMM = Pattern.compile("NPWR[0-9]{5}_[0-9]{2}");
    private static final Pattern TITLE_ID = Pattern.compile("[A-Z]{4}[0-9]{5}");

    public static class Item {
        public String id = "";
        public String name = "";
        public String description = "";
        public int grade = 0; // 1 platina .. 4 bronze, 0 desconhecido
        public boolean unlocked = false;
        public boolean hidden = false;
        public String unlockTime = ""; // já formatado, ou "" se não houver
        public long unlockEpochMs = -1; // -1 = sem data parseável
        public String unlockRaw = "";   // time_unlocked cru (diagnóstico)
        public String unlockRawUc = ""; // time_unlocked_uc cru (diagnóstico)
    }

    public static class TrophySet {
        public String userId = "";
        public String key = "";        // chave interna do banco
        public String npCommId = "";   // ex.: NPWR04914_00
        public String titleId = "";    // ex.: CUSA12345 (quando o banco traz)
        public String name = "";
        public int total = 0;
        public int unlocked = 0;
        public int progress = 0;       // %
        public final int[] gradeUnlocked = new int[5]; // índice = grau
        public final int[] gradeTotal = new int[5];
        public String lastUnlocked = "";
        public String iconLocation = "";
        public final List<Item> items = new ArrayList<>();

        public int missing() { return Math.max(0, total - unlocked); }
    }

    public static class Result {
        public final List<TrophySet> sets = new ArrayList<>();
        public final int[] gradeUnlocked = new int[5];
        public final int[] gradeTotal = new int[5];
        public int totalUnlocked = 0;
        public int totalTrophies = 0;
        public boolean schemaRecognized = false;
    }

    /**
     * Monta os conjuntos a partir das linhas cruas das tabelas.
     * titleRows: linhas da tabela de conjuntos (pode ser vazia).
     * flagRows: linhas da tabela de troféus individuais (pode ser vazia).
     */
    public static Result build(String userId,
                               List<Map<String, Object>> titleRows,
                               List<Map<String, Object>> flagRows) {
        Result result = new Result();
        Map<String, TrophySet> byKey = new HashMap<>();
        List<TrophySet> sets = new ArrayList<>();

        if (titleRows != null) {
            for (Map<String, Object> row : titleRows) {
                TrophySet set = new TrophySet();
                set.userId = userId;
                set.key = firstString(row, "id", "trophy_title_id",
                        "title_index", "index", "set_id");
                // title_id pode ser chave interna numérica, NP comm ou CUSA
                String titleIdCol = firstString(row, "title_id", "np_title_id",
                        "titleid", "np_comm_id", "np_communication_id",
                        "communication_id");
                if (set.key.isEmpty() && isNumeric(titleIdCol)) {
                    set.key = titleIdCol;
                }
                set.npCommId = findPattern(row, NP_COMM);
                set.titleId = findPattern(row, TITLE_ID);
                set.iconLocation = firstString(row, "icon_location",
                        "iconlocation", "icon_path", "icon");
                set.name = firstString(row, "title_name", "name",
                        "trophy_title_name", "game_name", "title");
                if (NP_COMM.matcher(set.name).matches()
                        || TITLE_ID.matcher(set.name).matches()) {
                    set.name = "";
                }
                if (set.name.isEmpty()) {
                    set.name = !set.npCommId.isEmpty() ? set.npCommId
                            : (!set.titleId.isEmpty() ? set.titleId
                            : set.key);
                }
                // Contagens de reserva (usadas só se não houver itens)
                set.total = (int) firstLong(row, -1, "trophy_num",
                        "total_trophy_num", "defined_trophy_num",
                        "num_trophies", "trophy_count", "total");
                set.unlocked = (int) firstLong(row, -1, "unlocked_trophy_num",
                        "earned_trophy_num", "unlocked_num", "earned_num");
                long progress = firstLong(row, -1, "progress", "percentage",
                        "percent");
                if (progress >= 0 && progress <= 100) {
                    set.progress = (int) progress;
                }
                readGradeCounts(row, set);
                if (set.total < 0) set.total = 0;
                if (set.unlocked < 0) set.unlocked = 0;
                sets.add(set);
                register(byKey, set);
            }
        }

        if (flagRows != null && !flagRows.isEmpty()) {
            boolean zeroBasedGrades = false;
            for (Map<String, Object> row : flagRows) {
                Object g = firstValue(row, "grade", "trophy_grade",
                        "type", "trophy_type");
                if (g instanceof Number && ((Number) g).intValue() == 0) {
                    zeroBasedGrades = true;
                    break;
                }
            }
            for (Map<String, Object> row : flagRows) {
                String groupKey = firstString(row, "trophy_title_id",
                        "title_id", "set_id", "title_index", "parent_id",
                        "np_comm_id", "np_communication_id");
                TrophySet set = byKey.get(groupKey);
                if (set == null) {
                    // Sem linha de conjunto correspondente: cria um
                    // conjunto só com o que a linha de troféu informa.
                    set = new TrophySet();
                    set.userId = userId;
                    set.key = groupKey;
                    Matcher m = NP_COMM.matcher(groupKey);
                    if (m.find()) set.npCommId = m.group();
                    Matcher t = TITLE_ID.matcher(groupKey);
                    if (t.find()) set.titleId = t.group();
                    set.name = firstString(row, "title_name", "game_name");
                    if (set.name.isEmpty()) {
                        set.name = !set.npCommId.isEmpty() ? set.npCommId
                                : groupKey;
                    }
                    sets.add(set);
                    register(byKey, set);
                }
                Item item = new Item();
                item.id = firstString(row, "trophy_id", "id", "index",
                        "trophy_index");
                item.name = firstString(row, "trophy_name", "name", "title");
                item.description = firstString(row, "description", "detail",
                        "trophy_detail", "desc");
                item.grade = parseGrade(firstValue(row, "grade",
                        "trophy_grade", "type", "trophy_type"),
                        zeroBasedGrades);
                Object timeRaw = firstValue(row, "time_unlocked",
                        "unlocked_time", "unlock_time", "earned_time",
                        "date_unlocked", "timestamp");
                Object timeRawUc = firstValue(row, "time_unlocked_uc",
                        "unlocked_time_uc", "unlock_time_uc");
                item.unlockRaw = rawShort(timeRaw);
                item.unlockRawUc = rawShort(timeRawUc);
                long unlockedFlag = firstLong(row, -1, "unlocked", "earned",
                        "is_unlocked", "unlock_flag");
                if (unlockedFlag >= 0) {
                    item.unlocked = unlockedFlag != 0;
                } else {
                    item.unlocked = timeRaw != null
                            && !String.valueOf(timeRaw).trim().isEmpty()
                            && !"0".equals(String.valueOf(timeRaw).trim());
                }
                item.hidden = firstLong(row, 0, "hidden", "is_hidden") != 0;
                if (item.unlocked) {
                    item.unlockTime = formatUnlockTime(timeRaw);
                    item.unlockEpochMs = parseUnlockEpochMs(timeRaw);
                    if ((item.unlockTime.isEmpty()
                            || item.unlockEpochMs <= 0)
                            && timeRawUc != null) {
                        // Fallback: data útil pode estar só no _uc.
                        item.unlockTime = formatUnlockTime(timeRawUc);
                        item.unlockEpochMs =
                                parseUnlockEpochMs(timeRawUc);
                    }
                }
                set.items.add(item);
            }
        }

        for (TrophySet set : sets) {
            if (!set.items.isEmpty()) {
                // Itens mandam: recalcula totais a partir deles.
                set.total = set.items.size();
                set.unlocked = 0;
                for (int g = 1; g <= 4; g++) {
                    set.gradeUnlocked[g] = 0;
                    set.gradeTotal[g] = 0;
                }
                for (Item item : set.items) {
                    if (item.grade >= 1 && item.grade <= 4) {
                        set.gradeTotal[item.grade]++;
                        if (item.unlocked) set.gradeUnlocked[item.grade]++;
                    }
                    if (item.unlocked) {
                        set.unlocked++;
                        if (!item.unlockTime.isEmpty()
                                && item.unlockTime.compareTo(
                                        set.lastUnlocked) > 0) {
                            set.lastUnlocked = item.unlockTime;
                        }
                    }
                }
                Collections.sort(set.items, new Comparator<Item>() {
                    @Override public int compare(Item a, Item b) {
                        int ga = a.grade == 0 ? 9 : a.grade;
                        int gb = b.grade == 0 ? 9 : b.grade;
                        if (ga != gb) return ga - gb;
                        return compareNumeric(a.id, b.id);
                    }
                });
            }
            if (set.total > 0) {
                set.progress = Math.round(set.unlocked * 100f / set.total);
            }
            result.sets.add(set);
            result.totalUnlocked += set.unlocked;
            result.totalTrophies += set.total;
            for (int g = 1; g <= 4; g++) {
                result.gradeUnlocked[g] += set.gradeUnlocked[g];
                result.gradeTotal[g] += set.gradeTotal[g];
            }
        }

        Collections.sort(result.sets, new Comparator<TrophySet>() {
            @Override public int compare(TrophySet a, TrophySet b) {
                if (a.progress != b.progress) return b.progress - a.progress;
                if (a.unlocked != b.unlocked) return b.unlocked - a.unlocked;
                return a.name.compareToIgnoreCase(b.name);
            }
        });
        result.schemaRecognized = !result.sets.isEmpty();
        return result;
    }

    /** Um troféu conquistado junto do jogo ao qual ele pertence. */
    public static class RecentUnlock {
        public final TrophySet set;
        public final Item item;
        RecentUnlock(TrophySet set, Item item) {
            this.set = set;
            this.item = item;
        }
        public boolean hasDate() {
            return item.unlockTime != null && !item.unlockTime.isEmpty();
        }
    }

    /**
     * Últimas conquistas: troféus conquistados de todos os conjuntos.
     * Com data de desbloqueio, ordena do mais recente para o mais
     * antigo (unlockTime já vem formatado "yyyy-MM-dd HH:mm", que
     * ordena igual como texto). Troféus sem data vão para o fim, na
     * ordem em que aparecem nos conjuntos — sem prometer ordem
     * cronológica para eles. A tela avisa quando falta data.
     */
    public static List<RecentUnlock> recentUnlocks(List<TrophySet> sets,
                                                   int limit) {
        List<RecentUnlock> all = new ArrayList<>();
        if (sets != null) {
            for (TrophySet set : sets) {
                for (Item item : set.items) {
                    if (item.unlocked) all.add(new RecentUnlock(set, item));
                }
            }
        }
        Collections.sort(all, new Comparator<RecentUnlock>() {
            @Override public int compare(RecentUnlock a, RecentUnlock b) {
                if (a.item.unlockEpochMs > 0
                        && b.item.unlockEpochMs > 0) {
                    return Long.compare(b.item.unlockEpochMs,
                            a.item.unlockEpochMs);
                }
                if (a.hasDate() && b.hasDate()) {
                    return b.item.unlockTime.compareTo(a.item.unlockTime);
                }
                if (a.hasDate()) return -1;
                if (b.hasDate()) return 1;
                return 0; // sem data: mantém a ordem original (estável)
            }
        });
        if (limit > 0 && all.size() > limit) {
            return new ArrayList<>(all.subList(0, limit));
        }
        return all;
    }

    /** Casa um conjunto com um jogo da biblioteca pelo title ID. */
    public static TrophySet findForTitleId(List<TrophySet> sets,
                                           String titleId) {
        if (sets == null || titleId == null || titleId.isEmpty()) return null;
        for (TrophySet set : sets) {
            if (titleId.equalsIgnoreCase(set.titleId)) return set;
        }
        return null;
    }

    static int parseGrade(Object raw, boolean zeroBased) {
        if (raw == null) return 0;
        if (raw instanceof Number) {
            int v = ((Number) raw).intValue();
            if (zeroBased && v >= 0 && v <= 3) return v + 1;
            if (v >= 1 && v <= 4) return v;
            return 0;
        }
        String s = String.valueOf(raw).trim().toLowerCase(Locale.US);
        if (s.startsWith("plat") || s.equals("p")) return GRADE_PLATINUM;
        if (s.startsWith("gold") || s.startsWith("ouro") || s.equals("g")) {
            return GRADE_GOLD;
        }
        if (s.startsWith("silv") || s.startsWith("prata") || s.equals("s")) {
            return GRADE_SILVER;
        }
        if (s.startsWith("bron") || s.equals("b")) return GRADE_BRONZE;
        try {
            return parseGrade(Integer.valueOf(s), zeroBased);
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Formata o instante de conquista. Aceita epoch em segundos/ms/us,
     * ticks do RTC do PS4 (microssegundos desde o ano 1) e texto ISO.
     * Valor não reconhecido volta vazio — sem inventar data.
     */
    static long parseUnlockEpochMs(Object raw) {
        if (raw == null) return -1;
        long v;
        if (raw instanceof Number) {
            v = ((Number) raw).longValue();
        } else {
            String t = String.valueOf(raw).trim();
            if (t.isEmpty()) return -1;
            try { v = Long.parseLong(t); }
            catch (Exception e) {
                // Texto ISO do banco (ex. 2026-12-24T04:11:23.00Z):
                // Z/offset = instante absoluto, converter pra epoch;
                // sem fuso, o PS4 grava em UTC. A exibicao depois
                // converte epoch -> fuso local uma vez so.
                return parseIsoEpochMs(t);
            }
        }
        if (v <= 0) return -1;
        long epochMs;
        if (v > 10000000000000000L) {          // ticks RTC (us desde ano 1)
            epochMs = v / 1000L - 62135596800000L;
        } else if (v > 100000000000000L) {     // microssegundos epoch
            epochMs = v / 1000L;
        } else if (v > 100000000000L) {        // milissegundos epoch
            epochMs = v;
        } else if (v > 1000000000L) {          // segundos epoch
            epochMs = v * 1000L;
        } else {
            return -1;
        }
        return epochMs > 0 ? epochMs : -1;
    }

    /** ISO 8601 -> epoch ms. Aceita fracao de qualquer tamanho,
     *  Z, offset +HH:mm/+HHmm e sem fuso (tratado como UTC).
     *  Nao reconhecido: -1, sem inventar. */
    static long parseIsoEpochMs(String t) {
        if (t == null) return -1;
        String s = t.trim().replace(' ', 'T');
        if (s.length() < 16 || !Character.isDigit(s.charAt(0))) {
            return -1;
        }
        // Normaliza fracao pra 3 digitos (SSS)
        int dot = s.indexOf('.');
        if (dot > 0) {
            int end = dot + 1;
            while (end < s.length()
                    && Character.isDigit(s.charAt(end))) end++;
            String frac = s.substring(dot + 1, end);
            if (frac.length() > 3) frac = frac.substring(0, 3);
            while (frac.length() < 3) frac += "0";
            s = s.substring(0, dot + 1) + frac + s.substring(end);
        }
        String[] patterns;
        boolean utc = false;
        if (s.endsWith("Z") || s.endsWith("z")) {
            utc = true;
            s = s.substring(0, s.length() - 1);
            patterns = dot > 0
                    ? new String[]{"yyyy-MM-dd'T'HH:mm:ss.SSS"}
                    : new String[]{"yyyy-MM-dd'T'HH:mm:ss",
                            "yyyy-MM-dd'T'HH:mm"};
        } else if (s.matches(".*[+-]\\d{2}:\\d{2}$")) {
            patterns = dot > 0
                    ? new String[]{"yyyy-MM-dd'T'HH:mm:ss.SSSXXX"}
                    : new String[]{"yyyy-MM-dd'T'HH:mm:ssXXX",
                            "yyyy-MM-dd'T'HH:mmXXX"};
        } else if (s.matches(".*[+-]\\d{4}$")) {
            patterns = dot > 0
                    ? new String[]{"yyyy-MM-dd'T'HH:mm:ss.SSSZ"}
                    : new String[]{"yyyy-MM-dd'T'HH:mm:ssZ",
                            "yyyy-MM-dd'T'HH:mmZ"};
        } else {
            utc = true; // sem fuso: banco do PS4 grava UTC
            patterns = dot > 0
                    ? new String[]{"yyyy-MM-dd'T'HH:mm:ss.SSS"}
                    : new String[]{"yyyy-MM-dd'T'HH:mm:ss",
                            "yyyy-MM-dd'T'HH:mm"};
        }
        for (String pat : patterns) {
            try {
                SimpleDateFormat f = new SimpleDateFormat(pat,
                        Locale.US);
                f.setLenient(false);
                if (utc) f.setTimeZone(TimeZone.getTimeZone("UTC"));
                long ms = f.parse(s).getTime();
                if (ms > 0) return ms;
            } catch (Exception ignored) {}
        }
        return -1;
    }

    static String rawShort(Object raw) {
        if (raw == null) return "";
        String t = String.valueOf(raw).trim();
        return t.length() > 40 ? t.substring(0, 40) : t;
    }

    static String formatUnlockTime(Object raw) {
        if (raw == null) return "";
        long epochMs = parseUnlockEpochMs(raw);
        if (epochMs > 0) {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
                    .format(new Date(epochMs));
        }
        if (raw instanceof Number) return "";
        String s = String.valueOf(raw).trim();
        if (s.isEmpty() || "0".equals(s)) return "";
        // ISO com hora ja parseou acima (epoch -> fuso local).
        // Se chegou aqui, nao parseou: nao exibir UTC como local.
        if (s.length() >= 10 && Character.isDigit(s.charAt(0))) {
            return s.substring(0, 10);
        }
        return "";
    }

    // ---------------------------------------------------------- utilidades

    private static void register(Map<String, TrophySet> byKey,
                                 TrophySet set) {
        if (!set.key.isEmpty()) byKey.put(set.key, set);
        if (!set.npCommId.isEmpty()) byKey.put(set.npCommId, set);
        if (!set.titleId.isEmpty()) byKey.put(set.titleId, set);
    }

    private static void readGradeCounts(Map<String, Object> row,
                                        TrophySet set) {
        String[] names = {"platinum", "gold", "silver", "bronze"};
        for (int i = 0; i < names.length; i++) {
            int grade = i + 1;
            long unlocked = firstLong(row, -1,
                    "unlocked_" + names[i] + "_num",
                    names[i] + "_unlocked_num",
                    "earned_" + names[i] + "_num",
                    names[i] + "_earned_num");
            long total = firstLong(row, -1,
                    names[i] + "_num", "total_" + names[i] + "_num",
                    "defined_" + names[i] + "_num");
            if (unlocked >= 0) set.gradeUnlocked[grade] = (int) unlocked;
            if (total >= 0) set.gradeTotal[grade] = (int) total;
        }
    }

    static Object firstValue(Map<String, Object> row, String... columns) {
        for (String col : columns) {
            Object v = row.get(col);
            if (v != null && !String.valueOf(v).trim().isEmpty()) return v;
        }
        return null;
    }

    static String firstString(Map<String, Object> row, String... columns) {
        Object v = firstValue(row, columns);
        return v == null ? "" : String.valueOf(v).trim();
    }

    static long firstLong(Map<String, Object> row, long fallback,
                          String... columns) {
        Object v = firstValue(row, columns);
        if (v == null) return fallback;
        if (v instanceof Number) return ((Number) v).longValue();
        try {
            return Long.parseLong(String.valueOf(v).trim());
        } catch (Exception e) {
            try {
                return (long) Double.parseDouble(String.valueOf(v).trim());
            } catch (Exception e2) {
                return fallback;
            }
        }
    }

    private static String findPattern(Map<String, Object> row,
                                      Pattern pattern) {
        for (Object v : row.values()) {
            if (v == null) continue;
            Matcher m = pattern.matcher(String.valueOf(v).trim());
            if (m.matches()) return m.group();
        }
        return "";
    }

    private static boolean isNumeric(String s) {
        if (s == null || s.isEmpty()) return false;
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isDigit(s.charAt(i))) return false;
        }
        return true;
    }

    private static int compareNumeric(String a, String b) {
        try {
            return Long.compare(Long.parseLong(a), Long.parseLong(b));
        } catch (Exception e) {
            return a.compareTo(b);
        }
    }
}
