# Dayglance for Android

[![CI](https://github.com/xiahongze/dayglance-android/actions/workflows/ci.yml/badge.svg)](https://github.com/xiahongze/dayglance-android/actions/workflows/ci.yml)

A resizable Android home screen widget with a live clock, today's date and current weather in Celsius. Choose a transparent layout for dark wallpaper or a blue card for better contrast. No ads, account or location permission.

| Tap | Opens |
| --- | --- |
| Clock | Your alarm app |
| Date | Your calendar |
| Weather | BOM Weather if installed at first setup, or another launcher app you choose |

The widget gets its reading from [Open-Meteo](https://open-meteo.com/). Choosing an app changes the shortcut. For example, tapping the temperature can open the Bureau of Meteorology's BOM Weather app, which may show a different temperature or location. For official warnings use the Bureau directly.

## Install

1. On Android 8 or later, visit [Releases](https://github.com/xiahongze/dayglance-android/releases). Expand **Assets** on the newest release, including prereleases, and download **Dayglance.apk**. The ZIP and tar.gz files contain source code.
2. Open the APK. If Android asks, allow your browser or file manager to install unknown apps, then turn that permission off after installing. To update, install a newer signed APK over the old version.
3. Open **Dayglance** from your app drawer. Choose an app, enter a city or suburb and tap **Find location and save**. Select the correct region. Repeat this step to save a new app choice.
4. Tap **Add widget to home screen** and confirm, or long-press an empty home screen area and choose **Widgets → Dayglance**. Start at 4 × 2 cells. Long-press and drag the handles to make the clock larger.
5. Test all three shortcuts. To replace an existing Motorola widget, long-press the old widget and choose **Remove** once you're happy with Dayglance.

All instances share one location and app selection. The clock follows the phone's time zone and 12/24-hour setting. If the selected app disappears, tap the weather to return to setup.

## Weather and privacy

Android schedules a refresh roughly every 30 minutes and can defer it to conserve battery. The transparent layout shows a weather icon with a gentle two-frame animation. The blue card includes the condition and local weather data time. A failed refresh keeps the last reading marked **Last known**. Search and select the city again to refresh manually. Try a nearby town if your suburb is missing.

Search text goes to [Open-Meteo geocoding](https://open-meteo.com/en/docs/geocoding-api) (location data by GeoNames). Forecast requests send the selected coordinates to [Open-Meteo](https://open-meteo.com/en/docs). The app picker lists launcher apps locally. Dayglance does not read calendar entries, request GPS access or send the installed app list. The free endpoint is intended for noncommercial use. Review [provider terms](https://open-meteo.com/en/terms) before distribution.

## Develop

Use JDK 17, Android SDK Platform 36, Build Tools 36.0.0 and Platform Tools. Set `ANDROID_HOME` to the SDK directory or open the project in Android Studio and let it locate the SDK.

```sh
git clone https://github.com/xiahongze/dayglance-android.git
cd dayglance-android
./gradlew testDebugUnitTest lintDebug assembleDebug
adb devices
adb install -r build/outputs/apk/debug/Dayglance-debug.apk
```

On Windows use `gradlew.bat`. For USB testing, enable developer options and USB debugging, unlock the device and accept its authorization prompt. Use a separate device or emulator for debug builds if you have a release installed. Android rejects updates signed with another key. Uninstalling clears settings and removes widgets.

The project uses Android framework views and Java. `Setup.java` handles preferences and location search. `Deck.java` fetches weather and builds the widget with RemoteViews. The two layouts are in `src/main/res/layout`. Test both layouts, app changes, resizing and an offline refresh on a device before release.

## Publish

CI tests, lints and uploads a debug APK on pushes and pull requests. Tagged builds require repository secrets `SIGN_KEY` (base64-encoded release keystore with alias `daydeck`) and `SIGN_PASSWORD` (same store and key password). Keep an offline backup of the key and password. Losing the key prevents in-place updates.

Increment `versionCode` and `versionName` in `build.gradle`, commit and push a matching tag such as `v0.1.0`. The release workflow checks the version and publishes **Dayglance.apk** and **SHA256SUMS**. Versions starting with `v0.` are prereleases. Download both files into one directory and run `sha256sum -c SHA256SUMS` to check the download.

[MIT license](LICENSE) for the app source.
