package dev.iker.dotweather;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.os.Build;
import android.text.TextPaint;
import android.text.TextUtils;

/** Convierte la escena en matriz circular LED (Nothing OS) y dibuja encima la tipografía Doto/Space Grotesk/Space Mono. */
final class Pintor {
    /** Paints reutilizables por hilo: cero asignaciones en onDraw de Paisaje y Pixel.Dibu. */
    private static final class Pinceles {
        final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint scrim = new Paint();
        final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        float scrimH = -1f;
    }
    private static final ThreadLocal<Pinceles> PINCELES = ThreadLocal.withInitial(Pinceles::new);

    static final class Hoja {
        Bitmap[] fotos; boolean conBarras;
        /** Parte del alto, desde abajo, que ocupan las barras y su hora. */
        float zonaBarras;
        /** Reloj del widget, en partes del alto: letra y línea base. Y en partes del ancho, el margen. */
        float letraReloj, baseReloj, margenReloj;
        int colorReloj;
    }

    static Hoja pinta(Context c, Tiempo.Foto f, int anchoPx, int altoPx, int fotogramas, boolean corriendo) {
        return pinta(c, f, anchoPx, altoPx, fotogramas, corriendo, true);
    }
    static Hoja pinta(Context c, Tiempo.Foto f, int anchoPx, int altoPx, int fotogramas, boolean corriendo, boolean conReloj) {
        anchoPx = Math.max(200, anchoPx); altoPx = Math.max(120, altoPx);
        double exceso = Math.sqrt(anchoPx * (double) altoPx / 1_300_000);
        if (exceso > 1) { anchoPx /= exceso; altoPx /= exceso; }
        float dp = c.getResources().getDisplayMetrics().density;
        int s = Math.max(3, Math.round(anchoPx / dp < 185 ? Math.max(anchoPx / 170f, 1.8f * dp) : anchoPx / 180f));
        Escena esc = new Escena(Math.round(anchoPx / (float) s), Math.round(altoPx / (float) s), f.estado);
        esc.dibujaNumeros = false;
        int W = esc.w * s, H = esc.h * s;
        boolean redondear = Build.VERSION.SDK_INT < 31;
        Bitmap[] r = new Bitmap[fotogramas];
        int[] buf = new int[W * H];
        for (int n = 0; n < fotogramas; n++) {
            int[] px = esc.pinta(n);
            Escena.pintaPuntos(px, esc.w, esc.h, s, buf);
            Bitmap b = Bitmap.createBitmap(W, H, redondear ? Bitmap.Config.ARGB_8888 : Bitmap.Config.RGB_565);
            b.setPixels(buf, 0, W, 0, 0, W, H);
            Canvas cv = new Canvas(b);
            textos(c, cv, esc, f, s, H, conReloj);
            if (esc.conBarras && f.estado.temps != null) {
                int tono = corriendo ? Escena.ACENTO : 5;
                pega(cv, corriendo ? Dibujo.pausa(tono) : Dibujo.play(tono), esc.pal,
                    (esc.w - esc.margen - 8) * s, (esc.suelo - 10) * s, s, true);
            }
            if (redondear) recorta(cv, W, H, 24 * dp);
            r[n] = b;
        }
        Hoja h = new Hoja();
        h.fotos = r; h.conBarras = esc.conBarras; h.zonaBarras = 47f / esc.h;
        h.letraReloj = LETRA_RELOJ / (float) esc.h;
        h.baseReloj = (esc.estrecho ? esc.h - 33 : esc.margen + 13) / (float) esc.h;
        h.margenReloj = esc.margen / (float) esc.w;
        h.colorReloj = Tema.FG;
        return h;
    }
    /** Alto de la letra del reloj, en celdas de la escena. */
    private static final int LETRA_RELOJ = 16;

    /** Dibuja un Cuadro como matriz de puntos circulares LED. Con coordsPx=false, x/y están en celdas. */
    static void pega(Canvas cv, Cuadro q, int[] pal, int x, int y, int s) {
        pega(cv, q, pal, x * s, y * s, s, true);
    }
    static void pega(Canvas cv, Cuadro q, int[] pal, int oxPx, int oyPx, int s, boolean coordsPx) {
        Paint p = PINCELES.get().dot;
        float r = Math.max(0.9f, s * 0.41f);
        float half = s * 0.5f;
        for (int j = 0; j < q.h; j++) for (int i = 0; i < q.w; i++) {
            int v = q.t[j * q.w + i];
            if (v < 0 || v >= pal.length) continue;
            p.setColor(0xff000000 | pal[v]);
            cv.drawCircle(oxPx + i * s + half, oyPx + j * s + half, r, p);
        }
    }

