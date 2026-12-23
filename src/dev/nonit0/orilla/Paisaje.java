package dev.nonit0.orilla;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** El lago a toda pantalla. Se arrastra a los lados, o se toca una barra, para recorrer el día. */
final class Paisaje extends View {
    interface Oyente { void elige(int minuto); }

    private final Oyente oyente;
    private final ExecutorService taller = Executors.newSingleThreadExecutor();
    private volatile int pedido = 0;
    private Tiempo.Foto foto;
    private int techo;
    // Lo que se ve ahora mismo
    private Escena esc;
    private Tiempo.Foto fotoLista;
    private Bitmap[] cuadros;
    private int paso = 0;
    private final Paint sinFiltro = new Paint();
    private final Rect destino = new Rect();
    private float x0, y0;
    private int minuto0;
    private boolean arrastra, enBarras;
    private final Runnable late = new Runnable() {
        @Override public void run() { paso++; invalidate(); postDelayed(this, 420); }
    };

    Paisaje(Context c, Oyente o) { super(c); oyente = o; setFocusable(true); sinFiltro.setFilterBitmap(false); }

    void anima(boolean si) { removeCallbacks(late); if (si) postDelayed(late, 420); }
    void cierra() { taller.shutdownNow(); }
    void pon(Tiempo.Foto f, int techoPx) {
        foto = f; techo = (techoPx + Pixel.s - 1) / Pixel.s;
        setContentDescription((f.estado.hayDatos ? f.reloj + ", " + f.estado.grados + " grados, " : "") + f.texto);
        encarga();
    }
    @Override protected void onSizeChanged(int a, int b, int c, int d) { encarga(); }

    private void encarga() {
        if (foto == null || getWidth() == 0 || taller.isShutdown()) return;
        int mio = ++pedido, w = getWidth() / Pixel.s + 1, h = getHeight() / Pixel.s;
        Tiempo.Foto f = foto;
        int t = techo;
        taller.execute(() -> {
            if (mio != pedido) return;     // ya hay otro más nuevo esperando
            Escena e = new Escena(w, h, f.estado, t);
            Bitmap[] b = new Bitmap[Escena.FOTOGRAMAS];
            for (int n = 0; n < b.length; n++) {
                if (n > 0 && mio != pedido) return;
                b[n] = Bitmap.createBitmap(e.pinta(n), w, h, Bitmap.Config.ARGB_8888);
                if (n == 0) post(() -> { esc = e; fotoLista = f; cuadros = b; invalidate(); });
            }
        });
    }

    @Override protected void onDraw(Canvas c) {
        if (cuadros == null) { c.drawColor(Pixel.color(0)); return; }
        Bitmap b = cuadros[paso % cuadros.length];
        if (b == null) b = cuadros[0];
        int s = Pixel.s, resto = getHeight() - esc.h * s;
        c.drawColor(0xff000000 | esc.pal[0]);
        destino.set(0, 0, esc.w * s, esc.h * s);
        c.drawBitmap(b, null, destino, sinFiltro);
        Pintor.textos(getContext(), c, esc, fotoLista, s, getHeight() - resto);
    }

    private int minutoEn(float x) {
        float q = (x / Pixel.s - esc.margen) / (esc.w - 2 * esc.margen);
        return Math.max(0, Math.min(1430, Math.round(q * 144) * 10));
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        if (esc == null || foto.estado.temps == null) return super.onTouchEvent(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                x0 = e.getX(); y0 = e.getY(); arrastra = false;
                enBarras = y0 > (esc.suelo + 2) * Pixel.s;
                minuto0 = minutoEn(esc.centroBarra(foto.estado.hora) * Pixel.s);
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = e.getX() - x0;
                if (!arrastra && Math.abs(dx) > ViewConfiguration.get(getContext()).getScaledTouchSlop() && Math.abs(dx) > Math.abs(e.getY() - y0)) {
                    arrastra = true;
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                // En las barras el dedo señala la hora; en el paisaje la empuja desde donde estaba
                if (arrastra) oyente.elige(enBarras ? minutoEn(e.getX())
                    : Math.max(0, Math.min(1430, minuto0 + Math.round(dx / getWidth() * 144) * 10)));
                return true;
            case MotionEvent.ACTION_UP:
                if (!arrastra && enBarras) { oyente.elige(minutoEn(e.getX()) / 60 * 60); performClick(); }
                return true;
            default: return true;
        }
    }
    @Override public boolean performClick() { return super.performClick(); }

    // Con lector de pantalla o teclado se avanza de hora en hora
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo i) {
        super.onInitializeAccessibilityNodeInfo(i);
        i.setClassName("android.widget.SeekBar");
        i.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        i.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }
    @Override public boolean performAccessibilityAction(int a, Bundle b) {
        if (a == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) return hora(1);
        if (a == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) return hora(-1);
        return super.performAccessibilityAction(a, b);
    }
    @Override public boolean onKeyDown(int k, android.view.KeyEvent e) {
        if (k == android.view.KeyEvent.KEYCODE_DPAD_RIGHT) return hora(1);
        if (k == android.view.KeyEvent.KEYCODE_DPAD_LEFT) return hora(-1);
        return super.onKeyDown(k, e);
    }
    private boolean hora(int d) {
        if (foto == null || foto.estado.temps == null) return false;
        oyente.elige(Math.max(0, Math.min(23, foto.estado.hora + d)) * 60);
        return true;
    }
}
