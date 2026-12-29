package io.github.salvagzpr.logos;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

/** Una vez al día, con el móvil cargando y sin usarse, pone los logos al día sin que haya que tocar nada. */
public class Nocturno extends JobService {
    static void programa(Context c) {
        JobScheduler j = c.getSystemService(JobScheduler.class);
        if (j.getPendingJob(1) != null) return;
        j.schedule(new JobInfo.Builder(1, new ComponentName(c, Nocturno.class))
                .setPeriodic(TimeUnit.DAYS.toMillis(1)).setRequiresDeviceIdle(true).setRequiresCharging(true)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED).setPersisted(true).build());
    }

    @Override
    public boolean onStartJob(JobParameters p) {
        new Thread(() -> {
            try {
                if (getPackageManager().canRequestPackageInstalls()) {
                    for (String cual : new String[] {Actualizador.AURICULARES, Actualizador.LOGOS}) {
                        if (Actualizador.instalada(this, cual) == 0) continue;
                        JSONObject v = Actualizador.nueva(this, cual);
                        if (v != null) Actualizador.instala(this, cual, v, null);
                    }
                }
            } catch (Exception e) {
                // sin red o sin cambios publicados: se intenta mañana
            }
            jobFinished(p, false);
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters p) { return false; }
}
