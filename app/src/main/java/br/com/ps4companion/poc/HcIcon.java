package br.com.ps4companion.poc;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * Icone HC colorido desenhado em codigo, pegada Vice Neon:
 * H ciano neon (#22D3EE), C laranja neon (#F97316) um pouco
 * menor que o H (~12%, baseline compartilhada), fundo roxo
 * escuro do tema (#1B0533 -> #7C2D6E). Usado como icone
 * grande das notificacoes quando nao ha capa do jogo/app.
 * Em codigo para o repo compilar sem binario de imagem.
 */
public class HcIcon {

    private static Bitmap cached;

    public static synchronized Bitmap bitmap() {
        if (cached != null) return cached;
        int size = 384;
        Bitmap bmp = Bitmap.createBitmap(size, size,
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new LinearGradient(0, 0, 0, size,
                Color.rgb(27, 5, 51), Color.rgb(124, 45, 110),
                Shader.TileMode.CLAMP));
        canvas.drawRoundRect(new RectF(0, 0, size, size),
                size * 0.22f, size * 0.22f, paint);
        paint.setShader(null);
        float pad = size * 0.13f;
        float top = size * 0.27f;
        float bottom = size * 0.73f;
        float bar = size * 0.081f;
        // H ciano neon
        paint.setColor(Color.rgb(34, 211, 238));
        paint.setStyle(Paint.Style.FILL);
        float hx1 = pad + size * 0.296f;
        canvas.drawRect(pad, top, pad + bar, bottom, paint);
        canvas.drawRect(hx1 - bar, top, hx1, bottom, paint);
        float mid = (top + bottom) / 2f;
        canvas.drawRect(pad, mid - bar / 2f, hx1,
                mid + bar / 2f, paint);
        // C laranja neon, ~12% menor que o H (contando o
        // traco), baseline alinhada com a do H.
        float cOuter = (bottom - top) * 0.88f;
        float cBar = bar * 0.85f;
        float cRadius = (cOuter - cBar) / 2f;
        float cCy = bottom - cOuter / 2f;
        float cCx = (size - pad)
                - cRadius * 0.866f;
        paint.setColor(Color.rgb(249, 115, 22));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(cBar);
        paint.setStrokeCap(Paint.Cap.ROUND);
        RectF arc = new RectF(cCx - cRadius, cCy - cRadius,
                cCx + cRadius, cCy + cRadius);
        canvas.drawArc(arc, 30f, 300f, false, paint);
        cached = bmp;
        return bmp;
    }
}
