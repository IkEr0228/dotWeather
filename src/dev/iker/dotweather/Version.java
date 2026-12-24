package dev.iker.dotweather;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.os.Build;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Actualizaciones desde GitHub (IkEr0228/dotWeather).
 * Comprueba la última etiqueta vía redirección HEAD (sin cuota API), descarga dotWeather.apk solo desde GitHub HTTPS,
 * verifica paquete, versionCode y firma antes de entregarlo a PackageInstaller.
 */
public class Version extends BroadcastReceiver {
    static final String REPO = "https://github.com/IkEr0228/dotWeather/releases";
    static final Pattern ETIQUETA = Pattern.compile("https://github\\.com/IkEr0228/dotWeather/releases/tag/v(\\d{1,6}(?:\\.\\d{1,6}){0,4})");
    private static final int TOPE = 30 << 20, SALTOS = 5;
    private static final String OTRA_FIRMA = "firma distinta";

    /** Pantallas abiertas: con la app a la vista no se dispara la instalación silenciosa. */
    static volatile int delante = 0;
    /** Callback de la pantalla visible; se invoca en el hilo principal. */
    static volatile Runnable oyente;
    static volatile String error = "";
    private static volatile boolean instalando;

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("version", Context.MODE_PRIVATE); }

    static String mia(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; }
        catch (PackageManager.NameNotFoundException e) { throw new IllegalStateException(e); }
    }

    /** Número de la versión publicada si es más nueva que la instalada, o null. */
    static String nueva(Context c) {
        String v = prefs(c).getString("ultima", null);
        return v != null && compara(v, mia(c)) > 0 ? v : null;
    }

    static int compara(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int d = Integer.compare(i < x.length ? Integer.parseInt(x[i]) : 0, i < y.length ? Integer.parseInt(y[i]) : 0);
            if (d != 0) return d;
        }
        return 0;
    }

    static boolean puedeSola() { return Build.VERSION.SDK_INT >= 31; }
    static boolean permiso(Context c) { return c.getPackageManager().canRequestPackageInstalls(); }
    static boolean quiereSola(Context c) { return puedeSola() && prefs(c).getBoolean("sola", false); }
    static boolean sola(Context c) { return quiereSola(c) && permiso(c); }

    /** Versión pospuesta con «Más tarde» en esta sesión. */
    static String pospuesta;

    static boolean avisa(Context c) {
        String v = nueva(c);
        if (v == null || v.equals(pospuesta) || v.equals(prefs(c).getString("callada", ""))) return false;
        return !sola(c) || v.equals(prefs(c).getString("fallida", ""));
    }
    static void calla(Context c) { prefs(c).edit().putString("callada", nueva(c)).commit(); }

    /** Al abrir la app se comprueba como mucho una vez por hora. */
    static boolean tocaMirar(Context c) {
        long hace = System.currentTimeMillis() - prefs(c).getLong("mirado", 0);
        return hace < 0 || hace > Tiempo.HORA;
    }

    /** Extrae el número de versión desde la cabecera Location de GitHub /releases/latest. */
    static String extraeVersion(String location) {
        Matcher m = ETIQUETA.matcher(location == null ? "" : location);
        return m.matches() ? m.group(1) : null;
    }

    /** Pregunta a GitHub cuál es la última versión publicada en IkEr0228/dotWeather. */
    static boolean mira(Context c) {
        try {
            HttpURLConnection h = (HttpURLConnection) new URL(REPO + "/latest").openConnection();
            h.setInstanceFollowRedirects(false);
            h.setRequestMethod("HEAD");
            h.setConnectTimeout(6000); h.setReadTimeout(6000);
            try {
                String v = extraeVersion(h.getHeaderField("Location"));
                if (v == null) return false;
                prefs(c).edit().putString("ultima", v).putLong("mirado", System.currentTimeMillis()).commit();
                return true;
            } finally { h.disconnect(); }
        } catch (IOException e) { return false; }
    }

    /** Descarga dotWeather.apk de nuestro repo, verifica firma/versionCode y lo entrega a Android. */
    @SuppressWarnings("deprecation")
    static void instala(Context c, boolean aMano) throws IOException {
        String v = nueva(c);
        if (v == null) return;
        synchronized (Version.class) { if (instalando) return; instalando = true; }
        File f = new File(c.getCacheDir(), "nueva.apk");
        boolean entregada = false;
        try {
            baja(REPO + "/download/v" + v + "/dotWeather.apk", f);
            PackageManager pm = c.getPackageManager();
            PackageInfo i = pm.getPackageArchiveInfo(f.getPath(), PackageManager.GET_SIGNATURES);
            try {
                PackageInfo esta = pm.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNATURES);
                if (i == null || !c.getPackageName().equals(i.packageName) || i.versionCode <= esta.versionCode)
                    throw new IOException("el archivo no es una versión más nueva");
                if (i.signatures != null && i.signatures.length > 0 && !Arrays.equals(i.signatures, esta.signatures))
                    throw new IOException(OTRA_FIRMA);
            } catch (PackageManager.NameNotFoundException e) { throw new IOException(e); }

            PackageInstaller pi = pm.getPackageInstaller();
            for (PackageInstaller.SessionInfo s : pi.getMySessions()) {
                try { pi.abandonSession(s.getSessionId()); } catch (SecurityException e) { /* ya cerrada */ }
            }
            PackageInstaller.SessionParams p = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            p.setAppPackageName(c.getPackageName());
            p.setSize(f.length());
            if (puedeSola()) p.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
            int id = pi.createSession(p);
            try (PackageInstaller.Session s = pi.openSession(id)) {
                try (InputStream in = new FileInputStream(f); OutputStream o = s.openWrite("dotWeather.apk", 0, f.length())) {
                    copia(in, o);
                    s.fsync(o);
                }
                PendingIntent r = PendingIntent.getBroadcast(c, 900, new Intent(c, Version.class).putExtra("aMano", aMano).putExtra("version", v),
                    PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0));
                s.commit(r.getIntentSender());
                entregada = true;
            } finally { if (!entregada) pi.abandonSession(id); }
        } finally {
            f.delete();
            if (!entregada) instalando = false;
        }
    }

    static String motivo(IOException e) {
        return OTRA_FIRMA.equals(e.getMessage())
            ? Idioma.t("El archivo no lleva la firma de dotWeather. No lo instalo.", "This APK is not signed by dotWeather. Not installing it.", "Подпись APK не совпадает с dotWeather. Установка отменена.")
            : Idioma.t("No se pudo descargar. Revisa la conexión.", "Could not download it. Check your connection.", "Не удалось скачать. Проверь соединение.");
    }

    /** Solo HTTPS y solo hosts oficiales de GitHub en cada redirección. */
    static boolean deGitHub(URL u) {
        String h = u.getHost().toLowerCase(Locale.ROOT);
        return "https".equals(u.getProtocol()) && (h.equals("github.com") || h.endsWith(".github.com") || h.endsWith(".githubusercontent.com"));
    }

    private static void baja(String url, File f) throws IOException {
        URL u = new URL(url);
        for (int i = 0; i <= SALTOS; i++) {
            if (!deGitHub(u)) throw new IOException("no es de GitHub");
            HttpURLConnection h = (HttpURLConnection) u.openConnection();
            h.setInstanceFollowRedirects(false);
            h.setConnectTimeout(8000); h.setReadTimeout(15000);
            try {
                int r = h.getResponseCode();
                String a = h.getHeaderField("Location");
                if (r >= 300 && r < 400 && a != null) { u = new URL(u, a); continue; }
                if (r != 200) throw new IOException("http " + r);
                try (InputStream in = h.getInputStream(); OutputStream o = new FileOutputStream(f)) { copia(in, o); }
                return;
            } finally { h.disconnect(); }
        }
        throw new IOException("demasiados saltos");
    }

    private static void copia(InputStream in, OutputStream o) throws IOException {
        byte[] b = new byte[16384];
        int total = 0;
        for (int n; (n = in.read(b)) > 0; ) {
            if ((total += n) > TOPE) throw new IOException("demasiado grande");
            o.write(b, 0, n);
        }
    }

    @Override public void onReceive(Context c, Intent i) {
        Sitio.cargaIdioma(c);
        String a = i.getAction();
        if (Intent.ACTION_LOCALE_CHANGED.equals(a)) { Widget.aparte(this, c, false); return; }
        if (Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) {
            Tarea.programaVersion(c);
            Widget.aparte(this, c, true);
            return;
        }
        if (!i.hasExtra(PackageInstaller.EXTRA_STATUS)) return;
        int e = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        instalando = false;
        error = "";
        if (e != PackageInstaller.STATUS_SUCCESS && !i.getBooleanExtra("aMano", false))
            prefs(c).edit().putString("fallida", i.getStringExtra("version")).commit();
        if (e == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent pide = i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (i.getBooleanExtra("aMano", false) && delante > 0 && pide != null) {
                try { c.startActivity(pide.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
                catch (RuntimeException x) { error = Idioma.t("No se pudo abrir el instalador", "Could not open installer", "Не удалось открыть установщик"); }
            } else {
                try { c.getPackageManager().getPackageInstaller().abandonSession(i.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)); }
                catch (SecurityException x) { /* ya cerrada */ }
            }
        } else if (e == PackageInstaller.STATUS_FAILURE_STORAGE) error = Idioma.t("No hay espacio suficiente", "Not enough storage space", "Недостаточно памяти на устройстве");
        else if (e == PackageInstaller.STATUS_FAILURE_ABORTED) error = Idioma.t("Instalación cancelada", "Installation cancelled", "Установка отменена");
        else if (e != PackageInstaller.STATUS_SUCCESS) error = Idioma.t("Android bloqueó la instalación", "Android did not allow installation", "Android заблокировал установку");
        Runnable o = oyente;
        if (o != null) o.run();
    }
}
