package dev.nonit0.orilla;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

/** Tocar una barra enseña esa hora un par de minutos (la alarma es inexacta); tocar el paisaje vuelve al presente y actualiza. */
public class Toque extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        int h = i.getIntExtra("hora", -1);
        if (h >= 0) {
            Tiempo.prefs(c).edit().putInt("elegida", h).putLong("elegidaEn", System.currentTimeMillis()).commit();
            PendingIntent vuelta = PendingIntent.getBroadcast(c, 99, new Intent(c, Toque.class).putExtra("hora", -2),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            c.getSystemService(AlarmManager.class).set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 61_000, vuelta);
            Widget.aparte(this, c, false);
        } else {
            Tiempo.prefs(c).edit().remove("elegida").commit();
            PendingResult fin = goAsync();
            Context app = c.getApplicationContext();
            new Thread(() -> {
                try { Widget.refresca(app, true, h == -1 ? Tiempo.MINUTO : 20 * Tiempo.MINUTO); } finally { fin.finish(); }
            }).start();
        }
    }
}
