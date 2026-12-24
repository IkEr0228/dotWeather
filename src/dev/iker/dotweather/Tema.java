package dev.iker.dotweather;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.PathInterpolator;

/**
 * Tokens de diseño Nothing OS Dark (Mono Dark de glyph-rice + unslop).
 * Negro OLED puro, superficies grises con filete 1dp, tipografía Doto/Space Grotesk/Space Mono y un único rojo vivo.
 */
final class Tema {
    // Paleta Mono Dark (glyph-rice)
    static final int BG        = 0xFF000000; // Fondo OLED puro
    static final int SURFACE   = 0xFF0E0E0E; // Tarjetas y paneles
    static final int RAISED    = 0xFF1A1A1A; // Botones secundarios, filas activas, inputs
    static final int PRESSED   = 0xFF262626; // Estado pulsado sobre oscuro
    static final int LINE      = 0xFF2A2A2A; // Filetes 1dp y puntos LED apagados
    static final int MUTED     = 0xFF4A4A4A; // Ticks y metadatos muy suaves
    static final int SECONDARY = 0xFF8C8C8C; // Texto secundario, unidades, etiquetas
    static final int FG        = 0xFFF2F2F2; // Texto principal, LEDs encendidos, botón primario
    static final int FG_PRESS  = 0xFFD6D6D6; // Botón primario pulsado
    static final int INK       = 0xFF000000; // Texto sobre fondo claro (#F2F2F2)
    static final int RED       = 0xFFD71921; // Nothing Red: marca el único dato vivo en pantalla

    // Radios anidados (escala 4dp)
    static final int R_INNER  = 12; // Filas dentro de tarjeta 20dp con 8dp de relleno
    static final int R_INPUT  = 14; // Campos de texto
    static final int R_TILE   = 16; // Celdas horarias y miniaturas
    static final int R_CARD   = 20; // Tarjetas principales
    static final int R_DIALOG = 24; // Diálogos y widgets
    static final int R_PILL   = 999;

    // Curva única de movimiento (unslop)
    static final PathInterpolator CURVA = new PathInterpolator(0.22f, 1f, 0.36f, 1f);

    private static Typeface fDoto, fSans, fSansMed, fMono;
    static Typeface doto(Context c) {
        if (fDoto == null) fDoto = c.getResources().getFont(R.font.doto);
        return fDoto;
    }
    static Typeface sans(Context c) {
        if (fSans == null) fSans = c.getResources().getFont(R.font.space_grotesk);
        return fSans;
    }
    static Typeface sansMed(Context c) {
        if (fSansMed == null) fSansMed = c.getResources().getFont(R.font.space_grotesk_medium);
        return fSansMed;
    }
    static Typeface mono(Context c) {
        if (fMono == null) fMono = c.getResources().getFont(R.font.space_mono);
        return fMono;
    }

    static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
    static float dpf(Context c, float v) { return v * c.getResources().getDisplayMetrics().density; }

