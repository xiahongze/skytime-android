package io.github.xiahongze.daydeck;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.provider.AlarmClock;
import android.widget.RemoteViews;
import org.json.JSONObject;
import java.net.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class Deck extends AppWidgetProvider {
    static final ExecutorService worker = Executors.newSingleThreadExecutor();

    static final List<String> APPS = Collections.unmodifiableList(Arrays.asList(
        "au.gov.bom.metview", "com.accuweather.android", "com.weather.Weather", "com.windyty.android"));

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("deck", Context.MODE_PRIVATE);
    }

    static JSONObject fetch(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(3000);
        conn.setReadTimeout(4000);
        try (Scanner scanner = new Scanner(conn.getInputStream(), "UTF-8")) {
            return new JSONObject(scanner.useDelimiter("\\A").next());
        } finally {
            conn.disconnect();
        }
    }

    static String condition(int code) {
        if (code == 0) return "Clear";
        if (code <= 2) return "Partly cloudy";
        if (code == 3) return "Overcast";
        if (code <= 48) return "Fog";
        if (code < 60) return "Drizzle";
        if (code < 70) return "Rain";
        if (code < 80 || code == 85 || code == 86) return "Snow";
        if (code < 90) return "Showers";
        return "Thunderstorm";
    }

    // Trace model drizzle can occur in nearly clear skies. Keep measurable rain,
    // freezing precipitation and thunderstorms intact.
    static int iconCode(int code, double mm, int clouds) {
        if ((code == 51 || code == 53) && mm >= 0 && mm < 0.1 && clouds >= 0) {
            return clouds <= 20 ? 0 : clouds <= 50 ? 1 : clouds <= 80 ? 2 : 3;
        }
        return code;
    }

    @Override public void onUpdate(Context c, AppWidgetManager manager, int[] ids) {
        render(c);
        UpdateJob.schedule(c);
        if (prefs(c).getBoolean("follow", false)) {
            UpdateJob.requestNow(c);
            return;
        }
        PendingResult pending = goAsync();
        worker.execute(() -> {
            try { refresh(c); }
            finally { pending.finish(); }
        });
    }

    static boolean hasWidgets(Context context) {
        AppWidgetManager widgets = AppWidgetManager.getInstance(context);
        return widgets.getAppWidgetIds(new ComponentName(context, Deck.class)).length > 0
            || widgets.getAppWidgetIds(new ComponentName(context, Compact.class)).length > 0;
    }

    @Override public void onDisabled(Context context) {
        if (hasWidgets(context)) return;
        context.getSystemService(android.app.job.JobScheduler.class).cancel(UpdateJob.ID);
        context.getSystemService(android.app.job.JobScheduler.class).cancel(UpdateJob.NOW);
    }

    static void refresh(Context c) {
        SharedPreferences p = prefs(c);
        boolean follow = p.getBoolean("follow", false);
        String coords = p.getString("coords", "");
        if (!follow && coords.isEmpty()) return;
        try {
            if (follow) coords = Position.coordinates(c);
            if (follow != p.getBoolean("follow", false) || (!follow && !coords.equals(p.getString("coords", "")))) return;
            JSONObject now = fetch("https://api.open-meteo.com/v1/forecast?" + coords
                + "&current=temperature_2m,weather_code,is_day,precipitation,cloud_cover&timeformat=unixtime").getJSONObject("current");
            if (follow != p.getBoolean("follow", false) || (!follow && !coords.equals(p.getString("coords", "")))) return;
            int code = iconCode(now.getInt("weather_code"), now.optDouble("precipitation", -1),
                now.optInt("cloud_cover", -1));
            p.edit().putString("temp", Math.round(now.getDouble("temperature_2m")) + "°C")
                .putInt("code", code)
                .putBoolean("day", now.getInt("is_day") == 1)
                .putString("condition", condition(code))
                .putLong("stamp", now.getLong("time") * 1000).putBoolean("failed", false).apply();
        } catch (Exception ex) {
            if (follow == p.getBoolean("follow", false)) p.edit().putBoolean("failed", true).apply();
        }
        render(c);
    }

    static void link(Context c, RemoteViews views, int id, Intent intent) {
        views.setOnClickPendingIntent(id, PendingIntent.getActivity(c, id, intent,
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
    }

    static void render(Context c) {
        SharedPreferences p = prefs(c);
        renderSize(c, p, Deck.class, p.getBoolean("card", false));
        renderSize(c, p, Compact.class, false);
    }

    private static void renderSize(Context c, SharedPreferences p, Class<?> type, boolean card) {
        ComponentName component = new ComponentName(c, type);
        AppWidgetManager widgets = AppWidgetManager.getInstance(c);
        if (widgets.getAppWidgetIds(component).length == 0) return;
        boolean compact = type == Compact.class;
        RemoteViews v = new RemoteViews(c.getPackageName(), card ? R.layout.deck : R.layout.clear);
        if (compact) {
            v.setTextViewTextSize(R.id.date, android.util.TypedValue.COMPLEX_UNIT_SP, 13);
            v.setTextViewTextSize(R.id.summary, android.util.TypedValue.COMPLEX_UNIT_SP, 14);
        }
        long stamp = p.getLong("stamp", 0);
        boolean failed = p.getBoolean("failed", false);
        boolean stale = failed || System.currentTimeMillis() - stamp > 7200000;
        boolean follow = p.getBoolean("follow", false);
        String place = follow ? (stale && failed ? "Previous location" : "Current location")
            : p.getString("place", "Skytime");
        String temp = p.getString("temp", "—");
        String detail = stamp == 0 ? (failed ? "Retry setup" :
            (follow || p.contains("coords") ? "Updating…" : "Set up")) :
            (stale ? "Last known" : p.getString("condition", ""));
        if (card) {
            v.setTextViewText(R.id.place, place);
            v.setTextViewText(R.id.reading, temp);
            v.setTextViewText(R.id.detail, detail);
            v.setTextViewText(R.id.source, "⚙︎ Open-Meteo" + (stamp == 0 ? "" :
                " · " + android.text.format.DateFormat.format("HH:mm", stamp)));
        } else {
            int code = p.getInt("code", -1);
            boolean day = p.getBoolean("day", true);
            boolean show = stamp != 0 && code >= 0 && !stale;
            v.setViewVisibility(R.id.symbol, show ? android.view.View.VISIBLE : android.view.View.GONE);
            if (show) {
                v.setImageViewBitmap(R.id.first, Sky.frame(code, day, 0));
                v.setImageViewBitmap(R.id.second, Sky.frame(code, day, 1));
            }
            String summary = (show ? "" : detail + "  ") + temp + (compact ? "" : " " + place);
            v.setTextViewText(R.id.summary, summary);
            v.setContentDescription(R.id.weather, detail + ", " + temp + ", " + place + ", Open-Meteo");
        }
        link(c, v, R.id.time, new Intent(AlarmClock.ACTION_SHOW_ALARMS));
        link(c, v, R.id.date, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR));
        link(c, v, card ? R.id.source : R.id.settings, new Intent(c, Setup.class));
        String pkg = p.getString("app", APPS.get(0));
        Intent weather = stamp == 0 || !APPS.contains(pkg) ? null :
            c.getPackageManager().getLaunchIntentForPackage(pkg);
        if (weather == null) weather = new Intent(c, Setup.class);
        link(c, v, R.id.weather, weather);
        widgets.updateAppWidget(component, v);
    }
}
