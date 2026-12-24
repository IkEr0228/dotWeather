package dev.iker.dotweather;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

/** Trabajo en segundo plano cuando hay red: actualiza el tiempo cada media hora. Sobrevive a los reinicios. */
public class Tarea extends JobService {
    static final int ID = 1;

    static void programa(Context c) {
        JobScheduler j = c.getSystemService(JobScheduler.class);
        if (j.getPendingJob(ID) != null) return;
        j.schedule(new JobInfo.Builder(ID, new ComponentName(c, Tarea.class))
            .setPeriodic(30 * Tiempo.MINUTO).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).build());
    }
    static void quita(Context c) { c.getSystemService(JobScheduler.class).cancel(ID); }

    @Override public boolean onStartJob(JobParameters p) {
        if (p.getJobId() != ID) return false;
        new Thread(() -> jobFinished(p, !Widget.refresca(getApplicationContext(), Widget.conWidget(getApplicationContext()), true, 15 * Tiempo.MINUTO))).start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters p) { return true; }
}
