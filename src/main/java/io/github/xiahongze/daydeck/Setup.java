package io.github.xiahongze.daydeck;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;

public class Setup extends Activity {
    LinearLayout panel;
    EditText city;
    Spinner apps;
    CheckBox card;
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
        label("Dayglance", 34);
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
        List<ResolveInfo> choices = pm.queryIntentActivities(
            new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        choices.sort(new ResolveInfo.DisplayNameComparator(pm));
        List<String> names = new ArrayList<>();
        packages.add("");
        names.add("Dayglance settings");
        int selected = 0;
        for (ResolveInfo item : choices) {
            String pkg = item.activityInfo.packageName;
            if (packages.contains(pkg) || pkg.equals(getPackageName())) continue;
            String name = item.loadLabel(pm).toString();
            if (pkg.equals(prefs.getString("app", null)) ||
                (!prefs.contains("app") && pkg.equals("au.gov.bom.metview"))) selected = names.size();
            names.add(name);
            packages.add(pkg);
        }
        apps.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));
        apps.setSelection(selected);
        panel.addView(apps);
        label("Weather location", 19);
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
        if (manager.isRequestPinAppWidgetSupported()) {
            Button pin = new Button(this);
            pin.setText("Add widget to home screen");
            pin.setOnClickListener(v -> manager.requestPinAppWidget(new ComponentName(this, Deck.class), null, null));
            panel.addView(pin);
        }
        label("Open-Meteo receives your search and selected coordinates. Its readings may differ from your weather app. Location search uses GeoNames.", 14)
            .setOnClickListener(v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://open-meteo.com/"))));
        search.setOnClickListener(v -> find(city.getText().toString().trim()));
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
        String app = packages.get(apps.getSelectedItemPosition());
        String coords = "latitude=" + place.optDouble("latitude") + "&longitude=" + place.optDouble("longitude");
        search.setEnabled(false);
        status.setText("Getting weather…");
        Deck.worker.execute(() -> {
            SharedPreferences p = Deck.prefs(this);
            SharedPreferences.Editor edit = p.edit();
            if (!coords.equals(p.getString("coords", ""))) edit.remove("stamp").remove("temp").remove("condition");
            edit.putString("coords", coords).putString("place", place.optString("name")).putString("app", app).apply();
            Deck.refresh(this);
            message(p.getBoolean("failed", false) ? "Saved. Weather unavailable. Try again later." :
                "Saved · " + p.getString("temp", "") + " " + p.getString("condition", "")
                + "\nLong-press your home screen and select Widgets → Dayglance.");
        });
    }
}
