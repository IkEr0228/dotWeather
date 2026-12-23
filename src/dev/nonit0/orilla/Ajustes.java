package dev.nonit0.orilla;

import android.Manifest;
import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Ciudad, widget y versión. También es la pantalla de configuración del widget. */
public class Ajustes extends Activity {
    private ImageView previa;
    private EditText busca;
    private LinearLayout lista;
    private TextView aviso, versionT, solaB, miraB;
    private int widgetId;
    private final Handler hilo = new Handler(Looper.getMainLooper());
    private int paso = 0;
    private Bitmap[] cuadros;
    private final Runnable anima = new Runnable() {
        @Override public void run() {
            if (cuadros != null) previa.setImageBitmap(cuadros[paso++ % cuadros.length]);
            hilo.postDelayed(this, 420);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        widgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0);
        if (widgetId != 0) setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId));

        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        int an = Math.min(getResources().getDisplayMetrics().widthPixels, dp(480));
        Pixel.s = Math.max(1, Math.round(an / 195f));
        Pixel.pal = Escena.PALETAS[Escena.paleta(Tiempo.foto(this, System.currentTimeMillis()).estado)];
        ScrollView sc = new ScrollView(this);
        sc.setFillViewport(true);
        sc.setBackgroundColor(Pixel.color(0));
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(16), dp(16), dp(24));
        sc.addView(l);
        sc.setOnApplyWindowInsetsListener((v, in) -> {
            v.setPadding(0, in.getSystemWindowInsetTop(), 0, in.getSystemWindowInsetBottom());
            return in;
        });

        l.addView(Pixel.texto(this, "¿Dónde miramos el tiempo?", 28, Pixel.CLARO), medida(8));
        busca = new EditText(this);
        busca.setTypeface(Pintor.letra(this));
        busca.setTextSize(20);
        busca.setHint("Busca una ciudad o un pueblo");
        busca.setHintTextColor(Pixel.color(4));
        busca.setTextColor(Pixel.color(5));
        busca.setSingleLine();
        busca.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        busca.setBackground(new Pixel.Marco(Pixel.Marco.TABLA));
        busca.setPadding(dp(16), dp(14), dp(16), dp(18));
        busca.setOnEditorActionListener((v, a, e) -> { buscar(); return true; });
        l.addView(busca, medida(16));
        LinearLayout fila = new LinearLayout(this);
        fila.addView(Pixel.boton(this, "Buscar", true, v -> buscar()), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, -2, 1);
        q.leftMargin = dp(8);
        fila.addView(Pixel.boton(this, "Usar mi ubicación", false, v -> ubicar()), q);
        l.addView(fila, medida(8));
        aviso = Pixel.texto(this, "Ahora: " + Tiempo.lugar(this), 18, Pixel.SUAVE);
        aviso.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        l.addView(aviso, medida(14));
        lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        l.addView(lista, medida(0));

        l.addView(Pixel.texto(this, "El widget", 24, Pixel.CLARO), medida(32));
        previa = new ImageView(this);
        previa.setAdjustViewBounds(true);
        l.addView(previa, medida(10));
        l.addView(Pixel.texto(this, "Toca el paisaje para abrir la app, una barra para ver esa hora y el triángulo para pasar el día entero. Se actualiza solo cada media hora, más o menos.", 18, Pixel.SUAVE), medida(12));
        l.addView(Pixel.boton(this, widgetId == 0 ? "Poner en la pantalla de inicio" : "Listo", widgetId != 0, v -> { if (widgetId == 0) ponWidget(); else finish(); }), medida(14));

        l.addView(Pixel.texto(this, "Versiones nuevas", 24, Pixel.CLARO), medida(32));
        versionT = Pixel.texto(this, "", 18, Pixel.SUAVE);
        versionT.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        l.addView(versionT, medida(10));
        solaB = Pixel.boton(this, "", false, v -> cambiaSola());
        if (Version.puedeSola()) l.addView(solaB, medida(14));
        miraB = Pixel.boton(this, "", false, v -> version());
        l.addView(miraB, medida(8));
        setContentView(sc);
        previa.post(this::refresca);
    }

    @Override protected void onStart() { super.onStart(); Version.delante++; }
    @Override protected void onStop() { super.onStop(); Version.delante--; }
    @Override protected void onResume() {
        super.onResume();
        hilo.post(anima);
        Version.oyente = () -> pintaVersion("");
        Tarea.programaVersion(this);
        pintaVersion("");
    }
    @Override protected void onPause() { super.onPause(); hilo.removeCallbacks(anima); Version.oyente = null; }

    // ---------- versiones ----------
    private void pintaVersion(String nota) {
        String v = Version.nueva(this), t = "Tienes la " + Version.mia(this) + (v == null ? "." : " y ya está la " + v + ".");
        boolean quiere = Version.quiereSola(this), sola = Version.sola(this);
        if (sola) t += " Orilla mira una vez al día si hay otra y la instala sola cuando no la estás usando.";
        else if (quiere) t += " Para que se instale sola, falta que dejes a Orilla instalar apps.";
        else if (Version.puedeSola()) t += " Orilla puede instalar las nuevas sola. Android te pedirá una vez que la dejes instalar apps.";
        if (!Version.error.isEmpty()) nota = Version.error;
        versionT.setText(nota.isEmpty() ? t : t + "\n" + nota);
        solaB.setText(sola ? "Dejar de instalarlas solas" : quiere ? "Dar el permiso" : "Instalarlas solas");
        miraB.setText(v == null ? "Buscar versión nueva" : "Instalar la " + v);
        miraB.setEnabled(true);
    }
    private void cambiaSola() {
        boolean quiere = !Version.sola(this);
        // Se guarda antes de pedir el permiso: al darlo, Android puede cerrar la app
        Version.prefs(this).edit().putBoolean("sola", quiere).commit();
        Tarea.programaVersion(this);
        if (quiere && !Version.permiso(this)) {
            try { startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()))); }
            catch (android.content.ActivityNotFoundException e) { pintaVersion("Búscalo en los ajustes del móvil: «Instalar apps desconocidas»."); return; }
        }
        pintaVersion("");
    }
    private void version() {
        boolean hay = Version.nueva(this) != null;
        Version.error = "";
        miraB.setEnabled(false);
        miraB.setText(hay ? "Bajando…" : "Buscando…");
        new Thread(() -> {
            String nota = "";
            if (hay) {
                try { Version.instala(getApplicationContext(), true); return; }
                catch (java.io.IOException e) { nota = "No he podido bajarla. Mira la conexión."; }
            } else if (!Version.mira(getApplicationContext())) nota = "No he podido mirarlo. Prueba en un rato.";
            else if (Version.nueva(this) == null) nota = "Es la última.";
            String n = nota;
            runOnUiThread(() -> pintaVersion(n));
        }).start();
    }

    private void refresca() {
        int an = previa.getWidth();
        new Thread(() -> {
            dibuja(an);
            boolean bien = Widget.refresca(getApplicationContext(), true, 10 * Tiempo.MINUTO);
            dibuja(an);
            runOnUiThread(() -> aviso.setText(bien ? "Ahora: " + Tiempo.lugar(this) : "No he podido bajar los datos. Mira la conexión."));
        }).start();
    }
    private void dibuja(int an) {
        Tiempo.Foto f = Tiempo.foto(this, System.currentTimeMillis());
        Bitmap[] b = Pintor.pinta(this, f, an, Math.round(an * 1.03f), Escena.FOTOGRAMAS, false).fotos;
        runOnUiThread(() -> {
            cuadros = b;
            previa.setImageBitmap(b[0]);
            previa.setContentDescription(Tiempo.lugar(this) + ", " + f.estado.grados + " grados, " + f.texto);
        });
    }

    private void buscar() {
        String q = busca.getText().toString().trim();
        if (q.length() < 2) { aviso.setText("Escribe al menos dos letras."); return; }
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(busca.getWindowToken(), 0);
        aviso.setText("Buscando…");
        lista.removeAllViews();
        new Thread(() -> {
            try {
                JSONArray r = new JSONObject(Tiempo.baja("https://geocoding-api.open-meteo.com/v1/search?count=6&language=es&name=" + Uri.encode(q))).optJSONArray("results");
                runOnUiThread(() -> resultados(r, q));
            } catch (Exception e) {
                runOnUiThread(() -> aviso.setText("No he podido buscar. Mira la conexión."));
            }
        }).start();
    }

    private void resultados(JSONArray r, String q) {
        lista.removeAllViews();
        if (r == null || r.length() == 0) { aviso.setText("No encuentro «" + q + "»."); return; }
        aviso.setText("Elige una:");
        for (int i = 0; i < r.length(); i++) {
            JSONObject o = r.optJSONObject(i);
            String nombre = o.optString("name"), zona = o.optString("admin1"), pais = o.optString("country");
            TextView b = Pixel.boton(this, nombre + (zona.isEmpty() ? "" : ", " + zona) + (pais.isEmpty() ? "" : " (" + pais + ")"), false,
                v -> elige(nombre, o.optDouble("latitude"), o.optDouble("longitude")));
            b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            lista.addView(b, medida(8));
        }
    }

    private void elige(String nombre, double lat, double lon) {
        Tiempo.guardaLugar(this, nombre, lat, lon);
        lista.removeAllViews();
        busca.setText("");
        aviso.setText("Bajando los datos de " + nombre + "…");
        new Thread(() -> {
            boolean bien = Widget.refresca(getApplicationContext(), true, 0);
            runOnUiThread(() -> { if (bien) finish(); else aviso.setText("No he podido bajar los datos. Mira la conexión."); });
        }).start();
    }

    private void ubicar() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
            return;
        }
        LocationManager m = getSystemService(LocationManager.class);
        Location mejor = null;
        for (String p : m.getProviders(true)) {
            try {
                Location x = m.getLastKnownLocation(p);
                if (x != null && (mejor == null || x.getTime() > mejor.getTime())) mejor = x;
            } catch (SecurityException e) { /* ese proveedor pide ubicación exacta */ }
        }
        if (mejor != null && System.currentTimeMillis() - mejor.getTime() < 2 * Tiempo.HORA) { ponUbicacion(mejor); return; }
        if (!m.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) { aviso.setText("Activa la ubicación del móvil o busca la ciudad."); return; }
        aviso.setText("Buscando dónde estás…");
        LocationListener oye = new LocationListener() {
            @Override public void onLocationChanged(Location x) { hilo.removeCallbacksAndMessages("ubi"); m.removeUpdates(this); ponUbicacion(x); }
            @Override public void onStatusChanged(String p, int s, Bundle e) { }
            @Override public void onProviderEnabled(String p) { }
            @Override public void onProviderDisabled(String p) { }
        };
        m.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, oye);
        hilo.postAtTime(() -> { m.removeUpdates(oye); aviso.setText("No doy con tu ubicación. Busca la ciudad."); }, "ubi", android.os.SystemClock.uptimeMillis() + 15000);
    }
    @Override public void onRequestPermissionsResult(int c, String[] p, int[] r) {
        if (r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) ubicar();
        else aviso.setText("Sin permiso de ubicación. Busca la ciudad por su nombre.");
    }
    private void ponUbicacion(Location x) {
        new Thread(() -> {
            String n = "Mi ubicación";
            try {
                List<Address> a = new Geocoder(this, new Locale("es")).getFromLocation(x.getLatitude(), x.getLongitude(), 1);
                if (a != null && !a.isEmpty() && a.get(0).getLocality() != null) n = a.get(0).getLocality();
            } catch (Exception e) { /* sin nombre, pero las coordenadas valen */ }
            String nombre = n;
            runOnUiThread(() -> elige(nombre, x.getLatitude(), x.getLongitude()));
        }).start();
    }

    private void ponWidget() {
        AppWidgetManager m = AppWidgetManager.getInstance(this);
        if (!m.isRequestPinAppWidgetSupported() || !m.requestPinAppWidget(new ComponentName(this, Widget.class), null, null))
            aviso.setText("Tu pantalla de inicio no deja ponerlo desde aquí. Mantén pulsado un hueco, entra en Widgets y busca Orilla.");
    }
    // ---------- piezas ----------
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private LinearLayout.LayoutParams medida(int arriba) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(arriba);
        return p;
    }
}
