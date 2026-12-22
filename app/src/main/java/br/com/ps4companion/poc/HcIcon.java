package br.com.ps4companion.poc;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

/**
 * Icone HC colorido desenhado em codigo (H azul eletrico,
 * C rosa/violeta, fundo azul-marinho): usado como icone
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
        paint.setColor(Color.rgb(10, 14, 36));
        canvas.drawRoundRect(new RectF(0, 0, size, size),
                size * 0.22f, size * 0.22f, paint);
        float pad = size * 0.13f;
        float top = size * 0.27f;
        float bottom = size * 0.73f;
        float bar = size * 0.081f;
        // H azul eletrico
        paint.setColor(Color.rgb(53, 167, 255));
        float hx1 = pad + size * 0.296f;
        canvas.drawRect(pad, top, pad + bar, bottom, paint);
        canvas.drawRect(hx1 - bar, top, hx1, bottom, paint);
        float mid = (top + bottom) / 2f;
        canvas.drawRect(pad, mid - bar / 2f, hx1,
                mid + bar / 2f, paint);
        // C rosa/violeta: arco com abertura a direita
        paint.setColor(Color.rgb(255, 62, 154));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(bar);
        paint.setStrokeCap(Paint.Cap.ROUND);
        RectF arc = new RectF(pad + size * 0.384f, top,
                size - pad, bottom);
        canvas.drawArc(arc, 52f, 256f, false, paint);
        cached = bmp;
        return bmp;
    }
}
