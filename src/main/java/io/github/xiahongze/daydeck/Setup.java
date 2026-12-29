package io.github.xiahongze.daydeck;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.appwidget.AppWidgetManager;
import android.os.*;
import android.provider.Settings;

import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;

public class Setup extends Activity {
    LinearLayout panel;
    EditText city;
    Spinner apps;
    CheckBox card, follow;
    boolean waitingForPermission;
    int widgetId;
    Button search;
    TextView status;
    List<String> packages = new ArrayList<>();

    TextView label(String text, int size) {
        TextView view = new TextView(this);
        view.setTextSize(size);
        view.setText(text);
        view.setPadding(0, 28, 0, 14);
        panel.addView(view);
        return view;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundResource(R.drawable.card);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        panel.setPadding(pad, pad, pad, pad);
        scroll.addView(panel);
        scroll.setFillViewport(true);
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(0, insets.getSystemWindowInsetTop(), 0, insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(scroll);
        SharedPreferences prefs = Deck.prefs(this);
        widgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0);
        if (widgetId != 0) {
            setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId));
            UpdateJob.schedule(this);
            Deck.render(this);
            Button done = new Button(this);
            done.setText("Done");
            done.setOnClickListener(v -> finish());
            panel.addView(done);
        }
        label("Skytime", 34);
        label("Tap the time for alarms, the date for your calendar and the temperature for your chosen app.", 16);
        card = new CheckBox(this);
        card.setText("Use blue card instead of transparent layout");
        card.setChecked(prefs.getBoolean("card", false));
        card.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit().putBoolean("card", checked).apply();
            Deck.render(this);
        });
        panel.addView(card);
        label("Weather app", 19);
        apps = new Spinner(this);
        PackageManager pm = getPackageManager();
        List<String> names = new ArrayList<>();
        int selected = 0;
        for (String pkg : Deck.APPS) {
            Intent launch = pm.getLaunchIntentForPackage(pkg);
            if (launch == null) continue;
            ResolveInfo info = pm.resolveActivity(launch, 0);
            if (info == null) continue;
            if (pkg.equals(prefs.getString("app", ""))) selected = names.size();
            names.add(info.loadLabel(pm).toString());
            packages.add(pkg);
        }
        if (names.isEmpty()) {
            names.add("No supported weather app installed");
            packages.add("");
            apps.setEnabled(false);
        }
        apps.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));
        apps.setSelection(selected);
        panel.addView(apps);
        apps.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(AdapterView<?> parent) {}
            public void onItemSelected(AdapterView<?> parent, View view, int index, long id) {
                prefs.edit().putString("app", packages.get(index)).apply();
                Deck.render(Setup.this);
            }
        });
        label("Refresh interval", 19);
        Spinner interval = new Spinner(this);
        int[] minutes = {15, 30, 60};
        interval.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
            new String[]{"15 minutes", "30 minutes", "1 hour"}));
        int current = prefs.getInt("minutes", 30);
        interval.setSelection(current == 15 ? 0 : current == 60 ? 2 : 1);
        interval.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(AdapterView<?> parent) {}
            public void onItemSelected(AdapterView<?> parent, View view, int index, long id) {
                prefs.edit().putInt("minutes", minutes[index]).apply();
                UpdateJob.schedule(Setup.this);
            }
        });
        panel.addView(interval);
        label("Android may delay updates to conserve battery.", 14);
        Button refresh = new Button(this);
        refresh.setText("Refresh now");
        refresh.setOnClickListener(v -> refreshWeather());
        panel.addView(refresh);
        label("Weather location", 19);
        follow = new CheckBox(this);
        follow.setText("Follow my location");
        follow.setChecked(prefs.getBoolean("follow", false));
        follow.setOnClickListener(v -> {
            if (!follow.isChecked()) {
                setFollow(false);
            } else {
                follow.setChecked(false);
                enableFollow();
            }
        });
        panel.addView(follow);
        label("Checks approximate location at each refresh, even when Skytime is closed. Sends rounded coordinates to Open-Meteo. Turn off to restore your saved city, or choose a new city below.", 14);
        city = new EditText(this);
        city.setSingleLine();
        city.setHint("City or suburb");
        city.setText(prefs.getString("place", ""));
        panel.addView(city);
        search = new Button(this);
        search.setText("Find location and save");
        panel.addView(search);
        status = label("", 16);
        android.appwidget.AppWidgetManager manager = android.appwidget.AppWidgetManager.getInstance(this);
        if (widgetId == 0 && manager.isRequestPinAppWidgetSupported()) {
            Button pin = new Button(this);
            pin.setText("Add Skytime · 4 × 2");
            pin.setOnClickListener(v -> manager.requestPinAppWidget(new ComponentName(this, Deck.class), null, null));
            panel.addView(pin);
            Button compact = new Button(this);
            compact.setText("Add Skytime Compact · 2 × 2");
            compact.setOnClickListener(v -> manager.requestPinAppWidget(new ComponentName(this, Compact.class), null, null));
            panel.addView(compact);
        }
        label("Open-Meteo receives your search and selected coordinates. Its readings may differ from your weather app. Location search uses GeoNames.", 14)
            .setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://open-meteo.com/"))));
        search.setOnClickListener(v -> find(city.getText().toString().trim()));
    }

    void refreshWeather() {
        SharedPreferences prefs = Deck.prefs(this);
        if (!prefs.getBoolean("follow", false) && !prefs.contains("coords")) {
            message("Choose a city or enable Follow my location.");
            return;
        }
        status.setText("Refreshing…");
        Deck.worker.execute(() -> {
            Deck.refresh(this);
            boolean local = prefs.getBoolean("follow", false);
            if (prefs.getBoolean("failed", false)) {
                message(local ? "Refresh failed. Check location services, background permission and internet."
                    : "Refresh failed. Check your internet connection.");
                return;
            }
            message((local ? "Current location" : prefs.getString("place", "")) +
                " · " + prefs.getString("temp", "") + " · " + prefs.getString("condition", "") +
                " · " + android.text.format.DateFormat.format("HH:mm", prefs.getLong("stamp", 0)));
        });
    }

    void setFollow(boolean enabled) {
        follow.setChecked(enabled);
        Deck.prefs(this).edit().putBoolean("follow", enabled).remove("stamp").remove("temp")
            .remove("condition").remove("failed").apply();
        Deck.render(this);
        refreshWeather();
    }

    void enableFollow() {
        if (Position.allowed(this)) { setFollow(true); return; }
        if (checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION}, 10);
            return;
        }
        new AlertDialog.Builder(this).setTitle("Allow background location?")
            .setMessage("Skytime needs approximate location when the widget refreshes in the background. Choose Permissions → Location → Allow all the time. You can keep a fixed city instead.")
            .setNegativeButton("Keep fixed city", null)
            .setPositiveButton("Continue", (dialog, which) -> {
                if (Build.VERSION.SDK_INT == 29) {
                    requestPermissions(new String[]{android.Manifest.permission.ACCESS_BACKGROUND_LOCATION}, 11);
                } else {
                    waitingForPermission = true;
                    startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName())));
                }
            }).show();
    }

    @Override protected void onResume() {
        super.onResume();
        if (waitingForPermission) {
            waitingForPermission = false;
            if (Position.allowed(this)) setFollow(true);
            else message("Background permission missing. Kept your saved city.");
        } else if (follow.isChecked() && !Position.allowed(this)) {
            setFollow(false);
            message("Location permission removed. Follow mode is off.");
        }
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) enableFollow();
        else message("Permission declined. Kept your saved city.");
    }

    void find(String query) {
        if (query.length() < 2) { status.setText("Enter at least two letters."); return; }
        search.setEnabled(false);
        status.setText("Searching…");
        Deck.worker.execute(() -> {
            try {
                JSONArray results = Deck.fetch("https://geocoding-api.open-meteo.com/v1/search?count=10&name="
                    + Uri.encode(query)).optJSONArray("results");
                if (results == null || results.length() == 0) { message("No match. Try a nearby city."); return; }
                String[] labels = new String[results.length()];
                for (int i = 0; i < labels.length; i++) {
                    JSONObject r = results.getJSONObject(i);
                    labels[i] = r.getString("name") + ", " + r.optString("admin1") + " · " + r.optString("country");
                }
                runOnUiThread(() -> {
                    if (isDestroyed() || isFinishing()) return;
                    search.setEnabled(true);
                    status.setText("");
                    new AlertDialog.Builder(this).setTitle("Choose location").setItems(labels,
                        (dialog, i) -> save(results.optJSONObject(i))).show();
                });
            } catch (Exception ex) { message("Search failed. Check your connection and retry."); }
        });
    }

    void message(String text) {
        runOnUiThread(() -> {
            status.setText(text);
            search.setEnabled(true);
        });
    }

    void save(JSONObject place) {
        String coords = "latitude=" + place.optDouble("latitude") + "&longitude=" + place.optDouble("longitude");
        city.setText(place.optString("name"));
        Deck.prefs(this).edit().putString("coords", coords).putString("place", place.optString("name")).apply();
        setFollow(false);
    }
}
