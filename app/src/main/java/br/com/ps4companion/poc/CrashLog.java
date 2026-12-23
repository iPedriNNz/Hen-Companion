package br.com.ps4companion.poc;
import android.content.Context;
import java.io.PrintWriter;
import java.io.StringWriter;
/** Capturador de crash: grava stack no ErrorLog (relatorio)
 *  de forma sincrona antes de delegar ao handler padrao. */
public class CrashLog {
    private static boolean installed;
    public static synchronized void install(final Context ctx) {
        if (installed) return; installed = true;
        final Context app = ctx.getApplicationContext();
        final Thread.UncaughtExceptionHandler prev =
                Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(
                new Thread.UncaughtExceptionHandler() {
            @Override public void uncaughtException(Thread t, Throwable e) {
                try {
                    StringWriter sw = new StringWriter();
                    e.printStackTrace(new PrintWriter(sw));
                    String stack = sw.toString();
                    if (stack.length() > 1800) stack = stack.substring(0, 1800);
                    // ErrorLog trunca/sanitiza; grava em partes.
                    ErrorLog.record(app, "crash", t.getName() + ": " + e);
                    for (String line : stack.split("\n")) {
                        if (line.trim().startsWith("at br.com.ps4companion"))
                            ErrorLog.record(app, "crash", line.trim());
                    }
                    ActionLog.record(app, "crash", String.valueOf(e));
                } catch (Throwable ignored) {}
                if (prev != null) prev.uncaughtException(t, e);
            }
        });
    }
}