    /** Micro-escala táctil al pulsar (0.98 en 120ms, sin rebote). */
    static void tactil(View v) {
        v.setOnTouchListener((view, ev) -> {
            int a = ev.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN)
                view.animate().scaleX(0.98f).scaleY(0.98f).setDuration(120).setInterpolator(CURVA).start();
            else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL)
                view.animate().scaleX(1f).scaleY(1f).setDuration(140).setInterpolator(CURVA).start();
            return false;
        });
    }

    /** Superficie Nothing OS plana con esquinas redondeadas y filete 1dp opcional. */
    static final class Caja extends Drawable {
        private final int fill, fillPress, stroke, strokeFocus;
        private final float radiusPx, strokePx;
        private final boolean interactive;
        private boolean pressed, focused;
        private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();

        Caja(Context c, int fill, int fillPress, int stroke, int strokeFocus, int radiusDp, boolean interactive) {
            this.fill = fill; this.fillPress = fillPress;
            this.stroke = stroke; this.strokeFocus = strokeFocus;
            this.radiusPx = radiusDp >= R_PILL ? -1f : dpf(c, radiusDp);
            this.strokePx = dpf(c, 1f);
            this.interactive = interactive;
            pFill.setStyle(Paint.Style.FILL);
            pStroke.setStyle(Paint.Style.STROKE);
            pStroke.setStrokeWidth(strokePx);
        }

        static Caja card(Context c) { return new Caja(c, SURFACE, SURFACE, LINE, LINE, R_CARD, false); }
        static Caja dialog(Context c) { return new Caja(c, SURFACE, SURFACE, LINE, LINE, R_DIALOG, false); }
        static Caja tile(Context c, boolean active) {
            return new Caja(c, active ? RAISED : SURFACE, PRESSED, active ? FG : LINE, FG, R_TILE, true);
        }
        static Caja row(Context c, boolean active) {
            return new Caja(c, active ? RAISED : 0x00000000, RAISED, 0, LINE, R_INNER, true);
        }
        static Caja btnPrimary(Context c) { return new Caja(c, FG, FG_PRESS, 0, RED, R_PILL, true); }
        static Caja btnSecondary(Context c) { return new Caja(c, RAISED, PRESSED, LINE, FG, R_PILL, true); }
        static Caja btnCircle(Context c, boolean active) {
            return new Caja(c, active ? FG : RAISED, active ? FG_PRESS : PRESSED, active ? 0 : LINE, FG, R_PILL, true);
        }
        static Caja segTrack(Context c) { return new Caja(c, SURFACE, SURFACE, LINE, LINE, R_PILL, false); }
        static Caja segThumb(Context c, boolean on) {
            return new Caja(c, on ? FG : 0x00000000, on ? FG_PRESS : RAISED, 0, 0, R_PILL, true);
        }
        static Caja input(Context c) { return new Caja(c, RAISED, RAISED, LINE, SECONDARY, R_INPUT, true); }

        @Override public boolean isStateful() { return interactive; }
        @Override protected boolean onStateChange(int[] state) {
            boolean pr = false, fo = false;
            for (int s : state) {
                if (s == android.R.attr.state_pressed) pr = true;
                if (s == android.R.attr.state_focused) fo = true;
            }
            if (pr == pressed && fo == focused) return false;
            pressed = pr; focused = fo;
            invalidateSelf();
            return true;
        }
        @Override public void draw(Canvas canvas) {
            float l = getBounds().left, t = getBounds().top, r = getBounds().right, b = getBounds().bottom;
            float rad = radiusPx < 0 ? Math.min(r - l, b - t) * .5f : radiusPx;
            int fc = pressed ? fillPress : fill;
            if ((fc >>> 24) != 0) {
                pFill.setColor(fc);
                rect.set(l, t, r, b);
                canvas.drawRoundRect(rect, rad, rad, pFill);
            }
            int sc = focused && strokeFocus != 0 ? strokeFocus : stroke;
            if ((sc >>> 24) != 0) {
                float half = strokePx * .5f;
                pStroke.setColor(sc);
                rect.set(l + half, t + half, r - half, b - half);
                canvas.drawRoundRect(rect, Math.max(0, rad - half), Math.max(0, rad - half), pStroke);
            }
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter f) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Separador horizontal de puntos LED (firma visual de glyph-rice). */
    static final class DotDivider extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float pitch, radius;
        DotDivider(Context c) {
            super(c);
            p.setColor(LINE);
            pitch = dpf(c, 6f);
            radius = dpf(c, 1f);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onMeasure(int wSpec, int hSpec) {
            setMeasuredDimension(MeasureSpec.getSize(wSpec), Math.max(2, Math.round(radius * 2 + dpf(getContext(), 2f))));
        }
        @Override protected void onDraw(Canvas canvas) {
            float cy = getHeight() * .5f;
            for (float x = radius + 1f; x < getWidth() - radius; x += pitch) canvas.drawCircle(x, cy, radius, p);
        }
    }

    /** Punto LED vivo en Nothing Red (#D71921). */
    static final class LiveDot extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int size;
        LiveDot(Context c, int sizeDp, int color) {
            super(c);
            p.setColor(color);
            size = dp(c, sizeDp);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onMeasure(int wSpec, int hSpec) { setMeasuredDimension(size, size); }
        @Override protected void onDraw(Canvas canvas) {
            float r = size * .5f;
            canvas.drawCircle(r, r, r, p);
        }
    }
}
