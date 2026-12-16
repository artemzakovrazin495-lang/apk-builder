# Horic Store — Android Studio project

Horic Store is a native Android app-store client built with Kotlin and Jetpack Compose.

## Real catalog source
The initial integrated source is the public F-Droid repository index:
- Index: https://f-droid.org/repo/index-v1.json
- APK repository: https://f-droid.org/repo/
- Metadata and APK URLs are read from the live repository index; app names and download links are not fabricated.

APKMirror, APKPure and APKNet do not expose a generally available public catalog/download API for unrestricted third-party clients. This project therefore does not scrape their pages or invent download endpoints. They can be added later through an approved API or official deep links.

## Build
Open this folder in Android Studio (JDK 17), sync Gradle, then run `assembleDebug`.
The APK is at `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions is configured in `.github/workflows/build.yml`. Push to `main`/`master`, or use Actions → Build Horic Store APK → Run workflow. Download the artifact `HoricStore-debug-apk`.

## Current implementation
- Native Compose interface with Today / Games / Apps / Arcade / Search navigation.
- Live F-Droid catalog loading, filtering by name, package ID, developer and summary.
- App details, favorite toggle, live version and metadata.
- Real APK downloads through Android DownloadManager.
- System notification and download storage in Downloads/HoricStore.
- Android 8.0+ minimum.

## Important platform limitations
- Android intentionally requires user confirmation for APK installation. This app does not bypass that.
- The current download flow uses DownloadManager. It queues real downloads but does not yet include an in-app download history/progress/cancel screen.
- Single APK installation is not yet wired to an in-app PackageInstaller session. The downloaded APK can be opened from the system Downloads app and installed using Android's package installer.
- Split APK bundles (`.apks` / multiple split APKs) are not currently installed by this MVP.
- F-Droid catalog ratings/review counts and screenshots are not supplied consistently by its index; those fields are not fabricated.
- Room and WorkManager dependencies are included for the next persistence/background-sync iteration, but are not yet wired into the UI.
- This is a working starter implementation, not a claim that every feature in the long specification is complete.

## Package
`com.horic.store`
