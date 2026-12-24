package dev.iker.dotweather;

import android.app.AlarmManager;
import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

/** Toques del widget: una barra enseña esa hora un par de minutos (la alarma es inexacta) y el botón pasa el día entero. */
public class Toque extends BroadcastReceiver {
    static final int VUELVE = -2, PASE = -3, PUESTO = -4;
    /** Cambia con cada toque; si cambia durante un pase, el pase se para. */
    private static volatile int turno = 0;
    private static volatile boolean pasando = false;

    @Override public void onReceive(Context c, Intent i) {
        int h = i.getIntExtra("hora", VUELVE), s = i.getIntExtra("sitio", Sitio.todos(c).get(0)), mio;
        if (h == PUESTO) {
            // El widget que se ha puesto desde la app, con el sitio elegido allí
            int w = i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0);
            if (w != 0) { Sitio.ponWidget(c, w, s); Sitio.mira(c, s); }
            Widget.aparte(this, c, true);
            return;
        }
        mio = ++turno;
        if (h >= 0) {
            Tiempo.prefs(c, s).edit().putInt("elegida", h).putLong("elegidaEn", System.currentTimeMillis()).commit();
            c.getSystemService(AlarmManager.class).set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 61_000, Widget.toque(c, s, VUELVE));
            Widget.aparte(this, c, false);
            return;
        }
        Tiempo.prefs(c, s).edit().remove("elegida").commit();
        if (h != PASE || pasando) { Widget.aparte(this, c, h == VUELVE); return; }
        PendingResult fin = goAsync();
        Context app = c.getApplicationContext();
        pasando = true;
        new Thread(() -> {
            try { pase(app, s, mio); } finally { pasando = false; fin.finish(); }
        }).start();
    }

    /** Las 24 horas seguidas, con margen de sobra bajo los 10 s que Android deja a un receptor. */
    private static void pase(Context c, int s, int mio) {
        long ahora = System.currentTimeMillis(), empieza = SystemClock.elapsedRealtime();
        Tiempo.Datos d = Tiempo.datos(c, s);
        int dia = d == null ? -1 : d.dia(ahora);
        if (dia >= 0) for (int h = 0; h < 24 && turno == mio; ) {
            Widget.pinta(c, s, Tiempo.foto(c, s, d, dia, h * 60, ahora), 1);
            long va = SystemClock.elapsedRealtime() - empieza, toca = (h + 1) * 270L;
            if (toca > va) SystemClock.sleep(toca - va);
            h = Math.max(h + 1, (int) ((SystemClock.elapsedRealtime() - empieza) / 270));   // si el móvil va lento, salta horas
        }
        if (turno == mio) Widget.pintaTodos(c);
    }
}
