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

    @Override public void onUpdate(Context c, AppWidgetManager manager, int[] ids) {
        render(c);
        PendingResult pending = goAsync();
        worker.execute(() -> {
            try { refresh(c); }
            finally { pending.finish(); }
        });
    }

    static void refresh(Context c) {
        SharedPreferences p = prefs(c);
        String coords = p.getString("coords", "");
        if (coords.isEmpty()) return;
        try {
            JSONObject now = fetch("https://api.open-meteo.com/v1/forecast?" + coords
                + "&current=temperature_2m,weather_code,is_day&timeformat=unixtime").getJSONObject("current");
            if (!coords.equals(p.getString("coords", ""))) return;
            p.edit().putString("temp", Math.round(now.getDouble("temperature_2m")) + "°C")
                .putInt("code", now.getInt("weather_code"))
                .putBoolean("day", now.getInt("is_day") == 1)
                .putString("condition", condition(now.getInt("weather_code")))
                .putLong("stamp", now.getLong("time") * 1000).putBoolean("failed", false).apply();
        } catch (Exception ex) {
            if (coords.equals(p.getString("coords", ""))) p.edit().putBoolean("failed", true).apply();
        }
        render(c);
    }

    static void link(Context c, RemoteViews views, int id, Intent intent) {
        views.setOnClickPendingIntent(id, PendingIntent.getActivity(c, id, intent,
            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
    }

    static void render(Context c) {
        SharedPreferences p = prefs(c);
        boolean card = p.getBoolean("card", false);
        RemoteViews v = new RemoteViews(c.getPackageName(), card ? R.layout.deck : R.layout.clear);
        long stamp = p.getLong("stamp", 0);
        boolean failed = p.getBoolean("failed", false);
        boolean stale = failed || System.currentTimeMillis() - stamp > 7200000;
        String place = p.getString("place", "Dayglance");
        String temp = p.getString("temp", "—");
        String detail = stamp == 0 ? (failed ? "Retry setup" :
            (p.contains("coords") ? "Updating…" : "Set up")) :
            (stale ? "Last known" : p.getString("condition", ""));
        if (card) {
            v.setTextViewText(R.id.place, place);
            v.setTextViewText(R.id.reading, temp);
            v.setTextViewText(R.id.detail, detail);
            v.setTextViewText(R.id.source, "Open-Meteo" + (stamp == 0 ? "" :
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
            String summary = (show ? "" : detail + "  ") + temp + " " + place;
            v.setTextViewText(R.id.summary, summary);
            v.setContentDescription(R.id.weather, detail + ", " + temp + ", " + place + ", Open-Meteo");
        }
        link(c, v, R.id.time, new Intent(AlarmClock.ACTION_SHOW_ALARMS));
        link(c, v, R.id.date, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR));
        String pkg = p.getString("app", "");
        Intent weather = stamp == 0 || pkg.isEmpty() ? null :
            c.getPackageManager().getLaunchIntentForPackage(pkg);
        if (weather == null) weather = new Intent(c, Setup.class);
        link(c, v, R.id.weather, weather);
        AppWidgetManager.getInstance(c).updateAppWidget(new ComponentName(c, Deck.class), v);
    }
}
