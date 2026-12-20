# Tidy

A simple, offline Android app for finding big, old and duplicate files and
clearing them out safely — built for a Nothing Phone 3a, works on Android 10+.

## What it does

- **Home** — device used/free space and a breakdown by category
  (photos, videos, APKs, documents, audio, archives, other).
- **Largest files** — the top 300 files by size across Downloads, DCIM,
  Pictures, Movies, Music, Documents and `Android/media` (including WhatsApp).
- **Old files** — not touched in 30 / 90 / 180 days (adjustable).
- **Downloads** — grouped by type (APKs, videos, zips, images, …).
- **Duplicates** — same size *and* same content (MD5; large files hash the
  first/last 1 MB). One tap selects every extra copy, keeping the first.
- **Apps** — apps ranked by cache size, with total/data sizes. Tap any app to
  open its system storage page. Includes a Call of Duty: Mobile card when
  CODM is installed.
- **Trash** — cleaned files are *moved to trash, never deleted outright*.
  They are kept for 30 days, can be restored to their original folder, and
  are only removed automatically after 30 days (or when you explicitly
  choose "Delete forever").
- **Weekly reminder** — once a week Tidy checks Downloads for old files and
  notifies you only if there's over 500 MB worth tidying. Toggle in Settings.
  Android doesn't allow continuous storage monitoring, so this replaces it.

Nothing is ever auto-deleted. Every clean-up is: tick files → confirm →
move to trash.

## Permissions, explained

| Permission | Why | How it's granted |
|---|---|---|
| All files access (`MANAGE_EXTERNAL_STORAGE`) | Scan Downloads, DCIM, Documents, WhatsApp media etc. | System Settings, guided from inside the app |
| Usage access (`PACKAGE_USAGE_STATS`) | Read each app's storage/cache size for the Apps screen | System Settings, guided from inside the app |
| Notifications (`POST_NOTIFICATIONS`) | The weekly old-files reminder | Normal runtime prompt |

Tidy has **no internet permission**. It cannot send your files or file names
anywhere; everything happens on the phone.

## The CODM / Android/data limitation

Since Android 11, every app is blocked from reading other apps' folders in
`Android/data` and `Android/obb`. No legitimate app can get around that —
including this one. So Tidy **cannot** list or delete individual CODM game
files (maps, resources). What it can do:

- show CODM's total app / data / cache size, and
- link straight to CODM's system storage page (clear cache there).

To remove CODM maps you don't play, use CODM's own in-game resource manager.
The same applies to every other game/app: sizes are visible, files are not.
(`Android/media`, where WhatsApp keeps its media, *is* readable and is scanned.)

## Installing the APK

The APK is built by GitHub Actions (`.github/workflows/build.yml`):

1. **From a release (easiest):** open the repo's **Releases** page, download
   `tidy-debug.apk` from the latest release, open it on the phone and allow
   "install unknown apps" for your browser/file manager when prompted.
2. **From a build artifact:** open the repo's **Actions** tab → latest
   "Build Tidy APK" run → download the `tidy-debug-apk` artifact (a zip
   containing the APK), unzip and install.

It's a debug-signed APK, which is fine for personal sideloading. Because it's
signed with the same debug key on every CI build, updates install over the
top without uninstalling. If Android ever refuses an update due to a
signature mismatch, uninstall the old copy first (your trash folder
`.TidyTrash` on shared storage is not touched by uninstalling).

To publish a new release: push a tag like `v1.0.0` — Actions builds the APK
and attaches it to a GitHub Release automatically.

## Building locally (optional)

Needs JDK 17 and the Android SDK (platform 35). The repo ships without the
Gradle wrapper jar; generate it once, then build:

```bash
gradle wrapper --gradle-version 8.7
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## Tech

Kotlin, Jetpack Compose (Material 3), single module, minSdk 29, targetSdk 35.
WorkManager for the weekly reminder. No network, no analytics, no accounts.
