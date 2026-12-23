package dev.nonit0.orilla;

import android.Manifest;
import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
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
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Pantalla de la app: vista previa, ciudad y botón para poner el widget. */
public class Ajustes extends Activity {
    static final int CREMA = 0xfffff3d6, SUAVE = 0xff9bd6de, CAJA = 0xff1a4560;
    private ImageView previa;
    private EditText busca;
    private LinearLayout lista;
    private TextView aviso;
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

        ScrollView sc = new ScrollView(this);
        sc.setFillViewport(true);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(20), dp(20), dp(20), dp(24));
        sc.addView(l);
        sc.setOnApplyWindowInsetsListener((v, in) -> {
            v.setPadding(0, in.getSystemWindowInsetTop(), 0, in.getSystemWindowInsetBottom());
            return in;
        });

        previa = new ImageView(this);
        previa.setAdjustViewBounds(true);
        GradientDrawable marco = caja(24);
        previa.setBackground(marco);
        previa.setClipToOutline(true);
        l.addView(previa, medida(0));

        if (widgetId == 0) l.addView(boton("Poner en la pantalla de inicio", CREMA, 0xff0f3046, v -> ponWidget()), medida(16));

        TextView t = texto("Ciudad", 18, CREMA);
        l.addView(t, medida(24));
        busca = new EditText(this);
        busca.setHint("Busca una ciudad o un pueblo");
        busca.setHintTextColor(SUAVE);
        busca.setTextColor(CREMA);
        busca.setSingleLine();
        busca.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        busca.setBackground(caja(12));
        busca.setPadding(dp(16), dp(14), dp(16), dp(14));
        busca.setOnEditorActionListener((v, a, e) -> { buscar(); return true; });
        l.addView(busca, medida(8));
        LinearLayout fila = new LinearLayout(this);
        fila.addView(boton("Buscar", CAJA, CREMA, v -> buscar()), new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(0, -2, 1);
        q.leftMargin = dp(8);
        fila.addView(boton("Usar mi ubicación", CAJA, CREMA, v -> ubicar()), q);
        l.addView(fila, medida(8));
        aviso = texto("", 14, SUAVE);
        l.addView(aviso, medida(12));
        lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        l.addView(lista, medida(0));

        l.addView(texto("Se actualiza sola cada media hora, más o menos. Toca una barra para ver esa hora; al par de minutos vuelve a la actual. Toca el paisaje para actualizar.", 14, SUAVE), medida(24));
        TextView cred = texto("Datos de Open-Meteo.com (CC BY 4.0)", 14, SUAVE);
        cred.setPadding(0, dp(12), 0, dp(12));
        cred.setOnClickListener(v -> abre("https://open-meteo.com/"));
        l.addView(cred, medida(0));
        setContentView(sc);
        previa.post(this::refresca);
    }

    @Override protected void onResume() { super.onResume(); hilo.post(anima); }
    @Override protected void onPause() { super.onPause(); hilo.removeCallbacks(anima); }

    private void refresca() {
        int an = previa.getWidth();
        new Thread(() -> {
            dibuja(an);
            boolean bien = Widget.refresca(getApplicationContext(), true, 10 * Tiempo.MINUTO);
            dibuja(an);
            runOnUiThread(() -> aviso.setText(bien ? "Lugar actual: " + Tiempo.lugar(this) : "No he podido bajar los datos. Mira la conexión."));
        }).start();
    }
    private void dibuja(int an) {
        Tiempo.Foto f = Tiempo.foto(this, System.currentTimeMillis());
        Bitmap[] b = Pintor.pinta(this, f, an, Math.round(an * 1.03f), Escena.FOTOGRAMAS);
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
            Button b = boton(nombre + (zona.isEmpty() ? "" : ", " + zona) + (pais.isEmpty() ? "" : " (" + pais + ")"), CAJA, CREMA,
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
        refresca();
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
    private void abre(String u) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); } catch (android.content.ActivityNotFoundException e) { aviso.setText(u); }
    }

    // ---------- piezas ----------
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private LinearLayout.LayoutParams medida(int arriba) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(arriba);
        return p;
    }
    private GradientDrawable caja(int radio) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(CAJA); g.setCornerRadius(dp(radio));
        return g;
    }
    private TextView texto(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        return t;
    }
    private Button boton(String s, int fondo, int color, View.OnClickListener al) {
        Button b = new Button(this);
        b.setText(s); b.setAllCaps(false); b.setTextSize(15); b.setTextColor(color);
        GradientDrawable g = caja(12);
        g.setColor(fondo);
        b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x40ffffff), g, null));
        b.setStateListAnimator(null);
        b.setMinHeight(dp(48));
        b.setPadding(dp(16), dp(10), dp(16), dp(10));
        b.setOnClickListener(al);
        return b;
    }
}
