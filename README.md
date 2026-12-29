# Skytime for Android

[![CI](https://github.com/xiahongze/skytime-android/actions/workflows/ci.yml/badge.svg)](https://github.com/xiahongze/skytime-android/actions/workflows/ci.yml)

A resizable Android home screen widget with a live clock, today's date and current weather in Celsius. Choose a transparent layout for dark wallpaper or a blue card for better contrast. No ads or account required. Manual city search works without location permission.

| Tap | Opens |
| --- | --- |
| Clock | Your alarm app |
| Date | Your calendar |
| Weather | BOM Weather if installed at first setup, or another launcher app you choose |

The widget gets its reading from [Open-Meteo](https://open-meteo.com/). Choosing an app changes the shortcut. For example, tapping the temperature can open the Bureau of Meteorology's BOM Weather app, which may show a different temperature or location. For official warnings use the Bureau directly.

## Install

1. On Android 8 or later, visit [Releases](https://github.com/xiahongze/skytime-android/releases). Expand **Assets** on the newest release, including prereleases, and download **Skytime.apk**. The ZIP and tar.gz files contain source code.
2. Open the APK. If Android asks, allow your browser or file manager to install unknown apps, then turn that permission off after installing. To update, install a newer signed APK over the old version.
3. Open **Skytime** from your app drawer. Choose an app, enter a city or suburb and tap **Find location and save**. Select the correct region. Use **Save app and refresh now** to change the shortcut later.
4. Tap **Add widget to home screen** and confirm, or long-press an empty home screen area and choose **Widgets → Skytime**. Start at 4 × 2 cells. Long-press and drag the handles to make the clock larger.
5. Test all three shortcuts. To replace an existing Motorola widget, long-press the old widget and choose **Remove** once you're happy with Skytime.

All instances share one location and app selection. The clock follows the phone's time zone and 12/24-hour setting. If the selected app disappears, tap the weather to return to setup.

## Weather and privacy

Choose **15 minutes**, **30 minutes** (default) or **1 hour** under **Refresh interval**. Android schedules a network job while you have widgets and can defer it to conserve battery. Your weather shortcut has no effect on the schedule. Refreshing more often may return the same model reading.

**Use current location once** requests approximate location while Skytime is open. It saves rounded coordinates in place of the manual city. Tap again after moving or choose a city to replace them. There is no background tracking.

**BOM notifications** are optional. Enable warnings in BOM Weather, then open **Manage notification access** in Skytime and allow access only if comfortable. Android grants access across apps. Skytime filters by the BOM package before reading titles and keeps the latest title and count in memory. Dismissing the notification removes it from the widget. Tap the banner to open BOM. Revoke access in Android settings to stop sharing. On sideloaded builds Android may restrict this permission.

This mirrors active BOM notifications, including routine notices, for the locations configured in BOM. It cannot list all warnings for the widget coordinates. A missing banner does not mean conditions are safe. Check [official warnings](https://www.bom.gov.au/) directly.

**Icons** use the current model weather code. For non-freezing drizzle codes 51 and 53 below 0.1 mm in the model interval, Skytime estimates sky conditions from cloud cover instead. This can miss real light drizzle. It does not infer heat warnings from temperature.

 The transparent layout shows a weather icon with a gentle two-frame animation. The blue card includes the condition and local weather data time. A failed refresh keeps the last reading marked **Last known**. Tap **Save app and refresh now** to refresh manually. Try a nearby town if your suburb is missing.

Search text goes to [Open-Meteo geocoding](https://open-meteo.com/en/docs/geocoding-api) (location data by GeoNames). Forecast requests send the selected coordinates to [Open-Meteo](https://open-meteo.com/en/docs). The app picker lists launcher apps locally. Skytime does not read calendar entries, request GPS access or send the installed app list. The free endpoint is intended for noncommercial use. Review [provider terms](https://open-meteo.com/en/terms) before distribution.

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
