package dev.nonit0.orilla;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Lugar elegido, descarga de Open-Meteo y lectura de los datos guardados. */
final class Tiempo {
    static final long MINUTO = 60_000L, HORA = 60 * MINUTO;

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("orilla", Context.MODE_PRIVATE); }
    static String lugar(Context c) { return prefs(c).getString("lugar", "Jaén"); }

    static void guardaLugar(Context c, String nombre, double lat, double lon) {
        prefs(c).edit().putString("lugar", nombre)
            .putString("lat", String.format(Locale.ROOT, "%.2f", lat))
            .putString("lon", String.format(Locale.ROOT, "%.2f", lon))
            .remove("datos").remove("bajado").remove("elegida").commit();
    }

    static String baja(String url) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(4000); h.setReadTimeout(4000);
        try {
            if (h.getResponseCode() != 200) throw new IOException("http " + h.getResponseCode());
            try (InputStream in = h.getInputStream()) {
                ByteArrayOutputStream o = new ByteArrayOutputStream();
                byte[] b = new byte[8192];
                for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n);
                return o.toString("UTF-8");
            }
        } finally { h.disconnect(); }
    }

    /** Baja la previsión y la guarda. Devuelve false si no se ha podido. */
    static synchronized boolean actualiza(Context c) {
        SharedPreferences p = prefs(c);
        String lat = p.getString("lat", "37.77"), lon = p.getString("lon", "-3.79");
        try {
            String s = baja("https://api.open-meteo.com/v1/forecast?latitude=" + lat + "&longitude=" + lon
                + "&current=temperature_2m,weather_code&hourly=temperature_2m,weather_code"
                + "&daily=sunrise,sunset&timezone=auto&timeformat=unixtime&past_days=1&forecast_days=4");
            JSONObject o = new JSONObject(s);
            o.getJSONObject("hourly").getJSONArray("temperature_2m").getDouble(0);
            // Si han cambiado de ciudad mientras bajaba, estos datos ya no valen
            if (!lat.equals(p.getString("lat", "37.77")) || !lon.equals(p.getString("lon", "-3.79"))) return false;
            p.edit().putString("datos", s).putLong("bajado", System.currentTimeMillis()).commit();
            return true;
        } catch (IOException | JSONException e) {
            return false;
        }
    }

    /** Lo que enseña el widget en un momento dado. */
    static final class Foto {
        final Escena.Estado estado = new Escena.Estado();
        String texto = "";
    }

    static Foto foto(Context c, long ahora) {
        SharedPreferences p = prefs(c);
        Foto f = new Foto();
        Escena.Estado e = f.estado;
        try {
            JSONObject o = new JSONObject(p.getString("datos", ""));
            TimeZone zona = TimeZone.getTimeZone(o.getString("timezone"));
            JSONObject hs = o.getJSONObject("hourly");
            JSONArray th = hs.getJSONArray("time"), tt = hs.getJSONArray("temperature_2m"), tc = hs.getJSONArray("weather_code");
            Calendar cal = Calendar.getInstance(zona);
            cal.setTimeInMillis(ahora);
            int horaActual = cal.get(Calendar.HOUR_OF_DAY), elegida = horaActual;
            if (ahora - p.getLong("elegidaEn", 0) < MINUTO && p.contains("elegida")) elegida = p.getInt("elegida", horaActual);
            boolean esAhora = elegida == horaActual;
            cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
            long dia = cal.getTimeInMillis();
            // Las horas se buscan por su hora de reloj, así el cambio de hora no descoloca las barras
            int[] pos = new int[24];
            java.util.Arrays.fill(pos, -1);
            cal.add(Calendar.DAY_OF_MONTH, 1);
            long manana = cal.getTimeInMillis();
            for (int i = 0; i < th.length(); i++) {
                long ms = th.getLong(i) * 1000;
                if (ms < dia || ms >= manana || tt.isNull(i) || tc.isNull(i)) continue;
                cal.setTimeInMillis(ms);
                pos[cal.get(Calendar.HOUR_OF_DAY)] = i;
            }
            for (int i = 0; i < 24; i++) if (pos[i] < 0) pos[i] = i > 0 ? pos[i - 1] : -1;
            if (pos[0] < 0) throw new JSONException("la previsión guardada ya no cubre hoy");
            e.temps = new float[24]; e.moja = new boolean[24];
            for (int i = 0; i < 24; i++) {
                e.temps[i] = (float) tt.getDouble(pos[i]);
                e.moja[i] = tc.getInt(pos[i]) >= 51;
            }
            e.hora = elegida;
            long momento = esAhora ? ahora : th.getLong(pos[elegida]) * 1000;
            int codigo = tc.getInt(pos[elegida]);
            double grados = tt.getDouble(pos[elegida]);
            if (esAhora) {
                JSONObject cu = o.getJSONObject("current");
                if (Math.abs(ahora - cu.getLong("time") * 1000) < HORA) {
                    grados = cu.getDouble("temperature_2m"); codigo = cu.getInt("weather_code");
                } else if (pos[elegida] + 1 < tt.length() && !tt.isNull(pos[elegida] + 1)) {
                    double q = (ahora - th.getLong(pos[elegida]) * 1000) / (double) HORA;
                    grados += (tt.getDouble(pos[elegida] + 1) - grados) * Math.max(0, Math.min(1, q));
                }
            }
            e.grados = (int) Math.round(grados);
            e.cielo = cielo(codigo);
            e.fase = (float) ((((momento / 86400000.0 - 10962.7597) / 29.530588853) % 1 + 1) % 1);

            JSONObject d = o.getJSONObject("daily");
            JSONArray sale = d.getJSONArray("sunrise"), pone = d.getJSONArray("sunset"), dias = d.getJSONArray("time");
            int j = 0;
            for (int i = 0; i < dias.length(); i++) if (dias.getLong(i) * 1000 <= momento) j = i;
            long s = sale.getLong(j) * 1000, q = pone.getLong(j) * 1000;
            momentoDelDia(e, momento, s, q, j > 0 ? pone.getLong(j - 1) * 1000 : q - 24 * HORA,
                j + 1 < sale.length() ? sale.getLong(j + 1) * 1000 : s + 24 * HORA);

            f.texto = nombre(codigo, e.momento == Escena.NOCHE);
            if (e.cielo < Escena.CUBIERTO) {
                if (e.momento == Escena.ALBA) f.texto = "Amanece " + reloj(s, zona);
                if (e.momento == Escena.OCASO) f.texto = "Puesta " + reloj(q, zona);
            }
            long bajado = p.getLong("bajado", 0);
            if (ahora - bajado > 3 * HORA) {
                long hace = (ahora - bajado) / HORA;
                f.texto += " · datos de hace " + (hace < 48 ? hace + " h" : hace / 24 + " días");
            }
        } catch (JSONException ex) {
            // Sin datos: paisaje según el reloj del móvil y aviso
            e.hayDatos = false; e.temps = null; e.moja = null; e.grados = 0;
            int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            e.hora = h;
            e.momento = h < 7 || h > 20 ? Escena.NOCHE : h < 12 ? Escena.MANANA : Escena.DIA;
            f.texto = p.getBoolean("fallo", false) ? "Sin conexión. Toca para reintentar" : "Buscando el tiempo…";
        }
        return f;
    }

    static void momentoDelDia(Escena.Estado e, long m, long sale, long pone, long poneAyer, long saleManana) {
        // En latitudes extremas puede no haber alba ni ocaso; Open-Meteo da entonces horas iguales o a cero
        if (pone <= sale) { e.momento = Escena.DIA; e.recorrido = .5f; return; }
        long margen = 40 * MINUTO;
        if (m < sale - margen) { e.momento = Escena.NOCHE; e.recorrido = parte(m, poneAyer, sale); }
        else if (m > pone + margen) { e.momento = Escena.NOCHE; e.recorrido = parte(m, pone, saleManana); }
        else {
            e.recorrido = parte(m, sale, pone);
            if (m < sale + margen) e.momento = Escena.ALBA;
            else if (m > pone - margen) e.momento = Escena.OCASO;
            else e.momento = e.recorrido < .33f ? Escena.MANANA : Escena.DIA;
        }
    }
    static float parte(long m, long a, long b) { return Math.max(0, Math.min(1, (m - a) / (float) Math.max(1, b - a))); }

    static String reloj(long ms, TimeZone z) {
        Calendar c = Calendar.getInstance(z);
        c.setTimeInMillis(ms);
        return String.format(Locale.ROOT, "%d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
    }

    static int cielo(int c) {
        if (c >= 95) return Escena.TORMENTA;
        if (c >= 71 && c <= 77 || c == 85 || c == 86) return Escena.NIEVE;
        if (c >= 51) return Escena.LLUVIA;
        if (c == 45 || c == 48) return Escena.NIEBLA;
        if (c == 3) return Escena.CUBIERTO;
        return c == 2 ? Escena.NUBES : Escena.DESPEJADO;
    }

    static String nombre(int c, boolean noche) {
        switch (c) {
            case 0: return noche ? "Noche despejada" : "Despejado";
            case 1: return "Casi despejado";
            case 2: return "Nubes y claros";
            case 3: return "Nublado";
            case 45: return "Niebla";
            case 48: return "Niebla helada";
            case 51: case 53: case 55: return "Llovizna";
            case 56: case 57: case 66: case 67: return "Lluvia helada";
            case 61: return "Lluvia débil";
            case 63: return "Lluvia";
            case 65: return "Lluvia fuerte";
            case 71: return "Nieve débil";
            case 73: case 77: return "Nieve";
            case 75: return "Nieve fuerte";
            case 80: case 81: return "Chubascos";
            case 82: return "Chubascos fuertes";
            case 85: case 86: return "Chubascos de nieve";
            case 95: return "Tormenta";
            case 96: case 99: return "Tormenta con granizo";
            default: return "";
        }
    }
}
