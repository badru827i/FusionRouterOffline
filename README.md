# FUSION Router Offline

Android Kotlin application for a local-first router interface.

## Build
- Android Gradle Plugin: 8.7.3
- Kotlin: 2.0.21
- Gradle: 8.9
- JDK: 17
- Minimum Android: 8.0 (API 26)

Pushes to `main` run the Android GitHub Actions build. The debug APK is uploaded as a workflow artifact when the build succeeds.

## Project status
This is the initial buildable foundation. The app opens its bundled WebView interface and is configured for local-device HTTP integration. A successful CI build is not the same as device-level validation; install and runtime tests are still required.
