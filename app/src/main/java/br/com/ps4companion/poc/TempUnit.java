package br.com.ps4companion.poc;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Unidade de temperatura (v0.18.6): leitura e limiar vivem em
 * graus Celsius por dentro; a tela/notificacao converte.
 * Padrao: Fahrenheit quando o idioma do app e ingles, Celsius
 * nos demais. A escolha manual em Configuracoes (temp_unit
 * "c"/"f") vence o padrao e fica salva.
 */
final class TempUnit {
    private TempUnit() {}

    static boolean fahrenheit(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(
                "ps4_companion", Context.MODE_PRIVATE);
        String chosen = p.getString("temp_unit", "");
        if ("f".equals(chosen)) return true;
        if ("c".equals(chosen)) return false;
        String lang = p.getString("language", "auto");
        if ("en".equals(lang)) return true;
        if (lang != null && !"auto".equals(lang)) return false;
        try {
            String system = ctx.getResources().getConfiguration()
                    .getLocales().get(0).getLanguage();
            return "en".equals(system);
        } catch (Exception e) {
            return false;
        }
    }

    static boolean manual(Context ctx) {
        String chosen = ctx.getSharedPreferences(
                "ps4_companion", Context.MODE_PRIVATE)
                .getString("temp_unit", "");
        return "f".equals(chosen) || "c".equals(chosen);
    }

    static String unitLabel(Context ctx) {
        return fahrenheit(ctx) ? "\u00b0F" : "\u00b0C";
    }

    static int displayValue(Context ctx, int tempC) {
        return fahrenheit(ctx)
                ? Math.round(tempC * 9f / 5f + 32f) : tempC;
    }

    /** "68 \u00b0C" ou "154 \u00b0F", conforme a unidade. */
    static String format(Context ctx, int tempC) {
        return displayValue(ctx, tempC) + " " + unitLabel(ctx);
    }

    /** Valor digitado na unidade da tela -> Celsius interno. */
    static int toCelsius(Context ctx, int display) {
        return fahrenheit(ctx)
                ? Math.round((display - 32) * 5f / 9f) : display;
    }

    static int thresholdMinDisplay(Context ctx) {
        return displayValue(ctx, 50);
    }

    static int thresholdMaxDisplay(Context ctx) {
        return displayValue(ctx, 100);
    }
}
