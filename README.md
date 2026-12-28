# Birthday Reminder (Android)

A modern **Kotlin + Jetpack Compose + Material 3** Android app to save and remind **birthdays**, **anniversaries**, and **special dates** — built automatically via **GitHub Actions**.

## Features
- **Event Types:** Birthdays, Anniversaries, and Special Dates (color-coded badges & icons).
- **Mandatory & Optional Fields:**
  - **Required:** Event type, Name/Title, **Day & Month** (supports Feb 29).
  - **Optional:** **Year** (auto-calculates age / anniversary number), **Age / Anniversary #** toggle & optional manual number, **Notes**, and custom reminder time & offsets (*On the day*, *1 day before*, *3 days before*, *1 week before*).
- **Month View & Week View:** Switch easily between a monthly calendar grid with event dots and a 7-day timeline view, plus an **Upcoming** tab with search and filters.
- **Default Calendar App Integration:** One-tap **Add to Calendar** opens your device's default calendar app pre-filled with a yearly recurring all-day event (`RRULE:FREQ=YEARLY`) — **zero calendar permissions required**.
- **Google Drive / Cloud JSON Backup:**
  - Export all dates to a portable, versioned `.json` file via Android's **Storage Access Framework** (save straight into your Google Drive folder) or **Share Sheet**.
  - Import JSON backups with **Merge** or **Replace All** options.
- **7-Day Backup Reminder:**
  - Adding a new entry automatically activates a gentle daily backup reminder **only for 7 days**.
  - Stops immediately once you export/complete a backup, or automatically after day 7.
  - Displays a dismissible in-app banner showing how many days remain in the reminder window.

## Tech Stack
- **UI:** Jetpack Compose, Material 3 (Dynamic Color, Light/Dark mode)
- **Storage:** Room (SQLite) + Jetpack DataStore Preferences
- **Reminders:** `AlarmManager` + `WorkManager` + `BOOT_COMPLETED` receiver
- **JSON:** `kotlinx.serialization`
- **Build:** Gradle 8.9, AGP 8.7.3, Kotlin 2.0.21, Min SDK 26 (Android 8.0), Target SDK 35 (Android 15)

## GitHub Actions Build Pipeline
Every push to `main` (and pull requests) runs `.github/workflows/android-build.yml`:
1. Runs unit tests (`./gradlew testDebugUnitTest`)
2. Builds the Debug APK (`./gradlew assembleDebug`)
3. Uploads `birthday-reminder-debug-apk` as a downloadable artifact in the **Actions** tab
4. Pushing a tag like `v1.0.0` automatically creates a **GitHub Release** with the APK attached

## Local Build
```bash
./gradlew testDebugUnitTest assembleDebug
```
The compiled APK will be at `app/build/outputs/apk/debug/app-debug.apk`.
