package dev.iker.dotweather;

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

/**
 * El paisaje Glyph Matrix a toda pantalla.
 * Optimizado para 120Hz: buffer único reutilizado en worker, caché de estado sin renders duplicados,
 * publicación thread-safe en hilo UI y reciclado inmediato de bitmaps obsoletos.
 */
final class Paisaje extends View {
    interface Oyente { void elige(int minuto); void otro(int paso); void agrega(); }
    static final int MAS = -1;
    private static final class Hoja { Escena esc; Tiempo.Foto foto; Bitmap foto0; }

    private final Oyente oyente;
    private final int[] lado = {MAS, MAS};
    private final String[] clave = {"", ""};
    private final Hoja[] hojas = new Hoja[2];
    private float corre;
    private android.animation.ValueAnimator viaje;
    private boolean pasando;
    private android.view.VelocityTracker ritmo;
    private final ExecutorService taller = Executors.newSingleThreadExecutor();
    /** Buffer único del hilo worker para evitar asignaciones de 5+ MB en Large Object Space. */
    private int[] bufTaller;
    private volatile int pedido = 0;
    private String claveActual = "";
    private Tiempo.Foto foto;
    private int techo;
    private Escena esc;
    private Tiempo.Foto fotoLista;
    /** Solo se lee y muta en el hilo UI: cero data races entre worker y onDraw. */
    private Bitmap[] cuadros;
    private int paso = 0;
    private final Paint paintBmp = new Paint();
    private final Rect destino = new Rect();
    private float x0, y0;
    private boolean arrastra, enBarras;
    private final Runnable late = new Runnable() {
        @Override public void run() {
            int va = (int) (android.os.SystemClock.uptimeMillis() / 420);
            boolean mueve = esc != null && !Paraje.vivos(esc, 0).isEmpty();
            if (mueve || va != paso) { paso = va; invalidate(); }
            postDelayed(this, mueve ? 90 : 420);
        }
    };

    Paisaje(Context c, Oyente o) { super(c); oyente = o; setFocusable(true); paintBmp.setFilterBitmap(false); }

    void anima(boolean si) { removeCallbacks(late); if (si) postDelayed(late, 420); }
    void vecinos(int antes, int despues) { lado[0] = antes; lado[1] = despues; pintaLados(); }

