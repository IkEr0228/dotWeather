package dev.iker.dotweather;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Repinta los widgets al cambiar de idioma o al actualizar la app. */
public class Version extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (Intent.ACTION_LOCALE_CHANGED.equals(a)) Widget.aparte(this, c, false);
        else if (Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) Widget.aparte(this, c, true);
    }
}
