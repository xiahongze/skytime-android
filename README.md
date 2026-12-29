# Skytime for Android

[![CI](https://github.com/xiahongze/skytime-android/actions/workflows/ci.yml/badge.svg)](https://github.com/xiahongze/skytime-android/actions/workflows/ci.yml)

A resizable Android home screen widget with a live clock, today's date and current weather in Celsius. Choose a transparent layout for dark wallpaper or a blue card for better contrast. No ads or account required. Manual city search works without location permission.

| Tap | Opens |
| --- | --- |
| Clock | Your alarm app |
| Date | Your calendar |
| Weather | Your selected weather app, or Skytime settings if unavailable |

The widget gets its reading from [Open-Meteo](https://open-meteo.com/). Choosing an app changes the shortcut. For example, tapping the temperature can open the Bureau of Meteorology's BOM Weather app, which may show a different temperature or location. For official warnings use the Bureau directly.

## Install

1. On Android 8 or later, visit [Releases](https://github.com/xiahongze/skytime-android/releases). Expand **Assets** on the newest release, including prereleases, and download **Skytime.apk**. The ZIP and tar.gz files contain source code.
2. Open the APK. If Android asks, allow your browser or file manager to install unknown apps, then turn that permission off after installing. To update, install a newer signed APK over the old version.
3. Open **Skytime** from your app drawer. Choose an app, enter a city or suburb and tap **Find location and save**. Select the correct region. The picker lists only installed copies of BOM Weather, AccuWeather, The Weather Channel and Windy.com. Changes save immediately.
4. Scroll down and tap **Add Skytime · 4 × 2** or **Add Skytime Compact · 2 × 2** and confirm. These buttons appear on launchers that support pinning. Alternatively, long-press an empty home screen area and choose **Widgets → Skytime**.
5. Test all three shortcuts. To replace an existing Motorola widget, long-press the old widget and choose **Remove** once you're happy with Skytime.

To edit a widget, long-press it and choose the settings or edit action if offered by the launcher. You can also tap the gear at the top right of the transparent widget, the Open-Meteo line on the blue card, or open Skytime in the app drawer.

All instances share one location and app selection. The clock follows the phone's time zone and 12/24-hour setting. If the selected app disappears, tap the weather to return to setup.

## Widget stacks on Motorola

[Motorola requires the widgets in a stack to have the same grid size](https://help.motorola.com/hc/3687/17/global/en-gb/CGd0e407.html). On the moto g86 power 5G, hold the existing widget and drag it to **Edit stack** at the top right. Tap **Add more widgets** and search for **Skytime**. Expand the result to see the available sizes. Placing two widgets on top of each other can leave them overlapping. If the size differs, resize the existing widget first where supported. The launcher controls which entries are offered.

- **Skytime Clock & Weather** starts at 4 × 2 and supports transparent and blue card layouts.
- **Skytime Compact** starts at 2 × 2. It uses the transparent clock with a shorter weather line. Tap its gear to change settings.

If the picker still lists an older app name after an update, try the pin buttons in Skytime. Pinning creates a standalone widget. It cannot insert one into an existing stack.

## Weather and privacy

Choose **15 minutes**, **30 minutes** (default) or **1 hour** under **Refresh interval**. Android schedules a network job while you have widgets and can defer it to conserve battery. Your weather shortcut has no effect on the schedule. Refreshing more often may return the same model reading.

### Follow my location

Turn on **Follow my location** in Skytime. Allow approximate location first. On Android 11 and later, choose **Continue** and open **Permissions → Location → Allow all the time** in Android settings. Return to Skytime and verify the switch is on. Android 10 prompts separately for background access. Fixed city mode requires neither permission.

At each weather refresh, Skytime asks Android for a network location and sends coordinates rounded to two decimal places to Open-Meteo. It keeps no route history. The widget says **Current location**. If a fix fails, the last reading is marked as old. Turn the switch off to restore your saved city, or search for a new city. You can revoke location access in Android settings.

### Warnings

Skytime does not read system notifications. Its current forecast query does not include official warnings. Check [BOM Weather](https://www.bom.gov.au/) directly for alerts.

**Icons** use the current model weather code. For non-freezing drizzle codes 51 and 53 below 0.1 mm in the model interval, Skytime estimates sky conditions from cloud cover instead. This can miss real light drizzle. It does not infer heat warnings from temperature.

The transparent layout shows a weather icon with a gentle two-frame animation. The blue card includes the condition and local weather data time. A failed refresh keeps the last reading marked **Last known**. Tap **Refresh now** to refresh manually. Try a nearby town if your suburb is missing.

Search text goes to [Open-Meteo geocoding](https://open-meteo.com/en/docs/geocoding-api) (location data by GeoNames). Forecast requests send the selected coordinates to [Open-Meteo](https://open-meteo.com/en/docs). The picker checks only supported weather packages locally. Skytime does not read calendar entries, request GPS access or send the installed app list. The free endpoint is intended for noncommercial use. Review [provider terms](https://open-meteo.com/en/terms) before distribution.

## Develop

Use JDK 17, Android SDK Platform 36, Build Tools 36.0.0 and Platform Tools. Set `ANDROID_HOME` to the SDK directory or open the project in Android Studio and let it locate the SDK.

```sh
git clone https://github.com/xiahongze/skytime-android.git
cd skytime-android
./gradlew testDebugUnitTest lintDebug assembleDebug
adb devices
adb install -r build/outputs/apk/debug/Skytime-debug.apk
```

On Windows use `gradlew.bat`. For USB testing, enable developer options and USB debugging, unlock the device and accept its authorization prompt. Use a separate device or emulator for debug builds if you have a release installed. Android rejects updates signed with another key. Uninstalling clears settings and removes widgets.

The project uses Android framework views and Java. `Setup.java` handles preferences and location search. `Deck.java` fetches weather and builds the widget with RemoteViews. The two layouts are in `src/main/res/layout`. Test both layouts, app changes, resizing and an offline refresh on a device before release.

## Publish

CI tests, lints and uploads a debug APK on pushes and pull requests. Tagged builds require repository secrets `SIGN_KEY` (base64-encoded release keystore with alias `daydeck`) and `SIGN_PASSWORD` (same store and key password). Keep an offline backup of the key and password. Losing the key prevents in-place updates.

Increment `versionCode` and `versionName` in `build.gradle`, commit and push a matching tag such as `v0.1.0`. The release workflow checks the version and publishes **Skytime.apk** and **SHA256SUMS**. Versions starting with `v0.` are prereleases. Download both files into one directory and run `sha256sum -c SHA256SUMS` to check the download.

[MIT license](LICENSE) for the app source.