    static void textos(Context c, Canvas cv, Escena esc, Tiempo.Foto f, int s, int H) {
        textos(c, cv, esc, f, s, H, false);
    }
    static void textos(Context c, Canvas cv, Escena esc, Tiempo.Foto f, int s, int H, boolean conReloj) {
        int W = esc.w * s;
        Pinceles ps = PINCELES.get();
        TextPaint p = ps.tp;
        p.setFontFeatureSettings(null);
        p.setTextAlign(Paint.Align.LEFT);
        if (f.estado.esqueleto) {
            p.setTypeface(Tema.sansMed(c));
            p.setTextAlign(Paint.Align.CENTER);
            p.setColor(Tema.FG);
            p.setTextSize(11 * s);
            cv.drawText(f.texto, W / 2f, (esc.cajaMas() + Escena.LADO_MAS + 14) * s, p);
            return;
        }

        // Velo superior OLED sutil en caché (negro -> transparente) para contraste >10:1 sin reasignar shader
        float scrimH = Math.min(H * 0.42f, (esc.techo + esc.margen + 48) * s);
        if (Math.abs(scrimH - ps.scrimH) > 0.5f) {
            ps.scrimH = scrimH;
            ps.scrim.setShader(new LinearGradient(0, 0, 0, scrimH, 0xD8000000, 0x00000000, Shader.TileMode.CLAMP));
        }
        cv.drawRect(0, 0, W, scrimH, ps.scrim);

        float m = esc.margen * s;
        boolean app = esc.techo > 0;

        // Temperatura principal en Doto (arriba a la derecha, redonda, nítida)
        float tempLeft = W - m;
        if (f.estado.hayDatos) {
            p.setTypeface(Tema.doto(c));
            p.setColor(Tema.FG);
            p.setTextAlign(Paint.Align.RIGHT);
            p.setFontFeatureSettings("tnum");
            float tSize = Math.min(Math.min(38f * s, W * 0.30f), esc.suelo * s * 0.34f);
            p.setTextSize(tSize);
            String tempStr = f.estado.grados + "°";
            float ty = (esc.techo + esc.margen) * s + tSize * 0.78f;
            cv.drawText(tempStr, W - m, ty, p);
            tempLeft = W - m - p.measureText(tempStr) - 8 * s;
        }

        // Ciudad y estado del tiempo
        p.setTextAlign(Paint.Align.LEFT);
        p.setFontFeatureSettings(null);
        p.setTypeface(Tema.sansMed(c));
        p.setColor(Tema.FG);
        p.setTextSize((esc.estrecho ? 10.5f : 12.5f) * s);

        if (esc.estrecho && esc.techo == 0 && conReloj) {
            float todo = W - 2 * m;
            cv.drawText(TextUtils.ellipsize(f.lugar, p, todo, TextUtils.TruncateAt.END).toString(), m, H - 17 * s, p);
            p.setTypeface(Tema.sans(c));
            p.setColor(Tema.SECONDARY);
            p.setTextSize(8.8f * s);
            cv.drawText(TextUtils.ellipsize(f.texto, p, todo, TextUtils.TruncateAt.END).toString(), m, H - 6 * s, p);
            return;
        }

        float sitio = Math.max(40 * s, tempLeft - m);
        float y = (esc.techo + esc.margen + (conReloj ? 25 : 11)) * s;
        String lugar = TextUtils.ellipsize(f.lugar, p, sitio - (app ? 9 * s : 0), TextUtils.TruncateAt.END).toString();
        cv.drawText(lugar, m, y, p);
        if (app) {
            ps.dot.setColor(Tema.RED);
            float dotX = m + p.measureText(lugar) + 5 * s;
            cv.drawCircle(dotX, y - 3.6f * s, Math.max(2.2f, 1.8f * s), ps.dot);
        }

        p.setTypeface(Tema.sans(c));
        p.setColor(Tema.SECONDARY);
        p.setTextSize(8.8f * s);
        String linea = "";
        y += 11 * s;
        for (String palabra : f.texto.split(" ")) {
            String prueba = linea.isEmpty() ? palabra : linea + " " + palabra;
            if (p.measureText(prueba) > sitio && !linea.isEmpty()) {
                cv.drawText(linea, m, y, p); y += 9.5f * s; linea = palabra;
            } else linea = prueba;
        }
        cv.drawText(linea, m, y, p);

        if (!esc.conBarras || f.estado.temps == null) return;

        // Etiquetas horarias en Space Mono tabular
        p.setTypeface(Tema.mono(c));
        p.setFontFeatureSettings("tnum");
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(7.2f * s);
        p.setColor(Tema.SECONDARY);
        for (int h = 0; h < 24; h += 6) {
            String t = Tiempo.hora(h);
            float tw = p.measureText(t) / 2f;
            float hx = Math.max(m + tw, Math.min(W - m - tw, esc.centroBarra(h) * s));
            cv.drawText(t, hx, H - 3.5f * s, p);
        }

        // Hora seleccionada encima del icono activo
        p.setColor(Tema.FG);
        p.setTextSize(8.6f * s);
        float medioReloj = p.measureText(f.reloj) / 2f;
        float x = Math.max(m + medioReloj, Math.min(W - m - medioReloj, esc.centroBarra(f.estado.hora) * s));
        cv.drawText(f.reloj, x, (esc.baseBarras() - 21) * s, p);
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
