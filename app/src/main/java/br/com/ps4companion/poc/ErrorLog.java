package br.com.ps4companion.poc;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Registro local dos últimos erros do app, para o diagnóstico
 * compartilhável (issue no GitHub). Guarda só área + mensagem
 * técnica curta, com data/hora. Sem dado pessoal: IPs da rede
 * local são mascarados antes de gravar e nenhum nome de usuário
 * entra aqui (quem chama passa só o erro).
 */
public class ErrorLog {

    private static final String KEY = "error_log";
    private static final int MAX_ENTRIES = 20;

    public static void record(Context context, String area, String message) {
        if (message == null || message.trim().isEmpty()) return;
        String clean = sanitize(message);
        if (clean.length() > 240) clean = clean.substring(0, 240);
        String stamp = new SimpleDateFormat("dd/MM HH:mm:ss",
                Locale.getDefault()).format(new Date());
        SharedPreferences prefs = context.getSharedPreferences(
                "ps4_companion", Context.MODE_PRIVATE);
        String existing = prefs.getString(KEY, "");
        List<String> lines = new ArrayList<>();
        if (!existing.isEmpty()) {
            for (String line : existing.split("\n")) {
                if (!line.trim().isEmpty()) lines.add(line);
            }
        }
        lines.add(stamp + " [" + area + "] " + clean);
        while (lines.size() > MAX_ENTRIES) lines.remove(0);
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(line);
        }
        prefs.edit().putString(KEY, sb.toString()).apply();
    }

    public static List<String> entries(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(
                "ps4_companion", Context.MODE_PRIVATE);
        List<String> lines = new ArrayList<>();
        String existing = prefs.getString(KEY, "");
        if (!existing.isEmpty()) {
            for (String line : existing.split("\n")) {
                if (!line.trim().isEmpty()) lines.add(line);
            }
        }
        return lines;
    }

    /** Mascara IPs (rede local) e quebra de linha. */
    public static String sanitize(String s) {
        return s.replace('\n', ' ').replace('\r', ' ')
                .replaceAll("\\b\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\b",
                        "IP-mascarado")
                .trim();
    }
}
