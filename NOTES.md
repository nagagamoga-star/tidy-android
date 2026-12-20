# Tidy notes

## Architecture

Tidy is a single-module Android app (Kotlin, Jetpack Compose, Material 3).

- `MainActivity` hosts the Compose UI and schedules the weekly reminder.
- `TidyViewModel` owns scan, duplicate, apps, and trash state.
- `Scanner` walks shared storage roots and never enters `Android/data`,
  `Android/obb`, or `.TidyTrash`.
- `DuplicateFinder` groups same-size files, hashes them, and verifies large
  files before reporting a group.
- `TrashStore` is the file-backed trash implementation. `TrashManager` is the
  Android facade that points it at `.TidyTrash` on shared storage.
- `AppStats` reads per-app sizes through `StorageStatsManager` after Usage
  access is granted.
- `ReminderWorker` runs weekly, purges expired trash, and notifies only when
  Downloads holds more than 500 MB of old files.

## Invariants

- **Offline only.** The manifest must never gain `INTERNET`. No analytics,
  accounts, or network calls.
- **Trash safety.** Cleaning moves files; it does not delete them. Metadata
  is written *before* the move. If metadata is missing, listing uses the
  current time rather than the file's old modified time, so a newly trashed
  file cannot be purged on the next scan. Files stay restorable for 30 days.
  Space is reclaimed only by expiry, Delete forever, or Empty trash now.
- **Duplicate verification.** Files larger than 50 MB are sampled at the
  start, middle, and end, then fully hashed before a group is shown. One-tap
  "Select extras" only sees verified copies.
- **Signing.** CI may use optional GitHub Actions secrets
  (`SIGNING_KEYSTORE_BASE64`, `SIGNING_KEYSTORE_PASSWORD`,
  `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`). If they are absent, the
  build uses the default debug keystore. Keystores and passwords are never
  committed.
- **SDK floor.** `minSdk` is 30 so `Environment.isExternalStorageManager()`
  is always available.

## Build and test

```bash
gradle wrapper --gradle-version 8.7
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

GitHub Actions uses the Android SDK already installed on `ubuntu-latest`
(`$ANDROID_HOME` / `sdkmanager`) and installs `platforms;android-35` plus
`build-tools;35.0.0`. CI does not request the removed legacy `tools` package.

Unit tests cover trash metadata order, fallback timestamps, restore, 30-day
expiry, empty trash, duplicate detection (including large-file verification),
and formatting/categorization.
