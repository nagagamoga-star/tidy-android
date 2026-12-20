# Tidy

A simple, offline Android app for finding big, old and duplicate files and
clearing them out safely — built for a Nothing Phone 3a, works on Android 11+.

## What it does

- **Home** — device used/free space, a breakdown by category
  (photos, videos, APKs, documents, audio, archives, other), how much space
  Trash is currently holding, and shortcuts into the clean-up screens.
  A scan can be cancelled at any time.
- **Files** — largest files, old files (30 / 90 / 180 days), Downloads by
  type, duplicates, largest folders, and clutter.
- **Folders** — scanned folders ranked by total size, with file counts.
  Tap a folder to review and select the files inside it.
- **Clutter** — zero-byte files, leftover `.tmp` / `.temp` / `.log` / `.bak`
  files, `.apk` installers, and truly empty folders. Files move to Trash.
  Empty folders are removed only after you confirm, and only if they are
  still empty at that moment.
- **Duplicates** — same size *and* same content. Files up to 50 MB are hashed
  in full. Larger files are fingerprinted from the first, middle, and last
  1 MB, then verified with a full hash before they are listed. One tap
  selects every extra copy, keeping the first. Search can be cancelled.
- **Preview** — photo and video rows show thumbnails. Tap **Open** to view a
  file in the phone's own viewer. Checkboxes still select files for Trash.
- **Apps** — apps ranked by cache size, with total/data sizes. Tap any app to
  open its system storage page. Includes a Call of Duty: Mobile card when
  CODM is installed.
- **Trash** — cleaned files are *moved to trash, never deleted outright*.
  They are kept for 30 days and can be restored to their original folder.
  **Moving files to Trash does not free space.** Space is reclaimed only
  when you empty Trash, delete a file forever, or a file expires after
  30 days. The Trash screen shows how much space is reclaimable and has a
  confirmed **Empty trash now** action.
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

On Android 11+, the manifest declares `<queries>` for launcher apps,
Call of Duty: Mobile, and system viewers so those packages are visible.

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

Tidy never enters `.TidyTrash`, `Android/data`, or `Android/obb`.

## Installing the APK

The APK is built by GitHub Actions (`.github/workflows/build.yml`):

1. **From a release (easiest):** open the repo's **Releases** page, download
   `tidy-debug.apk` from the latest release, open it on the phone and allow
   "install unknown apps" for your browser/file manager when prompted.
2. **From a build artifact:** open the repo's **Actions** tab → latest
   "Build Tidy APK" run → download the `tidy-debug-apk` artifact (a zip
   containing the APK), unzip and install.

It's a sideload APK. **Each GitHub-hosted runner creates its own debug
keystore**, so two CI builds are *not* signed with the same key unless you
configure signing secrets. If Android refuses an update because of a
signature mismatch, uninstall the old copy first (your trash folder
`.TidyTrash` on shared storage is not touched by uninstalling).

### Consistent updates (optional signing secrets)

To make later APKs install over the top of an earlier one, add these
repository secrets (Settings → Secrets and variables → Actions). Never
commit the keystore or passwords.

| Secret | Meaning |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | The keystore file, base64-encoded |
| `SIGNING_KEYSTORE_PASSWORD` | Keystore password |
| `SIGNING_KEY_ALIAS` | Key alias inside the keystore |
| `SIGNING_KEY_PASSWORD` | Key password |

When all four secrets are present, CI signs the APK with that keystore.
When any secret is missing, the build falls back to the default debug
signing key for that runner.

To publish a new release: push a tag like `v1.0.0` — Actions builds the APK
and attaches it to a GitHub Release automatically.

## Building locally (optional)

Needs JDK 17 and the Android SDK (platform 35). The repo ships without the
Gradle wrapper jar; generate it once, then build:

```bash
gradle wrapper --gradle-version 8.7
./gradlew testDebugUnitTest
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## Tech

Kotlin, Jetpack Compose (Material 3), single module, minSdk 30, targetSdk 35.
WorkManager for the weekly reminder. No network, no analytics, no accounts.
Thumbnails use Android SDK decoding and a bounded in-memory cache.
