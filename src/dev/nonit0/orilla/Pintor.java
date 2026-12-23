package dev.nonit0.orilla;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Build;
import android.graphics.Path;
import android.text.TextPaint;
import android.text.TextUtils;

/** Convierte la escena en bitmaps del tamaño real del widget y escribe los textos encima. */
final class Pintor {
    static Bitmap[] pinta(Context c, Tiempo.Foto f, int anchoPx, int altoPx, int fotogramas) {
        anchoPx = Math.max(200, anchoPx); altoPx = Math.max(120, altoPx);
        // Tope de memoria que Android deja a un widget: con esto los 4 fotogramas caben de sobra
        double exceso = Math.sqrt(anchoPx * (double) altoPx / 1_300_000);
        if (exceso > 1) { anchoPx /= exceso; altoPx /= exceso; }
        int s = Math.max(1, Math.round(anchoPx / 195f));
        Escena esc = new Escena(Math.round(anchoPx / (float) s), Math.round(altoPx / (float) s), f.estado);
        int W = esc.w * s, H = esc.h * s;
        boolean redondear = Build.VERSION.SDK_INT < 31;
        Bitmap[] r = new Bitmap[fotogramas];
        int[] fila = new int[W * s];
        for (int n = 0; n < fotogramas; n++) {
            int[] px = esc.pinta(n);
            Bitmap b = Bitmap.createBitmap(W, H, redondear ? Bitmap.Config.ARGB_8888 : Bitmap.Config.RGB_565);
            for (int y = 0; y < esc.h; y++) {
                for (int x = 0; x < W; x++) fila[x] = px[y * esc.w + x / s];
                for (int j = 1; j < s; j++) System.arraycopy(fila, 0, fila, j * W, W);
                b.setPixels(fila, 0, W, 0, y * s, W, s);
            }
            Canvas cv = new Canvas(b);
            textos(c, cv, esc, f, s, H);
            if (redondear) recorta(cv, W, H, 24 * c.getResources().getDisplayMetrics().density);
            r[n] = b;
        }
        return r;
    }

    private static void textos(Context c, Canvas cv, Escena esc, Tiempo.Foto f, int s, int H) {
        int claro = 0xff000000 | esc.pal[5], medio = 0xff000000 | esc.pal[4];
        float m = esc.margen * s, sitio = esc.inicioNumeros() * s - m - 6 * s;
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        p.setColor(claro);
        p.setShadowLayer(s * 1.5f, 0, s * .5f, 0xb0000000 | esc.pal[0]);
        p.setTextSize(9.6f * s);
        float y = m + 7 * s;
        cv.drawText(TextUtils.ellipsize(Tiempo.lugar(c), p, sitio, TextUtils.TruncateAt.END).toString(), m, y, p);
        p.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        p.setTextSize(7.4f * s);
        // La segunda línea se parte por palabras si no cabe
        String linea = "";
        y += 11 * s;
        for (String palabra : f.texto.split(" ")) {
            String prueba = linea.isEmpty() ? palabra : linea + " " + palabra;
            if (p.measureText(prueba) > sitio && !linea.isEmpty()) {
                cv.drawText(linea, m, y, p); y += 9 * s; linea = palabra;
            } else linea = prueba;
        }
        cv.drawText(linea, m, y, p);
        p.clearShadowLayer();
        if (!esc.conBarras || f.estado.temps == null) return;
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(6.6f * s);
        p.setColor(medio);
        for (int h = 0; h < 24; h += 6) cv.drawText(h + ":00", Math.max(esc.centroBarra(h), esc.margen + 8) * s, H - 5.5f * s, p);
        p.setColor(claro);
        p.setTextSize(7.8f * s);
        float x = Math.max(esc.margen + 8, Math.min(esc.w - esc.margen - 8, esc.centroBarra(f.estado.hora))) * s;
        cv.drawText(f.estado.hora + ":00", x, (esc.baseBarras() - 21) * s, p);
    }

    private static void recorta(Canvas cv, int w, int h, float r) {
        Path fuera = new Path();
        fuera.setFillType(Path.FillType.INVERSE_WINDING);
        fuera.addRoundRect(0, 0, w, h, r, r, Path.Direction.CW);
        Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
        q.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR));
        cv.drawPath(fuera, q);
    }
}
