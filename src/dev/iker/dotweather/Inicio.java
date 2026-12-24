package dev.iker.dotweather;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

/** Pantalla principal de dotWeather en estilo Nothing OS Dark (OLED negro, matriz LED y un único acento rojo). */
public class Inicio extends Activity {
    private final Handler hilo = new Handler(Looper.getMainLooper());
    private Tiempo.Datos o;
    private int sitio;
    private int deWidget;
    private boolean vuelve;
    private boolean enMas;
    private List<Integer> sitios;
    private int dia = -1, minuto = -1;
    private int techoPx = 0, diaPintado = -9, horaPintada = -9, celdaActiva = -1, solDia = -9, solMin = -9, puntosSig = -1;
    private int idiomaCreado = -1;
    private boolean visible;
    private int bajando = -1;
    private int pase = -1;

    private Paisaje paisaje;
    private ScrollView sc;
    private View velo, zonaCiudad;
    private LinearLayout contenido, tiraHoras, semana, mandos;
    private FrameLayout playBox;
    private HorizontalScrollView tira;
    private TextView ahoraBoton, tituloDia, rangoDia, consejoT, consejoD, avisoT, solIzq, solCentro, solDer, lunaT, lunaHoras, estado, actualizar, comparte, vacio;
    private Pixel.Dibu consejoIcono, puntos, play, solD, lunaD, avisoD;
    private Consejo consejo = new Consejo();
    private final List<LinearLayout> celdas = new ArrayList<>();
    private final TextView[] medLabel = new TextView[6], medVal = new TextView[6], medUnit = new TextView[6], medSub = new TextView[6];
    private final Pixel.Dibu[] med = new Pixel.Dibu[6];
    private View[] conDatos;
    private LinearLayout nueva, mas, aviso, tituloDiaFila;
    private TextView nuevaT, nuevaB;
    private Dialog ventana;
    private TextView ventanaT, ventanaB;

    private final Runnable avanza = new Runnable() {
        @Override public void run() {
            pase += 20;
            if (pase >= 1440) { para(); minuto = -1; if (dia != hoy()) minuto = 12 * 60; pinta(); return; }
            minuto = pase;
            pinta();
            hilo.postDelayed(this, 110);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Sitio.cargaIdioma(this);
        idiomaCreado = Idioma.actual();
        if (b != null) { dia = b.getInt("dia", -1); minuto = b.getInt("minuto", -1); enMas = b.getBoolean("mas"); deWidget = b.getInt("widget"); }
        if (b == null) delWidget(getIntent());
        sitios = Sitio.todos(this);
        sitio = Sitio.visto(this);
        int an = getResources().getDisplayMetrics().widthPixels, al = getResources().getDisplayMetrics().heightPixels;
        boolean ancho = an > al || an / getResources().getDisplayMetrics().density >= 700;
        int columna = ancho ? an * 9 / 20 : an;
        Pixel.s = Math.max(4, Math.min(7, Math.round(Math.min(columna, dp(480)) / 180f)));
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);

        contenido = new LinearLayout(this);
        contenido.setOrientation(LinearLayout.VERTICAL);
        contenido.setClipToPadding(false);
        contenido.setPadding(dp(16), dp(8), dp(16), dp(24));
        FrameLayout escena = escena();
        montaContenido();
        sc = new ScrollView(this);
        sc.setVerticalScrollBarEnabled(false);
        velo = new View(this);
        velo.setBackgroundColor(Tema.BG);
        FrameLayout raiz = new FrameLayout(this);
        raiz.setBackgroundColor(Tema.BG);
        if (ancho) {
            sc.addView(contenido);
            LinearLayout l = new LinearLayout(this);
            l.addView(escena, new LinearLayout.LayoutParams(0, -1, 9));
            l.addView(sc, new LinearLayout.LayoutParams(0, -1, 11));
            raiz.addView(l);
        } else {
            LinearLayout l = new LinearLayout(this);
            l.setOrientation(LinearLayout.VERTICAL);
            l.addView(escena, new LinearLayout.LayoutParams(-1, Math.round(al * .56f)));
            l.addView(contenido);
            sc.addView(l);
            raiz.addView(sc);
            raiz.addView(velo, new FrameLayout.LayoutParams(-1, 0));
            velo.setVisibility(View.INVISIBLE);
            sc.setOnScrollChangeListener((v, x, y, ox, oy) -> velo.setVisibility(y > escena.getHeight() - techoPx ? View.VISIBLE : View.INVISIBLE));
        }
        raiz.setOnApplyWindowInsetsListener((v, in) -> {
            techoPx = in.getSystemWindowInsetTop();
            if (!ancho) { velo.getLayoutParams().height = techoPx; velo.requestLayout(); }
            contenido.setPadding(dp(16), dp(8) + (ancho ? techoPx : 0), dp(16) + (ancho ? in.getSystemWindowInsetRight() : 0), dp(24) + in.getSystemWindowInsetBottom());
            ((FrameLayout.LayoutParams) zonaCiudad.getLayoutParams()).topMargin = techoPx;
            escena.requestLayout();
            pinta();
            return in;
        });
        setContentView(raiz);
        o = Tiempo.datos(this, sitio);
        pinta();
    }

