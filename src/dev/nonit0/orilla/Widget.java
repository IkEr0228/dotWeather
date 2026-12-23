package dev.nonit0.orilla;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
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
        if (bajar && Tiempo.caducado(c, caduca)) {
            if (!Tiempo.prefs(c).contains("datos")) pintaTodos(c);
            bien = Tiempo.actualiza(c);
            Tiempo.prefs(c).edit().putBoolean("fallo", !bien).commit();
        }
        pintaTodos(c);
        return bien;
    }

    static void pintaTodos(Context c) { pintaTodos(c, Tiempo.foto(c, System.currentTimeMillis()), Escena.FOTOGRAMAS); }

    static synchronized void pintaTodos(Context c, Tiempo.Foto f, int fotogramas) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        float d = c.getResources().getDisplayMetrics().density;
        for (int id : m.getAppWidgetIds(new ComponentName(c, Widget.class))) {
            Bundle o = m.getAppWidgetOptions(id);
            int an = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0), al = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
            if (an <= 0 || al <= 0) { an = 320; al = 330; }
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
            Pintor.Hoja h = Pintor.pinta(c, f, Math.round(an * d), Math.round(al * d), fotogramas, fotogramas == 1);
            for (int i = 0; i < FOTOS.length; i++) v.setImageViewBitmap(FOTOS[i], h.fotos[i % h.fotos.length]);
            v.setContentDescription(android.R.id.background, Tiempo.lugar(c) + ", "
                + (f.estado.hayDatos ? f.estado.grados + " grados, " : "") + f.texto);
            // El paisaje abre la app; las barras y el botón se quedan en el widget
            v.setOnClickPendingIntent(android.R.id.background, PendingIntent.getActivity(c, 100,
                new Intent(c, Inicio.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            boolean barras = h.conBarras && f.estado.temps != null;
            v.setViewVisibility(R.id.horas, barras ? View.VISIBLE : View.INVISIBLE);
            v.setViewVisibility(R.id.play, barras ? View.VISIBLE : View.GONE);
            v.setOnClickPendingIntent(R.id.play, toque(c, Toque.PASE));
            int zona = Math.round(al * d * h.zonaBarras);
            v.setViewPadding(R.id.mando, 0, 0, 0, zona);
            for (int i = 0; i < 24; i++) {
                int barra = c.getResources().getIdentifier("h" + i, "id", c.getPackageName());
                v.setViewPadding(barra, 0, zona, 0, 0);
                v.setOnClickPendingIntent(barra, toque(c, i));
            }
            m.updateAppWidget(id, v);
        }
    }

    static PendingIntent toque(Context c, int hora) {
        return PendingIntent.getBroadcast(c, hora + 10, new Intent(c, Toque.class).putExtra("hora", hora),
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
