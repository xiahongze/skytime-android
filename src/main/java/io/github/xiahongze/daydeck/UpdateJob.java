package io.github.xiahongze.daydeck;

import android.app.job.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
import java.util.concurrent.Future;

public class UpdateJob extends JobService {
    static final int ID = 820;
    private Future<?> running;

    static void schedule(Context context) {
        if (AppWidgetManager.getInstance(context).getAppWidgetIds(
                new ComponentName(context, Deck.class)).length == 0) return;
        JobScheduler jobs = context.getSystemService(JobScheduler.class);
        long interval = Deck.prefs(context).getInt("minutes", 30) * 60000L;
        JobInfo existing = jobs.getPendingJob(ID);
        if (existing != null && existing.getIntervalMillis() == interval) return;
        jobs.schedule(new JobInfo.Builder(ID, new ComponentName(context, UpdateJob.class))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(interval).setPersisted(true).build());
    }

    @Override public boolean onStartJob(JobParameters params) {
        running = Deck.worker.submit(() -> {
            try { Deck.refresh(this); }
            finally { jobFinished(params, false); }
        });
        return true;
    }

    @Override public boolean onStopJob(JobParameters params) {
        if (running != null) running.cancel(true);
        return true;
    }
}
