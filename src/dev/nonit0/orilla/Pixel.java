package dev.nonit0.orilla;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

/** Piezas comunes de las pantallas: letra, marcos y dibujos. Todo toma el color de la paleta del momento. */
final class Pixel {
    /** Tonos de texto. TINTA es para letras sobre fondo claro. */
    static final int CLARO = 5, SUAVE = 4, TINTA = 0, FRIO = Escena.LLUEVE, CALIDO = Escena.GATO;
    static int[] pal = Escena.rampas(3)[Escena.CIELO];
    /** Lado de un píxel del dibujo, en píxeles de pantalla. */
    static int s = 5;

    static int color(int v) { return 0xff000000 | pal[v]; }
    static int mezcla(int a, int b, float f) {
        int r = 0;
        for (int d = 0; d < 24; d += 8) r |= Math.round((a >> d & 255) + ((b >> d & 255) - (a >> d & 255)) * f) << d;
        return 0xff000000 | r;
    }

    static TextView texto(Context c, String t, int sp, int tono) {
        TextView v = new TextView(c);
        v.setTypeface(Pintor.letra(c));
        v.setText(t); v.setTextSize(sp); v.setTag(tono); v.setTextColor(color(tono));
        v.setIncludeFontPadding(false);
        return v;
    }
    static TextView boton(Context c, String t, boolean principal, View.OnClickListener al) {
        TextView b = texto(c, t, 20, principal ? TINTA : CLARO);
        float d = c.getResources().getDisplayMetrics().density;
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(Math.round(52 * d));
        b.setPadding(Math.round(16 * d), Math.round(8 * d), Math.round(16 * d), Math.round(12 * d));
        b.setBackground(new Marco(principal ? Marco.LLENO : Marco.BOTON));
        b.setFocusable(true);
        b.setAccessibilityDelegate(COMO_BOTON);
        b.setOnClickListener(al);
        return b;
    }
    static final View.AccessibilityDelegate COMO_BOTON = new View.AccessibilityDelegate() {
        @Override public void onInitializeAccessibilityNodeInfo(View v, android.view.accessibility.AccessibilityNodeInfo i) {
            super.onInitializeAccessibilityNodeInfo(v, i);
            i.setClassName("android.widget.Button");
        }
    };
    /** Vuelve a dar color a todo cuando cambia la paleta. */
    static void tinta(View v) {
        if (v instanceof TextView && v.getTag() instanceof Integer) ((TextView) v).setTextColor(color((Integer) v.getTag()));
        if (v.getBackground() instanceof Marco) v.getBackground().invalidateSelf();
        v.invalidate();
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) tinta(((ViewGroup) v).getChildAt(i));
    }

    /** Caja con esquinas escalonadas y canto inferior, como una tabla de madera. */
    static final class Marco extends Drawable {
        static final int TABLA = 0, BOTON = 1, LLENO = 2;
        int tipo;
        private boolean pulsado;
        private final Paint p = new Paint();
        Marco(int tipo) { this.tipo = tipo; }
        @Override public boolean isStateful() { return tipo != TABLA; }
        @Override protected boolean onStateChange(int[] e) {
            boolean x = false;
            for (int i : e) x |= i == android.R.attr.state_pressed || i == android.R.attr.state_focused;
            if (x == pulsado) return false;
            pulsado = x; invalidateSelf();
            return true;
        }
        @Override public void draw(Canvas c) {
            float l = getBounds().left, t = getBounds().top, r = getBounds().right, b = getBounds().bottom;
            int cara = tipo == LLENO ? color(5) : mezcla(pal[0], pal[1], tipo == BOTON ? .75f : .38f);
            int canto = tipo == LLENO ? mezcla(pal[4], pal[3], .5f) : mezcla(pal[0], 0, .35f);
            if (pulsado) cara = tipo == LLENO ? color(4) : color(1);
            caja(c, l, t + s, r, b, canto);
            caja(c, l, t + (pulsado ? s : 0), r, b - (pulsado ? 0 : s), cara);
        }
        private void caja(Canvas c, float l, float t, float r, float b, int color) {
            p.setColor(color);
            c.drawRect(l + 2 * s, t, r - 2 * s, b, p);
            c.drawRect(l + s, t + s, r - s, b - s, p);
            c.drawRect(l, t + 2 * s, r, b - 2 * s, p);
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter f) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    interface Fuente { Cuadro dibuja(int celdas); }

    /** Vista que enseña un Cuadro. Con ancho libre mide lo que el dibujo; si no, le pide que llene las celdas que hay. */
    static final class Dibu extends View {
        private Fuente f;
        Dibu(Context c, Fuente f) { super(c); this.f = f; setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }
        void pon(Fuente f) { this.f = f; requestLayout(); invalidate(); }
        @Override protected void onMeasure(int a, int b) {
            boolean fijo = MeasureSpec.getMode(a) == MeasureSpec.EXACTLY;
            Cuadro q = f.dibuja(fijo ? Math.max(8, MeasureSpec.getSize(a) / s) : 0);
            setMeasuredDimension(fijo ? MeasureSpec.getSize(a) : q.w * s, q.h * s);
        }
        @Override protected void onDraw(Canvas c) { Pintor.pega(c, f.dibuja(Math.max(8, getWidth() / s)), pal, 0, 0, s); }
    }
}
