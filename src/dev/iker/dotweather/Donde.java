package dev.iker.dotweather;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Dónde está el móvil, con ubicación aproximada. Hace falta tener ya el permiso. */
final class Donde {
    /** La última conocida, si no es más vieja que «edad», o null. */
    static Location ultima(Context c, long edad) {
        LocationManager m = c.getSystemService(LocationManager.class);
        Location mejor = null;
        for (String p : m.getProviders(true)) {
            try {
                Location x = m.getLastKnownLocation(p);
                if (x != null && (mejor == null || x.getTime() > mejor.getTime())) mejor = x;
            } catch (SecurityException e) { /* ese proveedor pide ubicación exacta */ }
        }
        return mejor != null && System.currentTimeMillis() - mejor.getTime() < edad ? mejor : null;
    }
    /** La de hace poco o, si no hay, espera hasta 10 s a una nueva. Fuera del hilo principal. */
    static Location busca(Context c) {
        Location x = ultima(c, 20 * Tiempo.MINUTO);
        LocationManager m = c.getSystemService(LocationManager.class);
        if (x != null || !m.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) return x;
        Location[] r = {null};
        CountDownLatch ya = new CountDownLatch(1);
        LocationListener oye = new LocationListener() {
            @Override public void onLocationChanged(Location l) { r[0] = l; ya.countDown(); }
            @Override public void onStatusChanged(String p, int s, Bundle e) { }
            @Override public void onProviderEnabled(String p) { }
            @Override public void onProviderDisabled(String p) { }
        };
        try {
            m.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, oye, Looper.getMainLooper());
            ya.await(10, TimeUnit.SECONDS);
        } catch (SecurityException e) { return null; }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        finally { m.removeUpdates(oye); }
        return r[0];
    }
    static String nombre(Context c, Location x) {
        try {
            List<Address> a = new Geocoder(c, new Locale(Idioma.codigo())).getFromLocation(x.getLatitude(), x.getLongitude(), 1);
            if (a != null && !a.isEmpty() && a.get(0).getLocality() != null) return a.get(0).getLocality();
        } catch (Exception e) { /* sin nombre, pero las coordenadas valen */ }
        return Idioma.t("Mi ubicación", "My location", "Моё место");
    }
}
