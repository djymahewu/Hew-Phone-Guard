# HEW PHONE GUARD

An Android device-health dashboard built with Kotlin and Jetpack Compose.

## Included in this milestone
- Battery percentage, charging state, and battery temperature (when exposed by the device)
- Available internal storage and available RAM snapshots
- Opt-in periodic health checks using Android WorkManager
- Notifications for low battery, elevated battery temperature, low storage, Android low-memory warnings, and a sharp battery-level drop between checks
- Enable and stop controls in the app
- GitHub Actions workflow that builds a debug APK and uploads it as a workflow artifact

## How monitoring works
Tap **ENABLE HEALTH ALERTS** in the app. Android schedules checks with a minimum periodic interval of 15 minutes. The system may delay work due to battery optimization, Doze, device vendor restrictions, or power state. Grant notification permission when Android asks. Tap **STOP HEALTH ALERTS** to cancel scheduled checks.

Battery-drain detection compares the battery level between two samples; it is an estimate, not a laboratory battery test. Thresholds are basic warnings, not medical-grade or hardware diagnostics.

## Build
Open the repository in Android Studio with JDK 17 and Android SDK 35, then run the `app` configuration. Alternatively, the **Android APK** GitHub Actions workflow runs `gradle assembleDebug` and uploads `app-debug.apk` as an artifact when successful.

## Platform limits
An ordinary Android app cannot prevent hardware failures or unexpected shutdowns, force-stop other apps, or reliably inspect every third-party app crash. This project reports signals exposed by Android and offers practical warnings; it does not promise to repair hardware or guarantee prevention of shutdowns.

## Requirements
- Android 10 (API 29) or newer
- JDK 17
- Android SDK 35
