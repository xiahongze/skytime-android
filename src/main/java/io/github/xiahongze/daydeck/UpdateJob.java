package io.github.xiahongze.daydeck;

import android.app.job.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
import java.util.concurrent.Future;

public class UpdateJob extends JobService {
    static final int ID = 820;
    static final int NOW = 821;
    private final java.util.Map<Integer, Future<?>> running = new java.util.concurrent.ConcurrentHashMap<>();

    static void requestNow(Context c) {
        c.getSystemService(JobScheduler.class).schedule(new JobInfo.Builder(NOW,
            new ComponentName(c, UpdateJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build());
    }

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
        running.put(params.getJobId(), Deck.worker.submit(() -> {
            try { Deck.refresh(this); }
            finally { new android.os.Handler(getMainLooper()).post(() -> { if (running.remove(params.getJobId()) != null) jobFinished(params, false); }); }
        }));
        return true;
    }

    @Override public boolean onStopJob(JobParameters params) {
        Future<?> task = running.remove(params.getJobId());
        if (task != null) task.cancel(true);
        return true;
    }
}
