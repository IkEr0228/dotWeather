package dev.iker.dotweather;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Outline;
import android.graphics.drawable.ColorDrawable;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/** Sitios, paisaje, widget, unidades e idioma en estilo Nothing OS Dark. */
public class Ajustes extends Activity {
    private EditText busca;
    private LinearLayout lista, cuadros, paisajes, botones, unidades, distancias, reloj, idiomaFila;
    private int tamano = 2;
    private TextView titulo, otro, paisajeT, paisajeD, widgetT;
    private final Map<ImageView, Bitmap[]> vistas = new LinkedHashMap<>();
    private final ExecutorService taller = Executors.newSingleThreadExecutor();
    private View[] paraBuscar;
    private ScrollView fondo;
    private TextView aviso, versionBadge, versionT, solaB, miraB;
    private View versionDot;
    private int widgetId;
    private final Handler hilo = new Handler(Looper.getMainLooper());
    private int paso = 0;
    private final Runnable anima = new Runnable() {
        @Override public void run() {
            paso++;
            for (Map.Entry<ImageView, Bitmap[]> v : vistas.entrySet())
                if (v.getValue() != null) v.getKey().setImageBitmap(v.getValue()[paso % v.getValue().length]);
            hilo.postDelayed(this, 420);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Sitio.cargaIdioma(this);
        widgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0);
        if (widgetId != 0 && !Widget.existe(this, widgetId)) widgetId = 0;
        if (widgetId != 0) setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId));

        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        int an = Math.min(getResources().getDisplayMetrics().widthPixels, dp(480));
        Pixel.s = Math.max(4, Math.min(7, Math.round(an / 180f)));

        ScrollView sc = fondo = new ScrollView(this);
        sc.setFillViewport(true);
        sc.setBackgroundColor(Tema.BG);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(16), dp(16), dp(32));
        sc.addView(l);
        sc.setOnApplyWindowInsetsListener((v, in) -> {
            v.setPadding(0, in.getSystemWindowInsetTop(), 0, in.getSystemWindowInsetBottom());
            return in;
        });

        titulo = Pixel.sansMed(this, widgetId == 0
            ? Idioma.t("Tus sitios", "Your places", "Твои места")
            : Idioma.t("Elige un sitio para el widget", "Choose a place for this widget", "Выбери место для виджета"), 24, Tema.FG);
        l.addView(titulo, medida(8));
        cuadros = new LinearLayout(this);
        cuadros.setOrientation(LinearLayout.VERTICAL);
        l.addView(cuadros, medida(12));

        otro = Pixel.sansMed(this, "", 16, Tema.FG);
        l.addView(otro, medida(24));
        busca = campo();
        busca.setFilters(new InputFilter[]{new InputFilter.LengthFilter(100)});
        busca.setHint(Idioma.t("Ciudad o pueblo", "City or town", "Город или посёлок"));
        busca.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        busca.setOnEditorActionListener((v, a, e) -> { buscar(); return true; });
        l.addView(busca, medida(12));

        LinearLayout fila = new LinearLayout(this);
        fila.addView(Pixel.boton(this, Idioma.t("Buscar", "Search", "Найти"), true, v -> buscar()), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, -2, 1);
        q.leftMargin = dp(8);
        fila.addView(Pixel.boton(this, Idioma.t("Mi ubicación", "Use location", "Геолокация"), false, v -> ubicar()), q);
        l.addView(fila, medida(8));

        aviso = Pixel.sans(this, "", 13, Tema.SECONDARY);
        aviso.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        l.addView(aviso, medida(12));
        lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        l.addView(lista, medida(4));

        paraBuscar = new View[]{busca, fila};

        if (widgetId == 0) {
            paisajeT = Pixel.sansMed(this, "", 16, Tema.FG);
            l.addView(paisajeT, medida(24));
            paisajeD = Pixel.sans(this, "", 13, Tema.SECONDARY);
            l.addView(paisajeD, medida(4));
            paisajes = new LinearLayout(this);
            paisajes.setOrientation(LinearLayout.VERTICAL);
            l.addView(paisajes, medida(12));

            l.addView(Pixel.sansMed(this, Idioma.t("Widget", "Widget", "Виджет"), 16, Tema.FG), medida(24));
            widgetT = Pixel.sans(this, "", 13, Tema.SECONDARY);
            l.addView(widgetT, medida(4));
            botones = new LinearLayout(this);
            botones.setOrientation(LinearLayout.VERTICAL);
            l.addView(botones, medida(12));

            l.addView(Pixel.sansMed(this, Idioma.t("Unidades", "Units", "Единицы"), 16, Tema.FG), medida(24));
            unidades = pistaSegmentada();
            l.addView(unidades, medida(12));
            distancias = pistaSegmentada();
            l.addView(distancias, medida(8));
            reloj = pistaSegmentada();
            l.addView(reloj, medida(8));
            montaUnidades();

            l.addView(Pixel.sansMed(this, Idioma.t("Idioma", "Language", "Язык"), 16, Tema.FG), medida(24));
            idiomaFila = pistaSegmentada();
            l.addView(idiomaFila, medida(12));
            montaIdioma();

            l.addView(Pixel.sansMed(this, Idioma.t("Actualizaciones", "Updates", "Обновления"), 16, Tema.FG), medida(24));
            LinearLayout vCard = new LinearLayout(this);
            vCard.setOrientation(LinearLayout.VERTICAL);
            vCard.setPadding(dp(16), dp(16), dp(16), dp(16));
            vCard.setBackground(Tema.Caja.card(this));

            LinearLayout vHead = new LinearLayout(this);
            vHead.setGravity(Gravity.CENTER_VERTICAL);
            versionDot = new Tema.LiveDot(this, 8, Tema.RED);
            LinearLayout.LayoutParams vdp = new LinearLayout.LayoutParams(-2, -2);
            vdp.rightMargin = dp(8);
            vHead.addView(versionDot, vdp);
            versionBadge = Pixel.mono(this, "", 12, Tema.FG);
            vHead.addView(versionBadge);
            vCard.addView(vHead);

            versionT = Pixel.sans(this, "", 13, Tema.SECONDARY);
            versionT.setLineSpacing(dp(2), 1f);
            versionT.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            vCard.addView(versionT, medida(8));

            miraB = Pixel.boton(this, "", false, v -> version());
            vCard.addView(miraB, medida(12));

            solaB = Pixel.boton(this, "", false, v -> cambiaSola());
            if (Version.puedeSola()) vCard.addView(solaB, medida(8));
            l.addView(vCard, medida(12));
        }

        if (getIntent().getBooleanExtra("buscar", false)) {
            titulo.setText(Idioma.t("Añadir un sitio", "Add a place", "Добавить место"));
            for (int i = 0; i < l.getChildCount(); i++) {
                View v = l.getChildAt(i);
                if (v != titulo && v != busca && v != fila && v != aviso && v != lista) v.setVisibility(View.GONE);
            }
            getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            busca.requestFocus();
        }
        setContentView(sc);
        monta();
        refresca(10 * Tiempo.MINUTO);
    }

    @Override protected void onStart() { super.onStart(); Version.delante++; }
    @Override protected void onStop() { super.onStop(); Version.delante--; if (oye != null) { paraUbicacion(); aviso.setText(""); } }
    @Override protected void onResume() {
        super.onResume();
        hilo.post(anima);
        if (unidades != null) montaUnidades();
        if (versionT != null) {
            Version.oyente = () -> pintaVersion("");
            Tarea.programaVersion(this);
            pintaVersion("");
        }
    }
    @Override protected void onPause() { super.onPause(); hilo.removeCallbacks(anima); Version.oyente = null; }
    @Override protected void onDestroy() { super.onDestroy(); paraUbicacion(); taller.shutdownNow(); }

    // ---------- versiones ----------
    private void pintaVersion(String nota) {
        if (versionT == null || isDestroyed()) return;
        String mia = Version.mia(this), v = Version.nueva(this);
        boolean hay = v != null;
        versionDot.setVisibility(hay ? View.VISIBLE : View.GONE);
        versionBadge.setText(hay ? "v" + mia + " → v" + v : "v" + mia + " · GitHub");
        boolean quiere = Version.quiereSola(this), sola = Version.sola(this);
        String t = hay
            ? Idioma.t("Hay una versión nueva disponible en IkEr0228/dotWeather.", "A new release is available from IkEr0228/dotWeather.", "Доступен новый релиз в IkEr0228/dotWeather.")
            : Idioma.t("Comprueba si hay versiones nuevas en GitHub.", "Check for new releases on GitHub.", "Проверка новых релизов на GitHub.");
        if (sola) t += " " + Idioma.t("Se comprueba una vez al día y se instala sola.", "Checks once a day and installs automatically.", "Проверка раз в день с автоматической установкой.");
        else if (quiere) t += " " + Idioma.t("Falta permiso para instalar apps desconocidas.", "Needs permission to install unknown apps.", "Нужно разрешение на установку приложений.");
        if (!Version.error.isEmpty()) nota = Version.error;
        versionT.setText(nota.isEmpty() ? t : t + "\n" + nota);
        solaB.setText(sola
            ? Idioma.t("Desactivar autoactualización", "Disable auto-updates", "Выключить автообновление")
            : quiere ? Idioma.t("Dar permiso", "Grant permission", "Дать разрешение")
            : Idioma.t("Instalar automáticamente", "Install automatically", "Автообновление"));
        miraB.setText(hay
            ? Idioma.t("Instalar v", "Install v", "Установить v") + v
            : Idioma.t("Buscar actualización", "Check for updates", "Проверить обновления"));
        miraB.setBackground(hay ? Tema.Caja.btnPrimary(this) : Tema.Caja.btnSecondary(this));
        miraB.setTextColor(hay ? Tema.INK : Tema.FG);
        miraB.setEnabled(true);
    }

    private void cambiaSola() {
        boolean quiere = !Version.sola(this);
        Version.prefs(this).edit().putBoolean("sola", quiere).commit();
        Tarea.programaVersion(this);
        if (quiere && !Version.permiso(this)) {
            try { startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()))); }
            catch (android.content.ActivityNotFoundException e) {
                pintaVersion(Idioma.t("Actívalo en Ajustes: «Instalar apps desconocidas».", "Enable “Install unknown apps” in system settings.", "Включи «Установка неизвестных приложений» в настройках Android."));
                return;
            }
        }
        pintaVersion("");
    }

    private void version() {
        boolean hay = Version.nueva(this) != null;
        Version.error = "";
        miraB.setEnabled(false);
        miraB.setText(hay ? Idioma.t("Descargando…", "Downloading…", "Загрузка…") : Idioma.t("Buscando…", "Checking…", "Проверка…"));
        new Thread(() -> {
            String nota = "";
            if (hay) {
                try { Version.instala(getApplicationContext(), true); return; }
                catch (java.io.IOException e) { nota = Version.motivo(e); }
            } else if (!Version.mira(getApplicationContext())) {
                nota = Idioma.t("No se pudo comprobar. Revisa la conexión.", "Could not check. Check your connection.", "Не удалось проверить. Проверь соединение.");
            } else if (Version.nueva(this) == null) {
                nota = Idioma.t("Tienes la última versión.", "You are on the latest version.", "У тебя последняя версия.");
            }
            String n = nota;
            runOnUiThread(() -> pintaVersion(n));
        }).start();
    }

    // ---------- sitios ----------
    private void monta() {
        List<Integer> sitios = Sitio.todos(this);
        int an = getResources().getDisplayMetrics().widthPixels - dp(32), al = dp(136);
        cuadros.removeAllViews();
        vistas.clear();
        for (int sitio : sitios) {
            FrameLayout f = new FrameLayout(this);
            f.setBackground(Tema.Caja.tile(this, false));
            redondea(f, dp(Tema.R_TILE));

            ImageView v = new ImageView(this);
            v.setScaleType(ImageView.ScaleType.CENTER_CROP);
            v.setAccessibilityDelegate(Pixel.COMO_BOTON);
            v.setOnClickListener(x -> toca(sitio));
            f.addView(v, new FrameLayout.LayoutParams(-1, al));

            View borde = new View(this);
            borde.setBackground(new Tema.Caja(this, 0, 0, Tema.LINE, 0, Tema.R_TILE, false));
            borde.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            f.addView(borde, new FrameLayout.LayoutParams(-1, al));

            if (widgetId == 0) {
                LinearLayout b = new LinearLayout(this);
                if (sitios.size() > 1) chico(b, Idioma.t("Quitar", "Remove", "Убрать"), sitio, () -> quita(sitio));
                chico(b, Idioma.t("Renombrar", "Rename", "Переименовать"), sitio, () -> renombra(sitio));
                FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.START);
                p.leftMargin = p.bottomMargin = dp(12);
                f.addView(b, p);
            }
            cuadros.addView(f, medida(8));
            vistas.put(v, null);
            dibuja(v, sitio, an, al);
        }
        boolean caben = sitios.size() < Sitio.TOPE;
        otro.setText(caben
            ? Idioma.t("Añadir otro sitio", "Add another place", "Добавить место")
            : Idioma.t("Límite de ", "Limit of ", "Достигнут лимит: ") + Sitio.TOPE + Idioma.t(" sitios alcanzado", " places reached", " мест"));
        for (View v : paraBuscar) v.setVisibility(caben ? View.VISIBLE : View.GONE);
        if (botones == null) return;
        widgetT.setText(Idioma.t(
            "Toca el paisaje para abrir la app, una barra para ver esa hora y el triángulo para recorrer el día",
            "Tap the landscape to open the app, a bar for that hour and play to scrub the day",
            "Нажми на пейзаж для приложения, на столбик для часа и Play для прокрутки дня"
        ));
        montaBotones(sitios);
        montaPaisajes(sitios.size() > 1);
    }

    private void montaPaisajes(boolean varios) {
        int sitio = Sitio.visto(this), suyo = Tiempo.automatico(this, sitio), mano = Tiempo.aMano(this, sitio);
        paisajeT.setText(Idioma.t("Paisaje de ", "Landscape for ", "Пейзаж · ") + Tiempo.lugar(this, sitio));
        paisajeD.setText(Idioma.t("En automático: ", "Automatic: ", "Автоматически: ") + Paraje.nombre(suyo).toLowerCase(Locale.ROOT)
            + (varios ? Idioma.t(" · Abre otro sitio en la app para cambiar el suyo", " · Open another place in the app to change its landscape", " · Открой другое место в приложении, чтобы сменить его пейзаж") : ""));
        paisajes.removeAllViews();
        int an = (getResources().getDisplayMetrics().widthPixels - dp(48)) / 3;
        int al = an * 5 / 9;
        LinearLayout fila = null;
        for (int i = -1; i < Paraje.CUANTOS; i++) {
            int cual = i;
            boolean elegida = i == mano;
            if ((i + 1) % 3 == 0) { fila = new LinearLayout(this); paisajes.addView(fila, medida(8)); }
            LinearLayout celda = new LinearLayout(this);
            celda.setOrientation(LinearLayout.VERTICAL);
            celda.setPadding(dp(4), dp(4), dp(4), dp(8));
            celda.setBackground(Tema.Caja.tile(this, elegida));
            celda.setOnClickListener(x -> ponPaisaje(sitio, cual));
            Tema.tactil(celda);

            FrameLayout imgWrap = new FrameLayout(this);
            redondea(imgWrap, dp(Tema.R_INNER));
            ImageView v = new ImageView(this);
            v.setScaleType(ImageView.ScaleType.CENTER_CROP);
            v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            imgWrap.addView(v, new FrameLayout.LayoutParams(-1, al));
            celda.addView(imgWrap, new LinearLayout.LayoutParams(-1, al));

            TextView nom = Pixel.sansMed(this, i < 0 ? Idioma.t("Auto", "Auto", "Авто") : Paraje.nombre(i), 12, elegida ? Tema.FG : Tema.SECONDARY);
            nom.setGravity(Gravity.CENTER);
            nom.setContentDescription(i < 0 ? Idioma.t("Automático", "Automatic", "Автоматически") : Paraje.nombre(i));
            celda.addView(nom, medida(8));

            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
            if (fila.getChildCount() > 0) p.leftMargin = dp(8);
            fila.addView(celda, p);
            if (taller.isShutdown()) return;
            taller.execute(() -> {
                Tiempo.Foto f = Tiempo.foto(this, sitio, System.currentTimeMillis());
                f.estado.paisaje = cual < 0 ? suyo : cual;
                f.estado.hayDatos = false;
                int s = Math.max(2, an / 80);
                Escena e = new Escena(Math.max(40, an / s), Math.max(24, al / s), f.estado);
                e.dibujaNumeros = false;
                int[] px = e.pinta(1);
                int[] buf = new int[e.w * s * e.h * s];
                Escena.pintaPuntos(px, e.w, e.h, s, buf);
                Bitmap b = Bitmap.createBitmap(e.w * s, e.h * s, Bitmap.Config.RGB_565);
                b.setPixels(buf, 0, e.w * s, 0, 0, e.w * s, e.h * s);
                runOnUiThread(() -> v.setImageBitmap(b));
            });
        }
    }

    private void ponPaisaje(int sitio, int cual) {
        Tiempo.ponPaisaje(this, sitio, cual);
        monta();
        Context c = getApplicationContext();
        new Thread(() -> Widget.pintaTodos(c)).start();
    }

    private void montaBotones(List<Integer> sitios) {
        botones.removeAllViews();
        LinearLayout t = pistaSegmentada();
        String[] n = {"2×2", "4×2", "4×4"};
        for (int i = 0; i < n.length; i++) {
            int cual = i;
            opcionSegmentada(t, n[i], Idioma.t("Tamaño ", "Size ", "Размер ") + n[i], i == tamano, () -> { tamano = cual; montaBotones(sitios); });
        }
        botones.addView(t, medida(0));
        for (int sitio : sitios)
            botones.addView(Pixel.boton(this, sitios.size() == 1
                ? Idioma.t("Añadir a la pantalla de inicio", "Add to home screen", "Добавить на рабочий стол")
                : Idioma.t("Añadir widget de ", "Add widget for ", "Виджет · ") + Tiempo.lugar(this, sitio), false, v -> ponWidget(sitio)), medida(8));
    }

    private void montaUnidades() {
        unidades.removeAllViews();
        boolean f = Tiempo.enFahrenheit(this);
        opcionSegmentada(unidades, "°C", "Celsius", !f, () -> ponUnidad(false));
        opcionSegmentada(unidades, "°F", "Fahrenheit", f, () -> ponUnidad(true));
        distancias.removeAllViews();
        boolean mi = Tiempo.enMillas(this);
        opcionSegmentada(distancias, Idioma.t("km/h", "km/h", "км/ч"), Idioma.t("Kilómetros", "Kilometers", "Километры"), !mi, () -> { Tiempo.ponMillas(this, false); montaUnidades(); });
        opcionSegmentada(distancias, "mph", Idioma.t("Millas", "Miles", "Мили"), mi, () -> { Tiempo.ponMillas(this, true); montaUnidades(); });
        reloj.removeAllViews();
        boolean en24 = Tiempo.en24(this);
        opcionSegmentada(reloj, Idioma.t("24 h", "24 h", "24 ч"), Idioma.t("Reloj de 24 horas", "24-hour clock", "24-часовой формат"), en24, () -> ponHora(true));
        opcionSegmentada(reloj, Idioma.t("12 h", "12 h", "12 ч"), Idioma.t("Reloj de 12 horas", "12-hour clock", "12-часовой формат"), !en24, () -> ponHora(false));
    }

    private void montaIdioma() {
        idiomaFila.removeAllViews();
        String cur = Sitio.cargaIdioma(this);
        String[][] ops = {
            {"", Idioma.t("Auto", "Auto", "Авто"), Idioma.t("Idioma del sistema", "System language", "Язык системы")},
            {"ru", "RU", "Русский"},
            {"en", "EN", "English"},
            {"es", "ES", "Español"}
        };
        for (String[] op : ops) {
            String cod = op[0];
            opcionSegmentada(idiomaFila, op[1], op[2], cod.equals(cur), () -> ponIdioma(cod));
        }
    }

    private void ponIdioma(String cod) {
        if (cod.equals(Sitio.cargaIdioma(this))) return;
        Sitio.ponIdioma(this, cod);
        Context c = getApplicationContext();
        new Thread(() -> Widget.pintaTodos(c)).start();
        recreate();
    }

    private void ponHora(boolean en24) {
        Tiempo.pon24(this, en24);
        montaUnidades();
        monta();
        Context c = getApplicationContext();
        new Thread(() -> Widget.pintaTodos(c)).start();
    }
    private void ponUnidad(boolean f) {
        Tiempo.ponFahrenheit(this, f);
        montaUnidades();
        monta();
        Context c = getApplicationContext();
        new Thread(() -> Widget.pintaTodos(c)).start();
    }

    private LinearLayout pistaSegmentada() {
        LinearLayout l = new LinearLayout(this);
        l.setPadding(dp(4), dp(4), dp(4), dp(4));
        l.setBackground(Tema.Caja.segTrack(this));
        return l;
    }
    private void opcionSegmentada(LinearLayout fila, String texto, String voz, boolean elegida, Runnable al) {
        TextView b = Pixel.mono(this, texto, 13, elegida ? Tema.INK : Tema.SECONDARY);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(40));
        b.setPadding(dp(8), dp(8), dp(8), dp(8));
        b.setBackground(Tema.Caja.segThumb(this, elegida));
        b.setContentDescription(voz);
        b.setSelected(elegida);
        b.setAccessibilityDelegate(Pixel.COMO_BOTON);
        b.setOnClickListener(v -> al.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        if (fila.getChildCount() > 0) p.leftMargin = dp(4);
        fila.addView(b, p);
    }

    private void dibuja(ImageView v, int sitio, int an, int al) {
        if (taller.isShutdown()) return;
        taller.execute(() -> {
            Tiempo.Foto f = Tiempo.foto(this, sitio, System.currentTimeMillis());
            Bitmap[] b = Pintor.pinta(this, f, an, al, Escena.FOTOGRAMAS, false, false).fotos;
            runOnUiThread(() -> {
                if (!vistas.containsKey(v)) return;
                vistas.put(v, b);
                v.setImageBitmap(b[0]);
                v.setContentDescription(f.lugar + ", " + (f.estado.hayDatos ? f.estado.grados + Idioma.t(" grados, ", " degrees, ", "°, ") : "") + f.texto);
            });
        });
    }

    private void refresca(long caduca) {
        new Thread(() -> {
            boolean bien = Widget.refresca(getApplicationContext(), Sitio.todos(this), true, caduca);
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                monta();
                if (!bien) aviso.setText(Idioma.t("No se pudieron actualizar todos los sitios", "Could not update all places", "Не удалось обновить все места"));
            });
        }).start();
    }

    private void toca(int sitio) {
        if (widgetId == 0) { Sitio.mira(this, sitio); setResult(RESULT_OK); }
        else {
            Sitio.ponWidget(this, widgetId, sitio);
            Sitio.mira(this, sitio);
            Context c = getApplicationContext();
            new Thread(() -> Widget.pintaTodos(c)).start();
        }
        finish();
    }
    private void quita(int sitio) {
        String n = Tiempo.lugar(this, sitio);
        Sitio.quita(this, sitio);
        monta();
        aviso.setText(Idioma.t("Eliminado ", "Removed ", "Удалено: ") + n);
        Context c = getApplicationContext();
        new Thread(() -> Widget.pintaTodos(c)).start();
    }

    private void chico(LinearLayout fila, String texto, int sitio, Runnable al) {
        TextView b = Pixel.sansMed(this, texto, 12, Tema.FG);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(36));
        b.setPadding(dp(14), dp(6), dp(14), dp(6));
        b.setBackground(new Tema.Caja(this, 0xCC0E0E0E, Tema.PRESSED, Tema.LINE, Tema.FG, Tema.R_PILL, true));
        b.setContentDescription(texto + " " + Tiempo.lugar(this, sitio));
        b.setAccessibilityDelegate(Pixel.COMO_BOTON);
        b.setOnClickListener(v -> al.run());
        Tema.tactil(b);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        if (fila.getChildCount() > 0) p.leftMargin = dp(8);
        fila.addView(b, p);
    }

    private void renombra(int sitio) {
        Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(20), dp(20), dp(20), dp(20));
        l.setBackground(Tema.Caja.dialog(this));
        l.addView(Pixel.sansMed(this, Idioma.t("Renombrar sitio", "Rename place", "Переименовать"), 18, Tema.FG));
        EditText e = campo();
        e.setText(Tiempo.lugar(this, sitio));
        e.setSelection(e.length());
        e.setHint(Tiempo.prefs(this, sitio).getString("lugar", "Madrid"));
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        Runnable guarda = () -> {
            Tiempo.renombra(this, sitio, e.getText().toString());
            d.dismiss();
            monta();
            Context c = getApplicationContext();
            new Thread(() -> Widget.pintaTodos(c)).start();
        };
        e.setImeOptions(EditorInfo.IME_ACTION_DONE);
        e.setOnEditorActionListener((v, a, k) -> { guarda.run(); return true; });
        l.addView(e, medida(16));
        l.addView(Pixel.sans(this, Idioma.t("Déjalo vacío para usar el nombre original", "Leave empty to restore the original name", "Оставь пустым для исходного названия"), 12, Tema.SECONDARY), medida(8));
        l.addView(Pixel.boton(this, Idioma.t("Guardar", "Save", "Сохранить"), true, v -> guarda.run()), medida(16));
        l.addView(Pixel.boton(this, Idioma.t("Cancelar", "Cancel", "Отмена"), false, v -> d.dismiss()), medida(8));
        d.setContentView(l);
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawable(new ColorDrawable(0));
            d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        d.show();
        if (d.getWindow() != null)
            d.getWindow().setLayout(Math.min(getResources().getDisplayMetrics().widthPixels - dp(32), dp(380)), -2);
        e.requestFocus();
    }

    private EditText campo() {
        EditText e = new EditText(this);
        e.setTypeface(Tema.sans(this));
        e.setTextSize(15);
        e.setHintTextColor(Tema.SECONDARY);
        e.setTextColor(Tema.FG);
        e.setSingleLine();
        e.setBackground(Tema.Caja.input(this));
        e.setPadding(dp(16), dp(14), dp(16), dp(14));
        return e;
    }

    private void buscar() {
        String q = busca.getText().toString().trim();
        if (q.length() < 2) { aviso.setText(Idioma.t("Escribe al menos dos letras", "Type at least two letters", "Введи хотя бы две буквы")); return; }
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(busca.getWindowToken(), 0);
        aviso.setText(Idioma.t("Buscando…", "Searching…", "Поиск…"));
        lista.removeAllViews();
        new Thread(() -> {
            try {
                JSONArray r = new JSONObject(Tiempo.baja("https://geocoding-api.open-meteo.com/v1/search?count=6&language=" + Idioma.codigo() + "&name=" + Uri.encode(q))).optJSONArray("results");
                runOnUiThread(() -> resultados(r, q));
            } catch (Exception e) {
                runOnUiThread(() -> aviso.setText(Idioma.t("No se pudo buscar. Revisa la conexión", "Could not search. Check your connection", "Ошибка поиска. Проверь сеть")));
            }
        }).start();
    }

    private void resultados(JSONArray r, String q) {
        lista.removeAllViews();
        if (r == null || r.length() == 0) { aviso.setText(Idioma.t("Sin resultados para «", "No results for “", "Ничего не найдено: «") + q + Idioma.t("»", "”", "»")); return; }
        aviso.setText(Idioma.t("Elige un resultado", "Select a result", "Выбери город"));
        for (int i = 0; i < r.length(); i++) {
            JSONObject o = r.optJSONObject(i);
            if (o == null) continue;
            double lat = o.optDouble("latitude"), lon = o.optDouble("longitude");
            if (!(Math.abs(lat) <= 90 && Math.abs(lon) <= 180)) continue;
            String nombre = o.optString("name"), zona = o.optString("admin1"), pais = o.optString("country");
            TextView b = Pixel.boton(this, nombre + (zona.isEmpty() ? "" : ", " + zona) + (pais.isEmpty() ? "" : " (" + pais + ")"), false,
                v -> elige(nombre, lat, lon, false));
            b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            lista.addView(b, medida(8));
        }
    }

    private void elige(String nombre, double lat, double lon, boolean aqui) {
        int ya = aqui ? Sitio.aqui(this) : -1, s = ya >= 0 && Sitio.cerca(this, ya, lat, lon) ? ya : Sitio.agrega(this, nombre, lat, lon);
        if (aqui) Sitio.ponAqui(this, s);
        lista.removeAllViews();
        busca.setText("");
        aviso.setText(Idioma.t("Descargando datos de ", "Downloading data for ", "Загрузка погоды: ") + nombre + "…");
        new Thread(() -> {
            boolean bien = Widget.refresca(getApplicationContext(), Collections.singleton(s), true, 10 * Tiempo.MINUTO);
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                if (bien) toca(s);
                else { monta(); aviso.setText(Idioma.t("Añadido ", "Added ", "Добавлено: ") + nombre + Idioma.t(", pero sin datos todavía", ", but could not download data yet", ", но данные пока недоступны")); }
            });
        }).start();
    }

    private LocationListener oye;
    private void paraUbicacion() {
        hilo.removeCallbacksAndMessages("ubi");
        if (oye != null) getSystemService(LocationManager.class).removeUpdates(oye);
        oye = null;
    }
    private void ubicar() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
            return;
        }
        LocationManager m = getSystemService(LocationManager.class);
        Location mejor = Donde.ultima(this, 2 * Tiempo.HORA);
        if (mejor != null) { ponUbicacion(mejor); return; }
        if (!m.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) { aviso.setText(Idioma.t("Activa la ubicación o busca la ciudad", "Turn on location or search for a city", "Включи геолокацию или найди город вручную")); return; }
        aviso.setText(Idioma.t("Buscando ubicación…", "Finding location…", "Определение локации…"));
        paraUbicacion();
        oye = new LocationListener() {
            @Override public void onLocationChanged(Location x) { paraUbicacion(); ponUbicacion(x); }
            @Override public void onStatusChanged(String p, int s, Bundle e) { }
            @Override public void onProviderEnabled(String p) { }
            @Override public void onProviderDisabled(String p) { }
        };
        m.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, oye);
        hilo.postAtTime(() -> { paraUbicacion(); aviso.setText(Idioma.t("No se encontró ubicación. Busca la ciudad", "Could not get location. Search for a city", "Локация не найдена. Найди город по названию")); }, "ubi", android.os.SystemClock.uptimeMillis() + 15000);
    }
    @Override public void onRequestPermissionsResult(int c, String[] p, int[] r) {
        if (r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) ubicar();
        else aviso.setText(Idioma.t("Sin permiso de ubicación. Busca la ciudad por nombre", "No location permission. Search by name", "Нет доступа к геолокации. Найди город по названию"));
    }
    private void ponUbicacion(Location x) {
        new Thread(() -> {
            String nombre = Donde.nombre(this, x);
            runOnUiThread(() -> { if (!isDestroyed()) elige(nombre, x.getLatitude(), x.getLongitude(), true); });
        }).start();
    }

    private void ponWidget(int sitio) {
        AppWidgetManager m = AppWidgetManager.getInstance(this);
        PendingIntent p = PendingIntent.getBroadcast(this, sitio * 100 + 97 + tamano, new Intent(this, Toque.class).putExtra("sitio", sitio).putExtra("hora", Toque.PUESTO),
            PendingIntent.FLAG_UPDATE_CURRENT | (android.os.Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0));
        if (!m.isRequestPinAppWidgetSupported() || !m.requestPinAppWidget(new ComponentName(this, Widget.TAMANOS[tamano]), null, p))
            widgetT.setText(Idioma.t(
                "Mantén pulsado un hueco en la pantalla de inicio, entra en Widgets y busca dotWeather",
                "Long-press an empty spot on your home screen, open Widgets and look for dotWeather",
                "Удерживай пустое место на рабочем столе → Виджеты → dotWeather"
            ));
    }

    private static void redondea(View v, int r) {
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline o) { o.setRoundRect(0, 0, view.getWidth(), view.getHeight(), r); }
        });
        v.setClipToOutline(true);
    }

    private int dp(int v) { return Tema.dp(this, v); }
    private LinearLayout.LayoutParams medida(int arriba) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(arriba);
        return p;
    }
}
