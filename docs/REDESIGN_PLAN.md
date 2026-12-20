# Tidy visual redesign: plan

Scope: visual layer only. `TidyViewModel`, `data/*`, `work/*`, permission checks,
trash safety rules and the offline-only invariant are untouched.

## Inventory (before)

| Area | Where | Notes |
| --- | --- | --- |
| Root, nav, selection bar, clean dialog | `ui/TidyApp.kt` | Unicode nav marks, stock `NavigationBar`, default colour scheme |
| Home | `TidyApp.kt` | linear progress, outlined buttons, category cards |
| Files (Largest, Old, Downloads, Duplicates, Folders, Clutter) | `TidyApp.kt` | button pairs as tabs, dividers, plain rows |
| Apps, CODM card | `TidyApp.kt` | plain cards |
| Trash | `TidyApp.kt` | text-button rows, two dialogs |
| Settings | `TidyApp.kt` | plain cards and buttons |
| Theme | `MainActivity.kt` | `darkColorScheme()` / `lightColorScheme()` defaults |

## Structure (after)

- `ui/theme/`: `TidyPalette` (raw tokens), `TidyTheme` (Material 3 schemes, extras
  such as gradient and chart colours), `TidyType`, shapes.
- `ui/components/`: `TidyIcons`, `TidyCard`, buttons, chip, pills, dialog,
  loading row, `StorageRing`, `TidyBottomBar`, haptics, background.
- Screens split out of `TidyApp.kt`: `HomeScreen`, `StorageScreen`,
  `FilesScreens`, `AppsScreen`, `TrashScreen`, `SettingsScreen`.
- `TidyApp.kt` keeps state wiring, permission gating, selection bar and the
  move-to-trash confirmation, with the same ViewModel calls as before.

## Decisions

1. Navigation is Home / Storage / Files / Apps. Trash is reached from Home and
   Storage; Settings from a header icon. Back returns to Home.
2. Storage tab only recombines existing state: category breakdown, trash summary,
   link to the Folders pane.
3. Smart Clean: first press runs the existing scan. After a scan it opens
   Files > Clutter. It never selects or deletes anything itself.
4. Greeting is time-of-day only. The app stores no user name.
5. Recent cleanup activity is read from the real trash list (the only record the
   app keeps). Permanently deleted items are not recorded.
6. No new runtime dependencies except `material-icons-core` (first-party, small).
   Icons not in that set are drawn from path data in `TidyIcons`.
7. Theme follows the system setting. Dark is the reference design; the light
   palette uses darker accent shades so text and controls meet WCAG AA.
8. Contrast is guarded by a JVM unit test over the palette values.

## Order of work

1. Tokens, theme, type, shapes
2. Components
3. Root and navigation
4. Home, Storage
5. Files panes, Apps, Trash, Settings
6. Dialogs, motion, haptics
7. CI build and tests, review of small-screen and contrast behaviour