    /** Solo invocar desde el hilo único `taller`. */
    private int[] buffer(int n) {
        if (bufTaller == null || bufTaller.length < n) bufTaller = new int[n];
        return bufTaller;
    }
    private Bitmap renderFrame(Escena e, int n, int s) {
        int W = e.w * s, H = e.h * s;
        int[] buf = buffer(W * H);
        int[] px = e.pinta(n);
        Escena.pintaPuntos(px, e.w, e.h, s, buf);
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.RGB_565);
        b.setPixels(buf, 0, W, 0, 0, W, H);
        return b;
    }

    private boolean enUso(Bitmap b) {
        if (b == null) return false;
        if (cuadros != null) for (Bitmap c : cuadros) if (c == b) return true;
        for (Hoja h : hojas) if (h != null && h.foto0 == b) return true;
        return false;
    }
    private void recicla(Bitmap b) { if (b != null && !b.isRecycled() && !enUso(b)) b.recycle(); }
    private void reciclaTodos(Bitmap[] viejos) { if (viejos != null) for (Bitmap b : viejos) recicla(b); }

    private void pintaLados() {
        int s = Pixel.s;
        if (foto == null || getWidth() < s || getHeight() < s || taller.isShutdown()) return;
        int w = getWidth() / s + 1, h = getHeight() / s, t = techo;
        Escena.Estado luz = foto.estado;
        for (int k = 0; k < 2; k++) {
            int cual = k, sitio = lado[k];
            String c = sitio + " " + (sitio == MAS ? 0 : Tiempo.paisaje(getContext(), sitio)) + " " + w + " " + h + " " + t + " " + s + " "
                + (sitio == MAS ? Escena.paleta(luz) : System.currentTimeMillis() / (10 * Tiempo.MINUTO));
            if (c.equals(clave[k])) continue;
            clave[k] = c;
            Hoja vieja = hojas[k];
            hojas[k] = null;
            if (vieja != null) recicla(vieja.foto0);
            taller.execute(() -> {
                Hoja n = new Hoja();
                n.foto = sitio == MAS ? Tiempo.fotoMas(luz) : ahora(sitio);
                n.esc = new Escena(w, h, n.foto.estado, t);
                n.esc.vivo = true;
                n.esc.dibujaNumeros = false;
                n.foto0 = renderFrame(n.esc, 0, s);
                post(() -> {
                    if (taller.isShutdown() || !c.equals(clave[cual])) { recicla(n.foto0); return; }
                    Hoja prev = hojas[cual];
                    hojas[cual] = n;
                    if (prev != null) recicla(prev.foto0);
                    if (corre != 0) invalidate();
                });
            });
        }
    }

    private Tiempo.Foto ahora(int s) {
        long m = System.currentTimeMillis();
        Tiempo.Datos o = Tiempo.datos(getContext(), s);
        return Tiempo.foto(getContext(), s, o, o == null ? -1 : o.dia(m), -1, m);
    }
    private void lleva(float a, int ms, Runnable fin) {
        viaje = android.animation.ValueAnimator.ofFloat(corre, a).setDuration(ms);
        viaje.setInterpolator(Tema.CURVA);
        viaje.addUpdateListener(v -> { corre = (Float) v.getAnimatedValue(); invalidate(); });
        if (fin != null) viaje.addListener(new android.animation.AnimatorListenerAdapter() { @Override public void onAnimationEnd(android.animation.Animator x) { fin.run(); } });
        viaje.start();
    }
    private void suelta(float dx, float v) {
        int dir = dx < 0 ? 1 : -1;
        float d = getResources().getDisplayMetrics().density;
        if (dx == 0 || Math.abs(dx) <= getWidth() / 3f && !(Math.abs(v) > 400 * d && v < 0 == dx < 0)) { lleva(0, 180, null); return; }
        pasando = true;
        lleva(-dir * getWidth(), 220, () -> {
            int idx = dir > 0 ? 1 : 0;
            Hoja n = hojas[idx];
            hojas[idx] = null;
            clave[idx] = "";
            pedido++;
            claveActual = "";
            Bitmap[] viejos = cuadros;
            cuadros = n == null ? null : new Bitmap[]{n.foto0};
            if (n != null) { esc = n.esc; fotoLista = n.foto; }
            reciclaTodos(viejos);
            corre = 0; pasando = false;
            invalidate();
            oyente.otro(dir);
        });
    }
    void cierra() {
        removeCallbacks(late);
        taller.shutdownNow();
        Bitmap[] v = cuadros; cuadros = null;
        reciclaTodos(v);
        for (int k = 0; k < 2; k++) { Hoja h = hojas[k]; hojas[k] = null; if (h != null) recicla(h.foto0); }
    }
    void pon(Tiempo.Foto f, int techoPx) { pon(f, techoPx, false); }
    void pon(Tiempo.Foto f, int techoPx, boolean rapido) {
        foto = f; techo = (techoPx + Pixel.s - 1) / Pixel.s;
        setContentDescription((f.estado.hayDatos ? f.reloj + ", " + f.estado.grados + Idioma.t(" grados, ", " degrees, ", "°, ") : "") + f.texto);
        encarga(rapido || (arrastra && enBarras));
    }
    @Override protected void onSizeChanged(int a, int b, int c, int d) {
        claveActual = "";
        encarga(false);
        pintaLados();
    }

    private String firmaEstado(Tiempo.Foto f, int w, int h, int s, int t, boolean soloUno) {
        Escena.Estado e = f.estado;
        int th = e.temps == null ? 0 : java.util.Arrays.hashCode(e.temps);
        int mh = e.moja == null ? 0 : java.util.Arrays.hashCode(e.moja);
        return w + "x" + h + "@" + s + ":" + t + "|" + e.paisaje + "|" + e.cielo + "|" + e.momento + "|" + e.hora + "|" + e.ahora
            + "|" + e.grados + "|" + e.hayDatos + "|" + e.esqueleto + "|" + e.tropical
            + "|" + Math.round(e.recorrido * 100) + "|" + Math.round(e.fase * 100) + "|" + th + "|" + mh
            + "|" + f.lugar + "|" + f.texto + "|" + f.reloj + "|" + soloUno;
    }

    private void encarga(boolean soloUno) {
        int s = Pixel.s;
        if (foto == null || getWidth() < s || getHeight() < s || taller.isShutdown()) return;
        int w = getWidth() / s + 1, h = getHeight() / s, t = techo;
        Tiempo.Foto f = foto;
        String firma = firmaEstado(f, w, h, s, t, soloUno);
        if (firma.equals(claveActual) && cuadros != null) return;
        claveActual = firma;
        int mio = ++pedido;
        int cuantos = soloUno ? 1 : Escena.FOTOGRAMAS;
        taller.execute(() -> {
            if (mio != pedido) return;
            Escena e = new Escena(w, h, f.estado, t);
            e.vivo = true;
            e.dibujaNumeros = false;
            for (int n = 0; n < cuantos; n++) {
                if (mio != pedido) return;
                final int idx = n;
                final Bitmap bmp = renderFrame(e, n, s);
                post(() -> {
                    if (taller.isShutdown() || pasando || mio != pedido) { recicla(bmp); return; }
                    if (idx == 0) {
                        Bitmap[] viejos = cuadros;
                        Bitmap[] nuevos = new Bitmap[cuantos];
                        nuevos[0] = bmp;
                        esc = e; fotoLista = f; cuadros = nuevos;
                        reciclaTodos(viejos);
                        invalidate();
                    } else if (cuadros != null && idx < cuadros.length) {
                        Bitmap prev = cuadros[idx];
                        cuadros[idx] = bmp;
                        recicla(prev);
                    } else {
                        recicla(bmp);
                    }
                });
            }
        });
    }

    @Override protected void onDraw(Canvas c) {
        c.drawColor(Tema.BG);
        if (cuadros != null && cuadros.length > 0) {
            Bitmap b = cuadros[paso % cuadros.length];
            if (b == null || b.isRecycled()) b = cuadros[0];
            if (b != null && !b.isRecycled()) hoja(c, esc, fotoLista, b, corre);
        }
        if (corre == 0) return;
        Hoja n = hojas[corre < 0 ? 1 : 0];
        if (n != null && n.foto0 != null && !n.foto0.isRecycled())
            hoja(c, n.esc, n.foto, n.foto0, corre < 0 ? corre + getWidth() : corre - getWidth());
    }
    private void hoja(Canvas c, Escena e, Tiempo.Foto f, Bitmap b, float x) {
        int s = Pixel.s, i = c.save();
        c.translate(Math.round(x), 0);
        c.clipRect(0, 0, getWidth(), getHeight());
        c.drawColor(Tema.BG);
        destino.set(0, 0, e.w * s, e.h * s);
        c.drawBitmap(b, null, destino, paintBmp);
        for (Paraje.Vivo v : Paraje.vivos(e, android.os.SystemClock.uptimeMillis() / 1000.0)) Pintor.pega(c, v.c, e.pal, v.x, v.y, s);
        Pintor.textos(getContext(), c, e, f, s, e.h * s);
        c.restoreToCount(i);
    }

    private int minutoEn(float x) {
        float q = (x / Pixel.s - esc.margen) / (esc.w - 2 * esc.margen);
        return Math.max(0, Math.min(1430, Math.round(q * 144) * 10));
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        if (esc == null || foto == null) return super.onTouchEvent(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (pasando) return false;
                if (viaje != null) viaje.cancel();
                x0 = e.getRawX() - corre; y0 = e.getY(); arrastra = false;
                if (ritmo != null) ritmo.recycle();
                ritmo = android.view.VelocityTracker.obtain();
                mide(e);
                enBarras = foto.estado.temps != null && y0 > (esc.suelo + 2) * Pixel.s;
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = e.getRawX() - x0;
                mide(e);
                if (!arrastra && Math.abs(dx) > ViewConfiguration.get(getContext()).getScaledTouchSlop() && Math.abs(dx) > Math.abs(e.getY() - y0)) {
                    arrastra = true;
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (arrastra && enBarras) oyente.elige(minutoEn(e.getX()));
                else if (arrastra) { corre = Math.max(-getWidth(), Math.min(getWidth(), dx)); invalidate(); }
                return true;
            case MotionEvent.ACTION_CANCEL:
                boolean finScrubC = arrastra && enBarras;
                arrastra = false; enBarras = false;
                if (corre != 0) suelta(0, 0);
                else if (finScrubC) encarga(false);
                return true;
            case MotionEvent.ACTION_UP:
                boolean finScrub = arrastra && enBarras;
                if (arrastra && !enBarras) { mide(e); ritmo.computeCurrentVelocity(1000); suelta(corre, ritmo.getXVelocity()); }
                else if (corre != 0) suelta(0, 0);
                else if (!arrastra && enBarras) { oyente.elige(minutoEn(e.getX()) / 60 * 60); performClick(); }
                else if (!arrastra && foto.estado.esqueleto) performClick();
                arrastra = false; enBarras = false;
                if (finScrub) encarga(false);
                return true;
            default: return true;
        }
    }
    private void mide(MotionEvent e) {
        if (ritmo == null) return;
        MotionEvent x = MotionEvent.obtain(e);
        x.setLocation(e.getRawX(), e.getRawY());
        ritmo.addMovement(x);
        x.recycle();
    }
    @Override public boolean performClick() {
        if (foto != null && foto.estado.esqueleto) oyente.agrega();
        return super.performClick();
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo i) {
        super.onInitializeAccessibilityNodeInfo(i);
        if (foto != null && foto.estado.esqueleto) { i.setClassName("android.widget.Button"); i.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK); return; }
        i.setClassName("android.widget.SeekBar");
        i.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        i.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }
    @Override public boolean performAccessibilityAction(int a, Bundle b) {
        if (a == AccessibilityNodeInfo.ACTION_CLICK && foto != null && foto.estado.esqueleto) return performClick();
        if (a == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) return hora(1);
        if (a == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) return hora(-1);
        return super.performAccessibilityAction(a, b);
    }
    @Override public boolean onKeyDown(int k, android.view.KeyEvent e) {
        if (foto != null && foto.estado.esqueleto && (k == android.view.KeyEvent.KEYCODE_ENTER || k == android.view.KeyEvent.KEYCODE_DPAD_CENTER)) return performClick();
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
