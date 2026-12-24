package dev.iker.dotweather;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.TextView;

/** Piezas comunes de las pantallas Nothing OS: texto tipográfico, botones píldora y vistas dot-matrix. */
final class Pixel {
    /** Roles de color en paleta de Escena/Dibujo (compatibilidad + paleta fija OLED). */
    static final int CLARO = 5, SUAVE = 4, TINTA = 0, FRIO = Escena.LLUEVE, CALIDO = Escena.ACENTO;
    /** Paleta fija de instrumentos sobre tarjetas #0E0E0E: tono 2 (#2E2E2E) legible como LED apagado. */
    static int[] pal = crearPalUI();
    private static int[] crearPalUI() {
        int[] p = java.util.Arrays.copyOf(Escena.rampas(0)[Escena.CIELO], 18);
        p[2] = 0x2e2e2e;
        p[3] = 0x525252;
        p[4] = 0x8c8c8c;
        p[5] = 0xf2f2f2;
        p[Escena.NUBE2] = 0x969696;
        p[Escena.NUBE3] = 0x565656;
        p[Escena.ACENTO] = 0xd71921;
        return p;
    }
    /** Lado de una celda del paisaje dot-matrix, en píxeles de pantalla. */
    static int s = 6;

    static int color(int v) { return 0xff000000 | pal[Math.max(0, Math.min(pal.length - 1, v))]; }

    static TextView texto(Context c, String t, float sp, int argb, Typeface tf) {
        TextView v = new TextView(c);
        v.setTypeface(tf);
        v.setText(t);
        v.setTextSize(sp);
        v.setTextColor(argb);
        v.setIncludeFontPadding(false);
        return v;
    }

    static TextView sans(Context c, String t, float sp, int argb) { return texto(c, t, sp, argb, Tema.sans(c)); }
    static TextView sansMed(Context c, String t, float sp, int argb) { return texto(c, t, sp, argb, Tema.sansMed(c)); }
    static TextView mono(Context c, String t, float sp, int argb) {
        TextView v = texto(c, t, sp, argb, Tema.mono(c));
        v.setFontFeatureSettings("tnum");
        return v;
    }
    static TextView doto(Context c, String t, float sp, int argb) {
        TextView v = texto(c, t, sp, argb, Tema.doto(c));
        v.setFontFeatureSettings("tnum");
        return v;
    }

    static TextView boton(Context c, String t, boolean principal, View.OnClickListener al) {
        TextView b = sansMed(c, t, 14, principal ? Tema.INK : Tema.FG);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(Tema.dp(c, 48));
        b.setPadding(Tema.dp(c, 20), Tema.dp(c, 12), Tema.dp(c, 20), Tema.dp(c, 12));
        b.setBackground(principal ? Tema.Caja.btnPrimary(c) : Tema.Caja.btnSecondary(c));
        b.setFocusable(true);
        b.setAccessibilityDelegate(COMO_BOTON);
        b.setOnClickListener(al);
        Tema.tactil(b);
        return b;
    }

    static final View.AccessibilityDelegate COMO_BOTON = new View.AccessibilityDelegate() {
        @Override public void onInitializeAccessibilityNodeInfo(View v, android.view.accessibility.AccessibilityNodeInfo i) {
            super.onInitializeAccessibilityNodeInfo(v, i);
            i.setClassName("android.widget.Button");
        }
    };

    interface Fuente { Cuadro dibuja(int celdas); }

    /** Vista que dibuja un Cuadro como matriz circular LED nítida, cacheando el Cuadro entre frames de scroll. */
    static final class Dibu extends View {
        private Fuente f;
        private final int pitchPx;
        private Cuadro cache;
        private int cacheCeldas = -1;

        Dibu(Context c, Fuente f) { this(c, f, Math.max(3, Math.round(Tema.dpf(c, 2.2f)))); }
        Dibu(Context c, Fuente f, int pitchPx) {
            super(c);
            this.f = f;
            this.pitchPx = Math.max(2, pitchPx);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        void refresca() { cache = null; invalidate(); }
        void pon(Fuente f) {
            int oldW = cache == null ? -1 : cache.w;
            int oldH = cache == null ? -1 : cache.h;
            this.f = f;
            cache = null;
            if (oldW >= 0 && cacheCeldas >= 0) {
                Cuadro q = f.dibuja(cacheCeldas);
                cache = q;
                if (q.w == oldW && q.h == oldH) { invalidate(); return; }
            }
            cacheCeldas = -1;
            requestLayout();
            invalidate();
        }
        private Cuadro cuadro(int celdas) {
            if (cache == null || cacheCeldas != celdas) { cache = f.dibuja(celdas); cacheCeldas = celdas; }
            return cache;
        }
        @Override protected void onMeasure(int a, int b) {
            boolean fijo = MeasureSpec.getMode(a) == MeasureSpec.EXACTLY;
            Cuadro q = cuadro(fijo ? Math.max(8, MeasureSpec.getSize(a) / pitchPx) : 0);
            setMeasuredDimension(fijo ? MeasureSpec.getSize(a) : q.w * pitchPx, q.h * pitchPx);
        }
        @Override protected void onDraw(Canvas c) {
            int celdas = Math.max(8, getWidth() / pitchPx);
            Cuadro q = cuadro(celdas);
            int ox = Math.max(0, (getWidth() - q.w * pitchPx) / 2);
            int oy = Math.max(0, (getHeight() - q.h * pitchPx) / 2);
            Pintor.pega(c, q, pal, ox, oy, pitchPx, true);
        }
    }
}
