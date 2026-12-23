package dev.nonit0.orilla;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.RemoteViews;

public class Widget extends AppWidgetProvider {
    static final int[] FOTOS = {R.id.f0, R.id.f1, R.id.f2, R.id.f3};

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        Tarea.programa(c);
        aparte(this, c, true);
    }
    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle o) { aparte(this, c, false); }
    @Override public void onDisabled(Context c) { Tarea.quita(c); }

    /** Repinta fuera del hilo principal y, si toca, baja datos nuevos. */
    static void aparte(BroadcastReceiver r, Context c, boolean bajar) {
        BroadcastReceiver.PendingResult fin = r.goAsync();
        Context app = c.getApplicationContext();
        new Thread(() -> {
            try { refresca(app, bajar, 20 * Tiempo.MINUTO); } finally { fin.finish(); }
        }).start();
    }

    /** Devuelve false si hacía falta bajar datos y no se ha podido. */
    static boolean refresca(Context c, boolean bajar, long caduca) {
        boolean bien = true;
        long edad = System.currentTimeMillis() - Tiempo.prefs(c).getLong("bajado", 0);
        if (bajar && (edad > caduca || edad < 0)) {
            if (!Tiempo.prefs(c).contains("datos")) pintaTodos(c);
            bien = Tiempo.actualiza(c);
            Tiempo.prefs(c).edit().putBoolean("fallo", !bien).commit();
        }
        pintaTodos(c);
        return bien;
    }

    static synchronized void pintaTodos(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, Widget.class));
        if (ids.length == 0) return;
        Tiempo.Foto f = Tiempo.foto(c, System.currentTimeMillis());
        float d = c.getResources().getDisplayMetrics().density;
        for (int id : ids) {
            Bundle o = m.getAppWidgetOptions(id);
            int an = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0), al = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
            if (an <= 0 || al <= 0) { an = 320; al = 330; }
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
            Bitmap[] b = Pintor.pinta(c, f, Math.round(an * d), Math.round(al * d), Escena.FOTOGRAMAS);
            for (int i = 0; i < b.length; i++) v.setImageViewBitmap(FOTOS[i], b[i]);
            v.setContentDescription(android.R.id.background, Tiempo.lugar(c) + ", "
                + (f.estado.hayDatos ? f.estado.grados + " grados, " : "") + f.texto);
            v.setOnClickPendingIntent(R.id.escena, toque(c, -1));
            for (int h = 0; h < 24; h++)
                v.setOnClickPendingIntent(c.getResources().getIdentifier("h" + h, "id", c.getPackageName()), toque(c, h));
            m.updateAppWidget(id, v);
        }
    }

    private static PendingIntent toque(Context c, int hora) {
        return PendingIntent.getBroadcast(c, hora + 1, new Intent(c, Toque.class).putExtra("hora", hora),
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
