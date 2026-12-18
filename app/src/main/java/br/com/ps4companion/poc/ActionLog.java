package br.com.ps4companion.poc;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Log local de acoes relevantes (abrir jogo, instalar, payload,
 * baixar/compartilhar, atualizacoes, conectar), com data/hora e
 * resultado, para a secao "Acoes recentes" do relatorio tecnico.
 * Sem dado pessoal: IPs mascarados via ErrorLog.sanitize e quem
 * chama passa so area + resumo curto (title ID pode entrar, nome
 * de usuario nao).
 */
public class ActionLog {

    private static final String KEY = "action_log";
    private static final int MAX_ENTRIES = 40;

    public static void record(Context context, String area,
                              String message) {
        if (message == null || message.trim().isEmpty()) return;
        String clean = ErrorLog.sanitize(message);
        if (clean.length() > 240) clean = clean.substring(0, 240);
        String stamp = new SimpleDateFormat("dd/MM HH:mm:ss",
                Locale.getDefault()).format(new Date());
        SharedPreferences prefs = context.getSharedPreferences(
                "ps4_companion", Context.MODE_PRIVATE);
        List<String> lines = entries(context);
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
}
