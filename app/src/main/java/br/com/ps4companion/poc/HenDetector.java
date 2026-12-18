package br.com.ps4companion.poc;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Identificação do desbloqueio (HEN) rodando no PS4, somente
 * leitura, a partir do banner do servidor FTP (porta 2121).
 *
 * Cuidado central: a versão no banner é a do SERVIDOR FTP, não a
 * do desbloqueio. Exemplo real: GoldHEN v2.4b18.12 anuncia
 * "220 GoldHEN FTP server v2.2" — v2.2 é o FTP. Por isso o selo
 * diz "GoldHEN · FTP v2.2" e a versão do desbloqueio só aparece
 * se alguma fonte somente leitura a entregar (config/log); sem
 * fonte, fica "não informada pelo console", nunca chutada.
 *
 * Conhecidos pelo banner: GoldHEN, nexHEN, etaHEN, Mira,
 * OrbisFTP e servidores FTP genéricos da cena (ftpsrv/ps4-ftp).
 * Banner desconhecido: nome "desconhecido" + banner cru no
 * diagnóstico, para a comunidade reportar.
 */
public class HenDetector {

    public static class HenInfo {
        public String name = "";        // ex.: GoldHEN; "" = desconhecido
        public String ftpVersion = "";  // versão do servidor FTP (banner)
        public String henVersion = "";  // versão do desbloqueio, se lida
        public String banner = "";      // banner cru, sem o código 220
        public boolean known() { return !name.isEmpty(); }
        /** Selo curto e honesto: "GoldHEN · FTP v2.2". */
        public String badge() {
            if (!known()) return "";
            return ftpVersion.isEmpty()
                    ? name : name + " · FTP v" + ftpVersion;
        }
    }

    private static final Pattern VERSION =
            Pattern.compile("[vV](\\d+(?:\\.\\d+){0,3}(?:b\\d+(?:\\.\\d+)?)?)");

    public static HenInfo fromBanner(String rawBanner) {
        HenInfo info = new HenInfo();
        if (rawBanner == null) return info;
        String banner = rawBanner.replace('\n', ' ').trim();
        banner = banner.replaceFirst("^220[- ]", "").trim();
        info.banner = banner;
        String low = banner.toLowerCase(Locale.US);
        if (low.contains("goldhen")) {
            info.name = "GoldHEN";
        } else if (low.contains("nexhen")) {
            info.name = "nexHEN";
        } else if (low.contains("etahen")) {
            info.name = "etaHEN";
        } else if (low.contains("mira")) {
            info.name = "Mira";
        } else if (low.contains("orbisftp")) {
            info.name = "OrbisFTP";
        } else if (low.contains("ftpsrv")) {
            // ftpsrv é o servidor FTP usado por nexHEN/etaHEN;
            // sem o nome do HEN no banner, não afirmar qual é.
            info.name = "ftpsrv";
        } else if (low.contains("ps4-ftp") || low.contains("ps4 ftp")) {
            info.name = "ps4-ftp";
        }
        if (info.known()) {
            Matcher m = VERSION.matcher(banner);
            if (m.find()) info.ftpVersion = m.group(1);
        }
        return info;
    }

    /**
     * Procura a versão real do desbloqueio num texto de config/log
     * lido via FTP (somente leitura). Só aceita padrão explícito
     * tipo "GoldHEN v2.4b18.12" / "nexHEN v1.05" / "version = x";
     * qualquer outra coisa devolve "" (não inventar).
     */
    public static String henVersionFromText(String henName, String text) {
        if (text == null || text.isEmpty()) return "";
        if (henName != null && !henName.isEmpty()) {
            // "GoldHEN v2.4b18.12", "GoldHEN version: 2.4b18.12",
            // "goldhen_2.4b18.12.bin", "[GoldHEN] 2.4b18" — sempre
            // com o nome do HEN colado na versao, nunca solto.
            Pattern p = Pattern.compile(
                    Pattern.quote(henName)
                    + "[\\s_\\-\\[\\]:]*(?:version|versao|ver)?"
                    + "[\\s_\\-:=]*v?(\\d+\\.\\d+"
                    + "(?:b\\d+(?:\\.\\d+)?)?(?:\\.\\d+)?)",
                    Pattern.CASE_INSENSITIVE);
            Matcher m = p.matcher(text);
            if (m.find()) return m.group(1);
        }
        Matcher jm = Pattern.compile(
                "\"(?:hen_?version|goldhen_?version|version)\""
                + "\\s*:\\s*\"v?(\\d+\\.\\d+"
                + "(?:b\\d+(?:\\.\\d+)?)?(?:\\.\\d+)?)\"",
                Pattern.CASE_INSENSITIVE).matcher(text);
        if (jm.find()) return jm.group(1);
        Matcher m = Pattern.compile(
                "(?im)^\\s*\\[?\\s*(?:hen_?version|goldhen_?version"
                + "|version|versao)\\s*\\]?\\s*[=:]\\s*[\"']?v?"
                + "(\\d+\\.\\d+(?:b\\d+(?:\\.\\d+)?)?(?:\\.\\d+)?)"
                + "[\"']?\\s*$")
                .matcher(text);
        return m.find() ? m.group(1) : "";
    }
}
