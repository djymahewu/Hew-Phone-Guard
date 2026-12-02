# HEW PHONE GUARD

Android phone health monitor built with Kotlin and Jetpack Compose.

## First milestone
- Dashboard foundation
- Battery percentage and charging-state observation
- Battery temperature when Android exposes it
- Monitoring status and clear diagnostic limitations

## Requirements
- Android Studio (current stable)
- JDK 17
- Android SDK 35

## Build
Open this repository in Android Studio and run the `app` configuration.

## Platform limits
Android does not allow ordinary apps to prevent hardware failures, force-stop other apps, or continuously inspect every app crash. Background execution is governed by Android power-management rules. This app reports observable signals and guides the user; it does not promise to repair hardware or guarantee prevention of shutdowns.
