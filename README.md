<picture><img src=".github/cover.svg" width="100%" alt="Grama Waste Tracker"></picture>

**Grama Waste Tracker** is an Android app for coordinating village waste collection. Residents can follow a collection vehicle on a map and report a dumping site. Drivers share location updates, and administrators review outstanding reports.

[Android module](app/) · [Screens and navigation](app/src/main/java/com/gramawaste/tracker/ui/) · [Data repositories](app/src/main/java/com/gramawaste/tracker/data/repository/) · [Build configuration](app/build.gradle.kts)

## Workflows

| User | Main actions |
| --- | --- |
| Resident | Set a home location, view the vehicle on Google Maps, submit a photo report and check waste categories. |
| Driver | Start sharing vehicle coordinates and mark the vehicle offline at the end of collection. |
| Administrator | Filter reports by status and mark resolved sites. |

The Compose interface includes English and Kannada resources. The waste guide maps ML Kit image labels to suggested categories.

## Development setup

1. Open the root folder in Android Studio. Use JDK 17, Android SDK 35 and a Google Play services device or emulator running Android 7.0 or later (API 24+).
2. Register `com.gramawaste.tracker` in a Firebase project you control. Supply its own `app/google-services.json` in your local checkout. Enable email/password authentication and configure Firestore, Realtime Database and Storage for test data.
3. Set the Maps SDK for Android key in the `com.google.android.geo.API_KEY` metadata in [AndroidManifest.xml](app/src/main/AndroidManifest.xml). Use a development key restricted to the intended Android application. Keep local configuration out of commits.
4. Sync Gradle. On Windows, use the included wrapper from PowerShell.

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:lintDebug
```

The repository includes the Windows launcher. On other platforms, use Android Studio’s Gradle integration.

## Data flow

- [Authentication](app/src/main/java/com/gramawaste/tracker/data/repository/AuthRepository.kt) connects Firebase Auth identities to profiles in the Firestore `users` collection.
- [Vehicle tracking](app/src/main/java/com/gramawaste/tracker/data/repository/TractorRepository.kt) streams coordinates from the Realtime Database `tractor_location` path.
- [Reports](app/src/main/java/com/gramawaste/tracker/data/repository/BlackspotRepository.kt) use Firestore `blackspots` records and Storage for images.
- [Background services](app/src/main/java/com/gramawaste/tracker/service/) handle location work and messaging.

## Verify a local build

Use separate test accounts and simulated locations. Confirm that the resident map updates when a driver shares a new position. Submit a test report, resolve it as an administrator and check the updated status. Repeat with location permission denied.

Before a field trial, verify backend access rules for each role, the handling of background location and how reported photos are retained.