    private void delWidget(Intent i) {
        int w = i.getIntExtra("widget", 0);
        deWidget = w != 0 && Widget.existe(this, w) ? w : 0;
        if (i.hasExtra("sitio")) {
            int s = i.getIntExtra("sitio", -1);
            if (Sitio.todos(this).contains(s)) Sitio.mira(this, s);
        }
    }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt("dia", dia); b.putInt("minuto", minuto); b.putBoolean("mas", enMas); b.putInt("widget", deWidget); }
    @Override protected void onActivityResult(int q, int r, Intent i) { if (r == RESULT_OK) { enMas = false; dia = minuto = -1; sc.scrollTo(0, 0); } }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); delWidget(i); para(); enMas = false; dia = minuto = -1; sc.scrollTo(0, 0); }

    @Override protected void onResume() {
        super.onResume();
        Sitio.cargaIdioma(this);
        if (Idioma.actual() != idiomaCreado) { recreate(); return; }
        visible = true;
        vuelve = false;
        sitios = Sitio.todos(this);
        if (!cabeMas()) enMas = false;
        if (sitio != Sitio.visto(this)) { enMas = false; sitio = Sitio.visto(this); dia = minuto = -1; sc.scrollTo(0, 0); }
        o = Tiempo.datos(this, sitio);
        diaPintado = -9;
        pinta();
        paisaje.anima(true);
        actualiza(10 * Tiempo.MINUTO);
        new Thread(() -> {
            if (!Sitio.sigueme(getApplicationContext())) return;
            int s = Sitio.aqui(this);
            runOnUiThread(() -> { if (visible && sitio == s) { o = null; dia = minuto = -1; diaPintado = -9; bajando = -1; pinta(); actualiza(0); } });
        }).start();
        Version.oyente = this::pintaNueva;
        pintaNueva();
        if (Version.tocaMirar(this)) new Thread(() -> { Version.mira(getApplicationContext()); runOnUiThread(this::pintaNueva); }).start();
    }
    @Override protected void onStart() { super.onStart(); Version.delante++; }
    @Override protected void onStop() { super.onStop(); Version.delante--; if (!vuelve && !isChangingConfigurations()) deWidget = 0; }
    @Override protected void onPause() {
        super.onPause();
        visible = false;
        android.content.Context c = getApplicationContext();
        int w = deWidget, s = sitio;
        if (sitios.contains(s)) new Thread(() -> Widget.sigue(c, w, s)).start();
        Version.oyente = null;
        para();
        paisaje.anima(false);
    }
    @Override protected void onDestroy() { super.onDestroy(); paisaje.cierra(); if (ventana != null) ventana.dismiss(); }

    private void pintaNueva() {
        if (isDestroyed()) return;
        String v = Version.nueva(this);
        nueva.setVisibility(v == null ? View.GONE : View.VISIBLE);
        if (v == null) return;
        nuevaT.setText(Idioma.t("Nueva versión disponible: v", "New version available: v", "Доступно обновление: v") + v
            + (Version.error.isEmpty() ? "" : "\n" + Version.error));
        nuevaB.setText(Idioma.t("Instalar v", "Install v", "Установить v") + v);
        nuevaB.setEnabled(true);
        if (ventana == null && visible && Version.avisa(this)) abreVentana();
        if (ventana == null) return;
        ventanaT.setText(Version.error.isEmpty()
            ? Idioma.t("Disponible v" + v + " (tienes v" + Version.mia(this) + "). Tus sitios y widgets se mantienen.",
                "Version " + v + " is out (you have " + Version.mia(this) + "). Your places and widgets stay intact.",
                "Вышла версия " + v + " (установлена " + Version.mia(this) + "). Все места и виджеты сохранятся.")
            : Version.error);
        ventanaB.setText(Idioma.t("Actualizar", "Update", "Обновить"));
        ventanaB.setEnabled(true);
    }

    private void abreVentana() {
        ventana = new Dialog(this);
        ventana.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(20), dp(20), dp(20), dp(20));
        l.setBackground(Tema.Caja.dialog(this));
        LinearLayout fila = new LinearLayout(this);
        fila.setGravity(Gravity.CENTER_VERTICAL);
        fila.addView(new Tema.LiveDot(this, 8, Tema.RED));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1);
        tp.leftMargin = dp(12);
        fila.addView(Pixel.sansMed(this, Idioma.t("Actualización disponible", "Update available", "Доступно обновление"), 18, Tema.FG), tp);
        l.addView(fila);
        ventanaT = Pixel.sans(this, "", 14, Tema.SECONDARY);
        ventanaT.setLineSpacing(dp(2), 1f);
        ventanaT.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        l.addView(ventanaT, mide(12));
        ventanaB = Pixel.boton(this, "", true, v -> instala());
        l.addView(ventanaB, mide(16));
        l.addView(Pixel.boton(this, Idioma.t("Ahora no", "Not now", "Позже"), false, v -> ventana.cancel()), mide(8));
        l.addView(Pixel.boton(this, Idioma.t("Omitir esta versión", "Skip this version", "Пропустить версию"), false, v -> { Version.calla(this); ventana.cancel(); }), mide(8));
        ScrollView caja = new ScrollView(this);
        caja.addView(l);
        ventana.setContentView(caja);
        ventana.setOnCancelListener(d -> { Version.pospuesta = Version.nueva(this); ventana = null; });
        Window w = ventana.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0));
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(.65f);
        }
        ventana.show();
        if (w != null) w.setLayout(Math.min(getResources().getDisplayMetrics().widthPixels - dp(32), dp(400)), -2);
    }

    private void instala() {
        for (TextView b : new TextView[]{nuevaB, ventanaB}) if (b != null) { b.setEnabled(false); b.setText(Idioma.t("Descargando…", "Downloading…", "Загрузка…")); }
        Version.error = "";
        new Thread(() -> {
            try { Version.instala(getApplicationContext(), true); }
            catch (java.io.IOException e) { runOnUiThread(() -> { Version.error = Version.motivo(e); pintaNueva(); }); }
        }).start();
    }

    private void actualiza(long caduca) {
        if (bajando == sitio) return;
        int mio = bajando = sitio;
        actualizar.setText(Idioma.t("Actualizando…", "Updating…", "Обновление…"));
        new Thread(() -> {
            boolean bien = Widget.refresca(getApplicationContext(), Collections.singleton(mio), true, caduca);
            Tiempo.Datos n = Tiempo.datos(this, mio);
            runOnUiThread(() -> {
                if (bajando == mio) bajando = -1;
                if (sitio != mio) return;
                o = n; diaPintado = -9;
                actualizar.setText(Idioma.t("Actualizar", "Update", "Обновить"));
                pinta();
                if (!bien && !enMas) estado.setText(Idioma.t("No se pudieron descargar los datos", "Could not download weather data", "Не удалось загрузить данные"));
            });
        }).start();
    }

    private boolean cabeMas() { return sitios.size() < Sitio.TOPE; }
    private int cual() { return enMas ? sitios.size() : sitios.indexOf(sitio); }
    private int junto(int paso) {
        int i = Math.floorMod(cual() + paso, sitios.size() + (cabeMas() ? 1 : 0));
        return i == sitios.size() ? Paisaje.MAS : sitios.get(i);
    }
    private void cambia(int paso) {
        int va = junto(paso);
        para();
        dia = minuto = -1; diaPintado = -9;
        enMas = va == Paisaje.MAS;
        if (enMas) {
            pinta();
            paisaje.announceForAccessibility(Idioma.t("Añadir un sitio", "Add a place", "Добавить место"));
            return;
        }
        sitio = va;
        Sitio.mira(this, sitio);
        o = Tiempo.datos(this, sitio);
        pinta();
        actualizar.setText(Idioma.t("Actualizar", "Update", "Обновить"));
        paisaje.announceForAccessibility(Tiempo.lugar(this, sitio));
        actualiza(10 * Tiempo.MINUTO);
    }

    // ---------- montaje ----------
    private FrameLayout escena() {
        FrameLayout f = new FrameLayout(this);
        f.setBackgroundColor(Tema.BG);
        paisaje = new Paisaje(this, new Paisaje.Oyente() {
            @Override public void elige(int m) { para(); if (m == minuto) return; minuto = m; pinta(); }
            @Override public void otro(int paso) { cambia(paso); }
            @Override public void agrega() { anade(); }
        });
        f.addView(paisaje, new FrameLayout.LayoutParams(-1, -1));

        View ciudad = new View(this);
        zonaCiudad = ciudad;
        ciudad.setContentDescription(Idioma.t("Tus sitios", "Your places", "Твои места"));
        ciudad.setAccessibilityDelegate(Pixel.COMO_BOTON);
        ciudad.setOnClickListener(v -> ciudad());
        f.addView(ciudad, new FrameLayout.LayoutParams(Math.max(dp(180), 95 * Pixel.s), Math.max(dp(56), 34 * Pixel.s)));

        mandos = new LinearLayout(this);
        mandos.setGravity(Gravity.CENTER_VERTICAL);
        ahoraBoton = Pixel.sansMed(this, Idioma.t("Ahora", "Now", "Сейчас"), 13, Tema.INK);
        ahoraBoton.setGravity(Gravity.CENTER);
        ahoraBoton.setMinHeight(dp(36));
        ahoraBoton.setPadding(dp(16), dp(8), dp(16), dp(8));
        ahoraBoton.setBackground(Tema.Caja.btnPrimary(this));
        ahoraBoton.setAccessibilityDelegate(Pixel.COMO_BOTON);
        ahoraBoton.setOnClickListener(v -> { para(); dia = minuto = -1; pinta(); });
        Tema.tactil(ahoraBoton);
        mandos.addView(ahoraBoton);
        mandos.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));

        puntos = new Pixel.Dibu(this, w -> Dibujo.puntos(sitios.size(), cual(), cabeMas()), Math.max(4, dp(3)));

        playBox = new FrameLayout(this);
        playBox.setBackground(Tema.Caja.btnCircle(this, false));
        playBox.setContentDescription(Idioma.t("Pasar el día entero", "Play the whole day", "Показать весь день"));
        playBox.setAccessibilityDelegate(Pixel.COMO_BOTON);
        playBox.setOnClickListener(v -> {
            if (pase >= 0) { para(); pinta(); return; }
            if (o == null) return;
            pase = -20;
            hilo.post(avanza);
        });
        Tema.tactil(playBox);
        play = new Pixel.Dibu(this, w -> pase >= 0 ? Dibujo.pausa(Escena.ACENTO) : Dibujo.play(5), Math.max(3, dp(2)));
        playBox.addView(play, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        mandos.addView(playBox, new LinearLayout.LayoutParams(dp(44), dp(44)));

        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        p.leftMargin = p.rightMargin = dp(16);
        p.bottomMargin = 48 * Pixel.s;
        f.addView(mandos, p);

        FrameLayout puntosWrap = new FrameLayout(this);
        puntosWrap.setBackground(new Tema.Caja(this, 0xCC000000, 0xCC000000, Tema.LINE, 0, Tema.R_PILL, false));
        puntosWrap.setPadding(dp(10), dp(6), dp(10), dp(6));
        puntosWrap.addView(puntos, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        FrameLayout.LayoutParams pu = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        pu.bottomMargin = 48 * Pixel.s + dp(10);
        f.addView(puntosWrap, pu);
        return f;
    }

    private void montaContenido() {
        nueva = tarjeta(LinearLayout.VERTICAL);
        LinearLayout nuevaTop = new LinearLayout(this);
        nuevaTop.setGravity(Gravity.CENTER_VERTICAL);
        nuevaTop.addView(new Tema.LiveDot(this, 8, Tema.RED));
        nuevaT = Pixel.sansMed(this, "", 14, Tema.FG);
        nuevaT.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        LinearLayout.LayoutParams ntp = new LinearLayout.LayoutParams(0, -2, 1);
        ntp.leftMargin = dp(12);
        nuevaTop.addView(nuevaT, ntp);
        nuevaB = Pixel.boton(this, "", true, v -> instala());
        nueva.addView(nuevaTop);
        nueva.addView(nuevaB, mide(12));
        nueva.setVisibility(View.GONE);
        contenido.addView(nueva, mide(8));

        vacio = Pixel.sans(this, Idioma.t(
            "Sin datos todavía. El tiempo aparecerá aquí en cuanto haya conexión.",
            "No data yet. The weather will appear here once you are online.",
            "Данных пока нет. Прогноз появится сразу при подключении к сети."
        ), 14, Tema.SECONDARY);
        contenido.addView(vacio, mide(12));

        mas = new LinearLayout(this);
        mas.setOrientation(LinearLayout.VERTICAL);
        TextView mt = Pixel.sans(this, Idioma.t(
            "Busca una ciudad o un pueblo para añadir su paisaje",
            "Search for a city or town to add its landscape",
            "Найди город или посёлок, чтобы добавить его пейзаж"
        ), 14, Tema.SECONDARY);
        mas.addView(mt);
        mas.addView(Pixel.boton(this, Idioma.t("Buscar un sitio", "Find a place", "Найти место"), true, v -> anade()), mide(16));
        mas.addView(new Pixel.Dibu(this, w -> Dibujo.huecos(w == 0 ? 60 : w)), mide(24));
        contenido.addView(mas, mide(8));

        // Tarjeta de aviso
        aviso = tarjeta(LinearLayout.HORIZONTAL);
        aviso.setGravity(Gravity.CENTER_VERTICAL);
        aviso.addView(new Tema.LiveDot(this, 8, Tema.RED));
        avisoD = new Pixel.Dibu(this, w -> new Cuadro(17, 14), Math.max(3, dp(2)));
        LinearLayout.LayoutParams dpIcon = new LinearLayout.LayoutParams(dp(36), -2);
        dpIcon.leftMargin = dp(12);
        aviso.addView(avisoD, dpIcon);
        avisoT = Pixel.sansMed(this, "", 14, Tema.FG);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(0, -2, 1);
        ap.leftMargin = dp(12);
        aviso.addView(avisoT, ap);
        contenido.addView(aviso, mide(8));

        // Encabezado del día + rango
        tituloDiaFila = new LinearLayout(this);
        tituloDiaFila.setGravity(Gravity.CENTER_VERTICAL);
        tituloDia = seccion("");
        rangoDia = Pixel.mono(this, "", 12, Tema.SECONDARY);
        tituloDiaFila.addView(tituloDia, new LinearLayout.LayoutParams(0, -2, 1));
        tituloDiaFila.addView(rangoDia);
        contenido.addView(tituloDiaFila, mide(16));

        // Tira de 24 horas
        tira = new HorizontalScrollView(this);
        tira.setHorizontalScrollBarEnabled(false);
        tira.setClipToPadding(false);
        tira.setPadding(dp(16), 0, dp(16), 0);
        tiraHoras = new LinearLayout(this);
        tira.addView(tiraHoras);
        LinearLayout.LayoutParams t = mide(12);
        t.leftMargin = t.rightMargin = -dp(16);
        contenido.addView(tira, t);
        for (int h = 0; h < 24; h++) {
            int hora = h;
            LinearLayout c = new LinearLayout(this);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setGravity(Gravity.CENTER_HORIZONTAL);
            c.setPadding(dp(4), dp(12), dp(4), dp(12));
            c.setBackground(Tema.Caja.tile(this, false));
            TextView th = Pixel.mono(this, "", 11, Tema.SECONDARY);
            th.setGravity(Gravity.CENTER);
            Pixel.Dibu ico = new Pixel.Dibu(this, w -> new Cuadro(17, 14), Math.max(3, dp(2)));
            TextView tg = Pixel.sansMed(this, "", 15, Tema.FG);
            tg.setFontFeatureSettings("tnum");
            tg.setGravity(Gravity.CENTER);
            TextView tp = Pixel.mono(this, "", 10, Tema.SECONDARY);
            tp.setGravity(Gravity.CENTER);
            c.addView(th);
            c.addView(ico, arriba(-2, 10));
            c.addView(tg, arriba(-2, 10));
            c.addView(tp, arriba(-2, 4));
            c.setAccessibilityDelegate(Pixel.COMO_BOTON);
            c.setOnClickListener(v -> { para(); minuto = hora * 60; pinta(); });
            Tema.tactil(c);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(64), -2);
            if (h > 0) p.leftMargin = dp(8);
            tiraHoras.addView(c, p);
            celdas.add(c);
        }

        // Tarjeta de consejo
        LinearLayout g = tarjeta(LinearLayout.HORIZONTAL);
        g.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout iconBox = new FrameLayout(this);
        iconBox.setBackground(new Tema.Caja(this, Tema.RAISED, Tema.RAISED, Tema.LINE, Tema.LINE, Tema.R_INNER, false));
        consejoIcono = new Pixel.Dibu(this, w -> Dibujo.consejo(consejo.cosa), Math.max(3, dp(2)));
        iconBox.addView(consejoIcono, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        g.addView(iconBox, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout gt = new LinearLayout(this);
        gt.setOrientation(LinearLayout.VERTICAL);
        consejoT = Pixel.sansMed(this, "", 16, Tema.FG);
        consejoD = Pixel.sans(this, "", 13, Tema.SECONDARY);
        consejoD.setLineSpacing(dp(2), 1f);
        gt.addView(consejoT);
        gt.addView(consejoD, mide(4));
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(0, -2, 1);
        gp.leftMargin = dp(16);
        g.addView(gt, gp);
        contenido.addView(g, mide(16));

        // Semana
        TextView ts = seccion(Idioma.t("La semana", "The week", "Неделя"));
        contenido.addView(ts, mide(24));
        semana = new LinearLayout(this);
        semana.setOrientation(LinearLayout.VERTICAL);
        semana.setPadding(dp(8), dp(8), dp(8), dp(8));
        semana.setBackground(Tema.Caja.card(this));
        contenido.addView(semana, mide(12));

        // Sol y luna
        TextView tc = seccion(Idioma.t("Sol y luna", "Sun and moon", "Солнце и луна"));
        contenido.addView(tc, mide(24));
        LinearLayout cielo = tarjeta(LinearLayout.VERTICAL);
        solD = new Pixel.Dibu(this, w -> new Cuadro(Math.max(24, w), 34), Math.max(3, dp(2)));
        cielo.addView(solD, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout solMeta = new LinearLayout(this);
        solMeta.setGravity(Gravity.CENTER_VERTICAL);
        solIzq = Pixel.mono(this, "", 12, Tema.FG);
        solCentro = Pixel.mono(this, "", 11, Tema.SECONDARY);
        solCentro.setGravity(Gravity.CENTER);
        solDer = Pixel.mono(this, "", 12, Tema.FG);
        solDer.setGravity(Gravity.END);
        solMeta.addView(solIzq, new LinearLayout.LayoutParams(0, -2, 1));
        solMeta.addView(solCentro, new LinearLayout.LayoutParams(0, -2, 1.3f));
        solMeta.addView(solDer, new LinearLayout.LayoutParams(0, -2, 1));
        cielo.addView(solMeta, mide(12));

        cielo.addView(new Tema.DotDivider(this), mide(16));

        LinearLayout lu = new LinearLayout(this);
        lu.setGravity(Gravity.CENTER_VERTICAL);
        lunaD = new Pixel.Dibu(this, w -> Dibujo.luna(.5f), Math.max(3, dp(2)));
        lu.addView(lunaD, new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout luText = new LinearLayout(this);
        luText.setOrientation(LinearLayout.VERTICAL);
        lunaT = Pixel.sansMed(this, "", 15, Tema.FG);
        lunaHoras = Pixel.mono(this, "", 12, Tema.SECONDARY);
        lunaHoras.setLineSpacing(dp(2), 1f);
        luText.addView(lunaT);
        luText.addView(lunaHoras, mide(4));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.leftMargin = dp(16);
        lu.addView(luText, lp);
        cielo.addView(lu, mide(16));
        contenido.addView(cielo, mide(12));

        // Telemetría 2×3
        TextView tm = seccion(Idioma.t("El aire a esa hora", "Air and conditions", "Воздух и условия"));
        contenido.addView(tm, mide(24));
        LinearLayout medidas = new LinearLayout(this);
        medidas.setOrientation(LinearLayout.VERTICAL);
        LinearLayout fila = null;
        for (int i = 0; i < 6; i++) {
            if (i % 2 == 0) {
                fila = new LinearLayout(this);
                medidas.addView(fila, mide(i == 0 ? 0 : 8));
            }
            LinearLayout c = tarjeta(LinearLayout.VERTICAL);
            medLabel[i] = Pixel.mono(this, "", 11, Tema.SECONDARY);
            LinearLayout valRow = new LinearLayout(this);
            valRow.setGravity(Gravity.BOTTOM);
            medVal[i] = Pixel.doto(this, "", 24, Tema.FG);
            medUnit[i] = Pixel.mono(this, "", 11, Tema.SECONDARY);
            LinearLayout.LayoutParams up = new LinearLayout.LayoutParams(-2, -2);
            up.leftMargin = dp(4);
            up.bottomMargin = dp(2);
            valRow.addView(medVal[i]);
            valRow.addView(medUnit[i], up);

            med[i] = new Pixel.Dibu(this, w -> new Cuadro(Dibujo.MW, Dibujo.MH), Math.max(3, dp(2)));
            medSub[i] = Pixel.sans(this, "", 12, Tema.SECONDARY);
            medSub[i].setLineSpacing(dp(2), 1f);

            c.addView(medLabel[i]);
            c.addView(valRow, mide(8));
            c.addView(med[i], arriba(-2, 12));
            c.addView(medSub[i], mide(12));

            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1);
            if (i % 2 == 1) p.leftMargin = dp(8);
            fila.addView(c, p);
        }
        contenido.addView(medidas, mide(12));
        conDatos = new View[]{tituloDiaFila, tira, g, ts, semana, tc, cielo, tm, medidas, mandos};

        // Pie de pantalla
        estado = Pixel.mono(this, "", 11, Tema.SECONDARY);
        contenido.addView(estado, mide(24));

        LinearLayout pie = new LinearLayout(this);
        actualizar = Pixel.boton(this, Idioma.t("Actualizar", "Update", "Обновить"), false, v -> actualiza(0));
        actualizar.setSingleLine(true);
        pie.addView(actualizar, new LinearLayout.LayoutParams(0, -1, 1));
        LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, -1, 1);
        q.leftMargin = dp(8);
        TextView btnAjustes = Pixel.boton(this, Idioma.t("Ajustes", "Settings", "Настройки"), true, v -> ciudad());
        btnAjustes.setSingleLine(true);
        pie.addView(btnAjustes, q);
        contenido.addView(pie, mide(12));

        comparte = Pixel.boton(this, Idioma.t("Compartir el tiempo", "Share weather", "Поделиться прогнозом"), false, v -> comparte());
        contenido.addView(comparte, mide(8));

        TextView cred = Pixel.mono(this, "Open-Meteo (CC BY 4.0) · CAMS", 11, Tema.MUTED);
        cred.setGravity(Gravity.CENTER_VERTICAL);
        cred.setMinHeight(dp(44));
        cred.setOnClickListener(v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://open-meteo.com/"))); } catch (android.content.ActivityNotFoundException e) { }
        });
        contenido.addView(cred, mide(8));
    }

    // ---------- pintado ----------
    private int hoy() { return o == null ? -1 : o.dia(System.currentTimeMillis()); }
    private void para() {
        hilo.removeCallbacks(avanza);
        if (pase >= 0) { pase = -1; play.refresca(); }
    }

    private void pinta() {
        long ahora = System.currentTimeMillis();
        int hoy = hoy(), d = dia >= 0 && o != null && o.vale(dia) ? dia : hoy;
        if (o != null && d != hoy && minuto < 0) minuto = 12 * 60;
        Tiempo.Foto f = Tiempo.foto(this, sitio, o, d, minuto, ahora);
        if (enMas) f = Tiempo.fotoMas(f.estado);
        paisaje.pon(f, techoPx, pase >= 0);
        paisaje.vecinos(junto(-1), junto(1));
        zonaCiudad.setVisibility(enMas ? View.GONE : View.VISIBLE);
        mas.setVisibility(enMas ? View.VISIBLE : View.GONE);
        for (View v : new View[]{estado, actualizar}) v.setVisibility(enMas ? View.GONE : View.VISIBLE);
        int ps = sitios.size() * 32 + cual() * 2 + (cabeMas() ? 1 : 0);
        if (ps != puntosSig) {
            puntosSig = ps;
            puntos.pon(w -> Dibujo.puntos(sitios.size(), cual(), cabeMas()));
        }
        play.refresca();

        boolean hay = f.estado.hayDatos;
        for (View v : conDatos) v.setVisibility(hay ? View.VISIBLE : View.GONE);
        comparte.setVisibility(hay ? View.VISIBLE : View.GONE);
        Consejo.Aviso av = hay && d == hoy ? Consejo.aviso(o, ahora) : null;
        aviso.setVisibility(av == null ? View.GONE : View.VISIBLE);
        if (av != null) { avisoT.setText(av.texto); avisoD.pon(av.dibujo); }
        vacio.setVisibility(hay || enMas ? View.GONE : View.VISIBLE);

        if (hay) {
            int h = f.estado.hora;
            ahoraBoton.setVisibility(minuto >= 0 || d != hoy ? View.VISIBLE : View.INVISIBLE);
            boolean otroDia = d != diaPintado;
            if (otroDia) { pintaTira(d, hoy); pintaSemana(d, hoy); }
            if (otroDia || h != horaPintada) pintaHora(d, h, f, ahora);
            int curMin = minuto < 0 ? o.minuto(ahora) : minuto;
            if (d != solDia || curMin != solMin) { pintaSol(d, curMin); solDia = d; solMin = curMin; }
            diaPintado = d; horaPintada = h;
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(o.bajado);
            estado.setText(Idioma.t("Actualizado ", "Updated ", "Обновлено ") + Tiempo.reloj(o.bajado, c.getTimeZone())
                + (ahora - o.bajado > 20 * Tiempo.HORA ? " · " + Tiempo.fecha(o.bajado, c.getTimeZone(), true) : ""));
        } else {
            estado.setText(f.texto);
        }
    }

    private void pintaTira(int d, int hoy) {
        tituloDia.setText(nombreDia(d, hoy, true));
        rangoDia.setText(grados(o.dv("temperature_2m_min", d)) + " / " + grados(o.dv("temperature_2m_max", d)));
        boolean moja = false;
        for (int h = 0; h < 24; h++) moja |= o.v("precipitation_probability", o.pos(d, h)) >= 5;
        for (int h = 0; h < 24; h++) {
            int i = o.pos(d, h), cod = (int) o.v("weather_code", i);
            boolean noche = o.noche(o.momento(d, h * 60));
            LinearLayout c = celdas.get(h);
            double p = o.v("precipitation_probability", i);
            ((TextView) c.getChildAt(0)).setText(Tiempo.hora(h));
            ((Pixel.Dibu) c.getChildAt(1)).pon(w -> Dibujo.tiempo(cod, noche));
            ((TextView) c.getChildAt(2)).setText(grados(o.v("temperature_2m", i)));
            ((TextView) c.getChildAt(3)).setText(p >= 5 ? Math.round(p) + "%" : " ");
            c.getChildAt(3).setVisibility(moja ? View.VISIBLE : View.GONE);
            c.setContentDescription(Tiempo.hora(h) + ", " + Tiempo.nombre(cod, noche) + ", " + grados(o.v("temperature_2m", i))
                + (p >= 5 ? Idioma.t(", lluvia ", ", rain ", ", осадки ") + Math.round(p) + "%" : ""));
        }
    }

    private void pintaSemana(int d, int hoy) {
        semana.removeAllViews();
        double mn = 99, mx = -99;
        for (int i = 0; i < o.cuantos(); i++) if (o.vale(i)) { mn = Math.min(mn, o.dv("temperature_2m_min", i)); mx = Math.max(mx, o.dv("temperature_2m_max", i)); }
        double base = mn, rango = Math.max(1, mx - mn);
        boolean primero = true;
        for (int i = 0; i < o.cuantos(); i++) {
            if (!o.vale(i)) continue;
            int cual = i, cod = (int) o.dv("weather_code", i);
            double a = o.dv("temperature_2m_min", i), b = o.dv("temperature_2m_max", i), p = o.dv("precipitation_probability_max", i);
            boolean elegido = i == d;

            LinearLayout l = new LinearLayout(this);
            l.setGravity(Gravity.CENTER_VERTICAL);
            l.setPadding(dp(12), dp(8), dp(12), dp(8));
            l.setMinimumHeight(dp(48));
            l.setBackground(Tema.Caja.row(this, elegido));

            Tema.LiveDot dot = new Tema.LiveDot(this, 6, Tema.RED);
            dot.setVisibility(elegido ? View.VISIBLE : View.INVISIBLE);
            LinearLayout.LayoutParams dpDot = new LinearLayout.LayoutParams(-2, -2);
            dpDot.rightMargin = dp(8);
            l.addView(dot, dpDot);

            TextView nom = Pixel.sansMed(this, nombreDia(i, hoy, false), 14, i < hoy ? Tema.SECONDARY : Tema.FG);
            l.addView(nom, new LinearLayout.LayoutParams(0, -2, 1.35f));

            Pixel.Dibu ico = new Pixel.Dibu(this, w -> Dibujo.tiempo(cod, false), Math.max(3, dp(2)));
            l.addView(ico, new LinearLayout.LayoutParams(dp(36), -2));

            TextView ll = Pixel.mono(this, p >= 5 ? Math.round(p) + "%" : "", 11, Tema.SECONDARY);
            ll.setGravity(Gravity.CENTER);
            l.addView(ll, new LinearLayout.LayoutParams(dp(36), -2));

            TextView ta = Pixel.mono(this, grados(a), 12, Tema.SECONDARY);
            TextView tb = Pixel.mono(this, grados(b), 12, Tema.FG);
            ta.setGravity(Gravity.END); tb.setGravity(Gravity.END);
            l.addView(ta, new LinearLayout.LayoutParams(dp(32), -2));

            float x = (float) ((a - base) / rango), y = (float) ((b - base) / rango);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1.15f);
            tp.leftMargin = tp.rightMargin = dp(8);
            l.addView(new Pixel.Dibu(this, w -> Dibujo.tramo(Math.max(12, w), x, y, -1), Math.max(3, dp(2))), tp);

            l.addView(tb, new LinearLayout.LayoutParams(dp(32), -2));
            l.setContentDescription(nombreDia(i, hoy, true) + ", " + Tiempo.nombre(cod, false)
                + Idioma.t(", de ", ", ", ", от ") + grados(a) + Idioma.t(" a ", " to ", " до ") + grados(b)
                + (p >= 5 ? Idioma.t(", lluvia ", ", rain ", ", осадки ") + Math.round(p) + "%" : ""));
            l.setSelected(elegido);
            l.setAccessibilityDelegate(Pixel.COMO_BOTON);
            l.setOnClickListener(v -> {
                para();
                dia = cual; minuto = cual == hoy() ? -1 : 12 * 60;
                pinta();
                sc.smoothScrollTo(0, 0);
            });
            semana.addView(l, mide(primero ? 0 : 4));
            primero = false;
        }
    }

    private void pintaSol(int d, int min) {
        float a = o.minuto(o.sale(d)) / 1440f, b = o.minuto(o.pone(d)) / 1440f, f = min / 1440f;
        solD.pon(w -> Dibujo.recorridoSol(Math.max(24, w), a, b, f));
    }

    private void pintaHora(int d, int h, Tiempo.Foto f, long ahora) {
        if (celdaActiva != h) {
            if (celdaActiva >= 0 && celdaActiva < celdas.size()) {
                LinearLayout prev = celdas.get(celdaActiva);
                prev.setBackground(Tema.Caja.tile(this, false));
                prev.setSelected(false);
                ((TextView) prev.getChildAt(0)).setTextColor(Tema.SECONDARY);
            }
            LinearLayout cur = celdas.get(h);
            cur.setBackground(Tema.Caja.tile(this, true));
            cur.setSelected(true);
            ((TextView) cur.getChildAt(0)).setTextColor(Tema.FG);
            celdaActiva = h;
        }
        View c = celdas.get(h);
        tira.post(() -> {
            int dest = c.getLeft() - (tira.getWidth() - c.getWidth()) / 2;
            if (pase >= 0) tira.scrollTo(dest, 0); else tira.smoothScrollTo(dest, 0);
        });

        long momento = o.momento(d, h * 60);
        boolean noche = o.noche(momento);
        consejo = Consejo.para(o, d, h, noche, ahora);
        consejoIcono.pon(w -> Dibujo.consejo(consejo.cosa));
        consejoT.setText(consejo.titulo);
        consejoD.setText(consejo.detalle);

        long sale = o.sale(d), pone = o.pone(d), luz = (pone - sale) / Tiempo.MINUTO;
        if (pone > sale) {
            solIzq.setText("↑ " + Tiempo.reloj(sale, o.zona));
            solCentro.setText(luz / 60 + Idioma.t("h ", "h ", "ч ") + luz % 60 + Idioma.t("m", "m", "м"));
            solDer.setText("↓ " + Tiempo.reloj(pone, o.zona));
        } else {
            solIzq.setText("--:--");
            solCentro.setText(Idioma.t("Sin orto/ocaso", "No sunrise/set", "Без восхода/заката"));
            solDer.setText("--:--");
        }

        float fase = Astro.fase(o.momento(d, 12 * 60));
        long[] l = Astro.luna(o.inicio(d), o.inicio(d + 1), o.lat, o.lon);
        lunaD.pon(w -> Dibujo.luna(fase));
        lunaT.setText(Astro.nombre(fase));
        String s1 = l[0] == 0 ? "" : "↑ " + redondo(l[0]);
        String s2 = l[1] == 0 ? "" : "↓ " + redondo(l[1]);
        String hLuna = s1.isEmpty() ? s2 : s2.isEmpty() ? s1 : (l[1] < l[0] ? s2 + "  ·  " + s1 : s1 + "  ·  " + s2);
        lunaHoras.setText(hLuna.isEmpty() ? Idioma.t("Bajo el horizonte", "Below horizon", "Ниже горизонта") : hLuna);

        int i = o.pos(d, h);
        double uv = o.v("uv_index", i), hum = o.v("relative_humidity_2m", i), roc = o.v("dew_point_2m", i),
            vi = o.v("wind_speed_10m", i), ra = o.v("wind_gusts_10m", i), di = o.v("wind_direction_10m", i),
            pr = o.v("pressure_msl", i), pa = o.v("pressure_msl", i - 3), km = o.v("visibility", i) / 1000,
            aqi = o.aire("european_aqi", momento), p25 = o.aire("pm2_5", momento), p10 = o.aire("pm10", momento);

        boolean mi = Tiempo.enMillas(this);
        long vNum = Math.round(mi ? vi * .621371 : vi);
        String windSub = (Double.isNaN(di) ? "" : rumbo(di))
            + (!Double.isNaN(ra) ? (Double.isNaN(di) ? "" : " · ") + Idioma.t("rachas ", "gusts ", "порывы ") + Tiempo.racha(ra) : "");
        medida(0, vi, Idioma.t("Viento", "Wind", "Ветер"), Long.toString(vNum),
            mi ? Idioma.t("mph", "mph", "миль/ч") : Idioma.t("km/h", "km/h", "км/ч"),
            windSub.isEmpty() ? Idioma.t("Viento constante", "Steady wind", "Ровный ветер") : windSub,
            w -> Dibujo.brujula(Double.isNaN(di) ? 0f : (float) di + 180));

        medida(1, hum, Idioma.t("Humedad", "Humidity", "Влажность"), Math.round(hum) + "%", "",
            Idioma.t("Rocío ", "Dew point ", "Точка росы ") + grados(roc),
            w -> Dibujo.humedad((float) hum / 100));

        int u = Double.isNaN(uv) ? 0 : (int) Math.round(uv);
        String uvTxt = u < 3 ? Idioma.t("Bajo · sin crema", "Low · no sunscreen", "Низкий · без крема")
            : u < 6 ? Idioma.t("Moderado · usa crema", "Moderate · wear sunscreen", "Умеренный · крем")
            : u < 8 ? Idioma.t("Alto · usa crema", "High · wear sunscreen", "Высокий · крем")
            : u < 11 ? Idioma.t("Muy alto · evita sol", "Very high · avoid sun", "Очень высокий · в тень")
            : Idioma.t("Extremo · evita sol", "Extreme · avoid sun", "Экстремальный · в тень");
        medida(2, uv, Idioma.t("UV", "UV", "УФ"), Integer.toString(u), "/ 11", uvTxt, w -> Dibujo.escalera(11, u, 8));

        int na = Double.isNaN(aqi) ? 0 : aqi <= 20 ? 1 : aqi <= 40 ? 2 : aqi <= 60 ? 3 : aqi <= 80 ? 4 : aqi <= 100 ? 5 : 6;
        String[] nombres = {
            "",
            Idioma.t("Bueno", "Good", "Хороший"),
            Idioma.t("Aceptable", "Fair", "Норма"),
            Idioma.t("Moderado", "Moderate", "Средний"),
            Idioma.t("Malo", "Poor", "Плохой"),
            Idioma.t("Muy malo", "Very poor", "Очень плохой"),
            Idioma.t("Pésimo", "Severe", "Опасный")
        };
        String pmTxt = "PM2.5 " + (Double.isNaN(p25) ? "–" : Math.round(p25)) + " · PM10 " + (Double.isNaN(p10) ? "–" : Math.round(p10));
        medida(3, aqi, Idioma.t("Aire", "Air", "Воздух"), Long.toString(Math.round(aqi)), nombres[na],
            pmTxt, w -> Dibujo.escalera(6, na, 4));

        double dif = pr - pa;
        medida(4, pr, Idioma.t("Presión", "Pressure", "Давление"), Long.toString(Math.round(pr)), Idioma.t("hPa", "hPa", "гПа"),
            Double.isNaN(dif) || Math.abs(dif) < 1 ? Idioma.t("Estable", "Steady", "Стабильное")
                : dif > 0 ? Idioma.t("Subiendo", "Rising", "Растёт") : Idioma.t("Bajando", "Falling", "Падает"),
            w -> Dibujo.barometro((float) (pr - 980) / 65));

        double dist = mi ? km * .621371 : km;
        String distVal, distUnit;
        if (!mi && km < 1.0) { distVal = Long.toString(Math.max(0, Math.round(km * 1000))); distUnit = Idioma.t("m", "m", "м"); }
        else { distVal = dist >= 10 ? Long.toString(Math.round(dist)) : String.format(java.util.Locale.US, "%.1f", dist); distUnit = mi ? Idioma.t("mi", "mi", "миль") : Idioma.t("km", "km", "км"); }
        medida(5, km, Idioma.t("Visibilidad", "Visibility", "Видимость"), distVal, distUnit,
            km >= 20 ? Idioma.t("Horizonte limpio", "Clear horizon", "Чистый горизонт")
                : km >= 8 ? Idioma.t("Algo de bruma", "Light haze", "Лёгкая дымка")
                : km >= 2 ? Idioma.t("Visibilidad reducida", "Poor visibility", "Слабая видимость")
                : Idioma.t("Niebla cerrada", "Dense fog", "Густой туман"),
            w -> Dibujo.sierras(km));
    }

    private void medida(int i, double v, String label, String val, String unit, String sub, Pixel.Fuente f) {
        boolean hay = !Double.isNaN(v);
        medLabel[i].setText(label);
        medVal[i].setText(hay ? val : "--");
        medUnit[i].setText(hay ? unit : "");
        medSub[i].setText(hay ? sub : Idioma.t("Sin datos", "No data", "Нет данных"));
        med[i].setVisibility(hay ? View.VISIBLE : View.INVISIBLE);
        if (hay) med[i].pon(f);
    }

    // ---------- textos ----------
    private static String grados(double g) { return Double.isNaN(g) ? "–" : Tiempo.grados(g) + "°"; }
    private String redondo(long ms) { return Tiempo.reloj((ms + 150_000) / 300_000 * 300_000, o.zona); }
    private static String rumbo(double g) {
        return new String[]{
            Idioma.t("N", "N", "С"), Idioma.t("NE", "NE", "СВ"), Idioma.t("E", "E", "В"), Idioma.t("SE", "SE", "ЮВ"),
            Idioma.t("S", "S", "Ю"), Idioma.t("SO", "SW", "ЮЗ"), Idioma.t("O", "W", "З"), Idioma.t("NO", "NW", "СЗ")
        }[(int) Math.floorMod(Math.round(g / 45), 8L)];
    }
    private String nombreDia(int d, int hoy, boolean largo) {
        String s = d == hoy ? Idioma.t("Hoy", "Today", "Сегодня")
            : d == hoy - 1 ? Idioma.t("Ayer", "Yesterday", "Вчера")
            : d == hoy + 1 ? Idioma.t("Mañana", "Tomorrow", "Завтра") : null;
        if (s != null && !largo) return s;
        String f = Tiempo.fecha(o.inicio(d) + 6 * Tiempo.HORA, o.zona, largo);
        return s != null ? s + ", " + f : f.substring(0, 1).toUpperCase() + f.substring(1);
    }

    private void comparte() {
        long ahora = System.currentTimeMillis();
        int d = dia >= 0 && o != null && o.vale(dia) ? dia : hoy();
        if (o == null || !o.vale(d)) return;
        Tiempo.Foto f = Tiempo.foto(this, sitio, o, d, minuto, ahora);
        double p = o.dv("precipitation_probability_max", d);
        String t = f.lugar + ", " + f.reloj + ": " + f.estado.grados + (Tiempo.enFahrenheit(this) ? " °F · " : " °C · ") + f.texto
            + "\n" + Idioma.t("Mín ", "Low ", "Мин ") + grados(o.dv("temperature_2m_min", d))
            + Idioma.t(" · Máx ", " · High ", " · Макс ") + grados(o.dv("temperature_2m_max", d))
            + (Double.isNaN(p) ? "" : Idioma.t(" · Lluvia ", " · Rain ", " · Осадки ") + Math.round(p) + "%")
            + "\n" + consejo.titulo;
        try { startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t), null)); }
        catch (android.content.ActivityNotFoundException e) { }
    }

    // ---------- piezas ----------
    private void ciudad() { vuelve = true; startActivityForResult(new Intent(this, Ajustes.class), 1); }
    private void anade() { vuelve = true; startActivityForResult(new Intent(this, Ajustes.class).putExtra("buscar", true), 1); }
    private int dp(int v) { return Tema.dp(this, v); }
    private LinearLayout.LayoutParams mide(int arriba) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(arriba); return p; }
    private LinearLayout.LayoutParams arriba(int an, int arriba) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(an, -2); p.topMargin = dp(arriba); return p; }
    private TextView seccion(String s) {
        TextView t = Pixel.sansMed(this, s, 16, Tema.FG);
        if (android.os.Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
        return t;
    }
    private LinearLayout tarjeta(int orientacion) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(orientacion);
        l.setPadding(dp(16), dp(16), dp(16), dp(16));
        l.setBackground(Tema.Caja.card(this));
        return l;
    }
}
