# Trellis Launcher — Implementation Plan

**Status:** Migration started — Phase 0 and the Home-layout foundation are implemented and pushed. Remaining phases are listed below.
**Repository:** `sammy1881/FocusGridLauncher` (GitHub repo still under its old name; rename it later if desired) ← upstream `bonfiglioalessio/openLauncher`, base commit `ff7b3c9`, GPL-3.0.
**Local path:** `/data/Documents/GitHub/FocusGridLauncher`
**Old FocusGrid reference:** `/data/Documents/GitHub/MinLauncher` — superseded, kept read-only for logic/UX reference only.

**Product direction:** **Trellis** — a different, customizable, still-simple launcher. Users pick **List**, **Icon Grid**, or **Folders** on Home and adjust the experience through clear Settings toggles, not deep configuration trees. Differentiators carried over from FocusGrid: Focus profiles, context triggers, notification filtering/digest, optional agenda/weather header, and a local Pro unlock.

---

## Current baseline (already done — do not re-implement)

- **Identity:** `applicationId = "io.github.sammy1881.trellis"`, label **Trellis** in all locales, `versionCode 33`, `versionName "2.0.0-trellis.0"`, new adaptive/monochrome icon, `NOTICE`, README credit, CHANGELOG entry. Source package remains `io.github.bonfiglioalessio.openlauncher` for mergeability; Trellis-only code lives under `.../trellis/`.
- **Ported pure logic + JVM tests** in `.../trellis/`:
  `pro/ProFeatures`, `trigger/ContextTriggerEvaluator`, `schedule/ScheduleLogic`, `weather/WeatherCode + WeatherNow + HomeMood`, `timer/FocusTimer`, `summary/DaySummary`, `search/RelativeTime`, `launcher/AppClassifier`, `theme/DaylightDim + WallpaperTheming + Personalization`, `model/FocusModels` (plain Kotlin, not Room entities yet).
- **Home layout foundation:**
  - `data/model/HomeLayoutMode.kt` — `LIST` (default), `ICON_GRID`, `FOLDERS`; columns clamped 3–5.
  - `HomePrefs` + `PrefsRepository` keys/setters: `homeLayoutMode`, `gridColumns`, `showAgendaHeader`, `showWeatherHeader`, `showFocusDigest`, `showFocusProfilesBar`. All are in `BackupSetting.all`.
  - Settings → Home → **Home style** selector and column picker.
  - `ui/home/HomeLayouts.kt` renders Icon Grid and Folders; List keeps upstream behavior. Gestures, modals, folders, shortcuts, badges, and Work/Private handling are shared.
  - Tests: `HomeLayoutModeTest`, preference persistence/clamping in `PrefsRepositoryTest`, backup round-trip in `LauncherBackupTest`.
- **Verified:** `:app:testDebugUnitTest` = 435 tests, 0 failures; `:app:assembleDebug` succeeds; APK badging shows `io.github.sammy1881.trellis` / label `Trellis`; no `INTERNET` permission.
- **Not wired yet:** the four header/digest/profile toggles are persisted only; no Focus-profile Room tables, triggers, digest, weather, or entitlement repository/UI yet.

---

## Ground rules

1. **Read `AGENTS.md` and `CLAUDE.md` first.** Keep them aligned as the fork diverges; this plan overrides upstream product/branding decisions but not technical invariants.
2. **GPL-3.0:** keep `LICENSE`, copyright notices, `NOTICE`, and source availability. Never inspect or copy assets from proprietary APKs (including the old Niagara APK).
3. **Stay on OpenLauncher's stack:** Compose Material 3, Hilt, Room + KSP, DataStore, Navigation Compose, Gradle 9.7.1 / AGP 9.3.2 / Kotlin 2.4.10. Do not transplant old manual `AppContainer`/Compose screens.
4. **Hard invariants:**
   - `AppInfo` stays metadata-only; icons through bounded `AppIconCache`.
   - No `material-icons-extended`; add small XML vectors when an icon is missing.
   - No full-screen offscreen FBOs; no composition-time state reads in animation/scrubbing paths.
   - Work/Private keying stays `"$packageName|$userSerialNumber"`; never persist Private Space apps; app lists only via `LauncherApps` + profiles.
   - Keep `org.jetbrains.kotlin.android` unapplied and no `kotlinOptions {}` (AGP 9 rule).
   - Any Room schema change needs an explicit `Migration` **and** a Robolectric test chaining migrations to the new version.
   - Any new persisted preference goes into `BackupSetting.all` (or is deliberately excluded with a comment) and gets backup coverage.
   - Wrap Android-facing calls in try/catch (`SecurityException` included).
   - Never bypass OS permission grants.
   - **Zero `INTERNET` permission.** Weather comes only from an optional companion app.
5. **Terminology:** logical profiles are **Focus profiles** (`FocusProfile`); Android Work Profile / Private Space stays `ProfileKind`.
6. **Scope of Pro gating:** keep existing OpenLauncher features free (icon packs, widgets, full-screen home, custom icons, etc.). Gate only Trellis additions: automated context triggers, more than 2 Focus profiles, full digest history, and any explicitly decided Trellis-only extras. Audit the ported `ProFeatures` comments/helpers against this before wiring gates.
7. **Licensing of ported code:** old FocusGrid code is the user's own and may be ported into this GPL-3.0 fork. Do not copy old wallpapers/UI assets unless ownership is confirmed.

---

## Toolchain (verified)

- Local build must use the full JDK 21 at `/home/sachin/jdk21/jdk-21` (the machine's `/usr/lib/jvm/java-25-openjdk` is JRE-only, and system JDK 27 breaks MockK). CI may use a full JDK 25.
- Android SDK: `/home/sachin/Android/Sdk`, with `platforms;android-37.0` and `build-tools;37.0.0` installed (`android-37` is **not** a valid package name). `compileSdk 37`, `targetSdk 36`, `minSdk 26`.
- Wrapper only: `./gradlew --no-daemon`.

```bash
cd /data/Documents/GitHub/FocusGridLauncher
export JAVA_HOME=/home/sachin/jdk21/jdk-21
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME=/home/sachin/Android/Sdk
export ANDROID_SDK_ROOT=/home/sachin/Android/Sdk
./gradlew --no-daemon :app:testDebugUnitTest
./gradlew --no-daemon :app:assembleDebug
```

---

## Remaining work

### 1. Finish the Home experience

The layout switch exists; complete the simple Settings toggles and shared chrome.

1. **Settings toggles:** add switches for `showAgendaHeader`, `showWeatherHeader`, `showFocusDigest`, `showFocusProfilesBar` in the Home settings section (plain switches next to Home style; defaults remain `false`). Wire each into Home once its feature lands; until then keep them hidden or clearly disabled.
2. **Shared header/digest/profile slots:** place header, profile bar, and digest card in a shared slot above the layout content in `HomeScreen` so List / Icon Grid / Folders all get them without duplicating gesture/controller code.
3. **Layout parity audit:** verify widgets, folders/popups, favorites ordering, swipe gestures, hidden apps, search, long-press modals, and Work/Private isolation work in all three modes. Extract a `HomeListLayout` only if it reduces duplication without changing upstream behavior.
4. **Translations:** add the new Home-style/grid/toggle strings to `values-el`, `values-es`, `values-fi`, `values-it`, `values-pt-rBR` (or add English keys consistently with the upstream translation convention).
5. **Tests:** pure layout helpers if any are added; existing HomeViewModel/prefs/backup tests stay green.

Acceptance: switching modes updates Home immediately, persists, round-trips through backup, and no existing Home behavior regresses in any mode.

### 2. Focus profiles (Room migration v11 → v12)

1. **Database:** current `OpenLauncherDatabase` is v11. Add tables for `focus_profiles` and `focus_profile_apps` (profile-scoped overrides keyed like existing favorites, never Private Space keys). Add explicit `MIGRATION_11_12` and extend the migration-chain test through v12. Seed **Personal** (`#FFB300`, dim 0.25) and **Work** (`#3B82F6`, dim 0.30) on first run; both free.
2. **Repository + active profile:** Hilt repository exposing profiles/overrides; active Focus profile id persisted in `PrefsRepository` with fallback if deleted or if a Pro-only profile is active while not Pro. Keep existing global OpenLauncher favorites/folders; layer per-profile `isPinned`, `isHidden`, and `swipeUpActionUri` overrides on top. Reuse URI launch support for `shortcut:`, `component:`, and intent URIs with fallback banner.
3. **Home integration:** show profile chips when `showFocusProfilesBar` is on (switch active profile, accent colour, wallpaper dim, hidden/pinned behavior, notification filter). Respect `showFavoritesOnHome` and existing folder/quick-chip behavior.
4. **Settings → Focus profiles:** add/edit/delete (free max 2, Pro unlimited), name, accent hex (validated), dim slider, notification-filter toggle, app rules editor. Cannot delete the last profile; deletion clears overrides/triggers and reassigns the active profile.
5. **Tests:** migration test; profile fallback/reconciliation; per-profile hidden/pinned filtering and Work/Private isolation; validation/sanitization.

Acceptance: seeded profiles work out of the box; switching changes filtering/dim/accent/filter flag; deletion and Pro downgrade degrade safely.

### 3. Context triggers + Quick Settings tile

1. **Engine (Hilt `@Singleton`):** `ContextTriggerEngine` owning its scope, started safely from app init. Wi-Fi SSID via `ConnectivityManager.NetworkCallback` + current capabilities; Bluetooth devices via receiver + `BluetoothManager.getConnectedDevices`; daily schedule via inexact repeating `AlarmManager` alarms (no exact-alarm permission); 15-minute periodic WorkManager fallback with unique work name and `ExistingPeriodicWorkPolicy.KEEP`. Re-evaluate dynamically when triggers or Pro state change.
2. **Receiver/worker/tile:** `TriggerReceiver` (`exported=false`, `goAsync()` + `finally { pendingResult.finish() }`); `TriggerEvaluationWorker`; `FocusTileService` cycling allowed profiles (skip Pro-only profiles when locked, label ~14 chars, update on profile change).
3. **Manifest:** add only `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `ACCESS_FINE_LOCATION`, `NEARBY_WIFI_DEVICES`, `BLUETOOTH` (maxSdk 30), `BLUETOOTH_CONNECT`; exported tile service with `BIND_QUICK_SETTINGS_TILE`; non-exported receiver. Keep zero `INTERNET`.
4. **Settings → Context triggers:** list/add/delete/enable with type (Schedule / Wi-Fi / Bluetooth), value, target profile. Request location/Nearby Wi-Fi/Bluetooth permissions only from explicit user actions and show a clear disabled state when missing. Show Pro prompt when locked.
5. **Tests:** evaluator/schedule tests already ported; add scheduler/worker tests where testable without Android stubs.

Acceptance: no crashes without permissions/providers; with permissions, Wi-Fi/Bluetooth/schedule switch profiles; tile cycles profiles; only inexact alarms and unique KEEP work.

### 4. Notification filtering + Focus Digest

**Invariant change to document:** media controls and inline notification previews remain memory-only. The opt-in Focus Digest is a Trellis feature that stores minimal filtered-notification metadata locally (`package`, optional app label, `title`, `text`, `postedAt`, `profileId`). Exclude digest from backups; never log content or send it over any network. Update `AGENTS.md`, README privacy text, and `docs/privacy-policy.html` before release.

1. **Data:** Room migration for `digest_notifications` + DAO (observe, insert, clear). Pure `NotificationFilterPolicy` (already-ported `DaySummary` helpers can be reused). Filter only non-essential notifications when the active profile has `filterNotifications=true`: never filter ongoing/foreground-service/group-summary; exempt call/alarm/event/reminder/transport/service/progress/navigation/stopwatch categories; then store metadata and `cancelNotification(key)`.
2. **Service:** extend `MediaNotificationListener` to delegate to media/preview handling + filter/digest, or add a second listener only if manifest/OS allows it cleanly. Handle missing Notification Access gracefully.
3. **UI:** connect `showFocusDigest` card/slot on Home: today's count, Enable button opening `Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS` when access is off, Open digest sheet, Clear button. Free shows latest 5; Pro shows all.
4. **Tests:** pure filter policy tests, summary/grouping tests, backup exclusion test, DAO tests following existing Robolectric patterns.

Acceptance: access off → no crash and enable path works; filtering only cancels/store intended notifications; digest persists locally but never appears in backups; media/previews stay in-memory.

### 5. Agenda header, weather, and header styling

1. **Agenda:** reuse existing `data/calendar/` repository/permission flow and hidden-calendar preferences; add compact header states controlled by `showAgendaHeader` (Loading, PermissionRequired with Allow action, Empty, Upcoming with time/location).
2. **Weather:** keep zero `INTERNET`. Define a provider interface that reads from an optional Breezy Weather companion; if unavailable, keep the weather toggle off/disabled with a short explanation. No network call, no disk cache, no location lookup in Trellis. Use ported `WeatherCode`/`WeatherNow` mapping.
3. **Header style:** add a small style choice for the clock/date/weather header reusing existing `ClockStyle`/theme utilities and `HomePrefs` (add settings + backup entries if persisted). No new icon dependency; use XML vectors if needed.
4. **Settings:** switches for agenda/weather and header style, backed by `HomePrefs` + `BackupSetting.all`.
5. **Tests:** weather-code mapping already covered; add any pure header state/time helpers.

Acceptance: permission denied or no calendar → graceful agenda card; weather unavailable/companion missing → clean disabled state; merged manifest still has no `INTERNET`.

### 6. Pro entitlement + Developer unlock

1. **Entitlement:** add `dev_pro_unlock` and `play_pro_entitled` flags in `PrefsRepository` (or a small dedicated DataStore) and a Hilt entitlement repository exposing effective Pro = `playProEntitled || devProUnlock`. Deliberately exclude these device-local flags from backups with a comment and test. No Play Billing wiring or purchase UI in this phase.
2. **Gating:** use ported `ProFeatures` for Focus-profile limit (>2), automated triggers, and full digest history; keep existing OpenLauncher features free (see Ground rule 6).
3. **UI:** Settings Pro card showing Free/Unlocked status, feature list, and a clearly labelled **Developer / Sideload Pro Unlock** switch; concise Pro prompt dialog for locked actions; switching off reconciles a Pro-only active profile back to a free one.
4. **Tests:** `ProFeaturesTest` already ported; add entitlement repository/prefs tests and backup-exclusion test.

Acceptance: free flows work; dev toggle flips gating immediately; no billing purchase UI appears.

### 7. QA, docs, release

1. Update `AGENTS.md`, `CLAUDE.md`, `README.md`, `CHANGELOG.md`, and `docs/privacy-policy.html` for Focus Digest storage, zero-INTERNET weather, Focus profiles, and release commands. Keep translated `strings.xml` files key-complete.
2. Verify:
   ```bash
   ./gradlew --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease --stacktrace
   ```
   Inspect the release manifest for permissions (no `INTERNET`), exported services/receiver flags, and signing. Release APK: `app/build/outputs/apk/release/app-release.apk`.
3. Commit logically on `main` and push to `origin`; never push to `upstream`. Optionally rename the GitHub repository from `FocusGridLauncher` to a Trellis name and update remotes/docs.
4. Confirm GPL-3.0 compliance: `LICENSE`, `NOTICE`, source availability, no upstream trademarks used as product branding.

---

## Remaining acceptance checklist

- [ ] Home style List / Icon Grid / Folders fully works with shared header/digest/profile slots and Settings toggles; strings translated.
- [ ] Focus profiles (Personal/Work) seeded, switchable, per-profile overrides applied, settings editor + validation, migration test green.
- [ ] Context triggers (Wi-Fi/Bluetooth/schedule) + 15-min fallback + QS tile work and degrade gracefully; inexact alarms and unique KEEP work only.
- [ ] Notification filtering + opt-in digest works; media/previews stay in-memory; digest excluded from backups and documented.
- [ ] Agenda header + optional Breezy weather work with graceful disabled states; merged manifest has no `INTERNET`.
- [ ] Pro limits + "Developer / Sideload Pro Unlock" toggle work; existing OpenLauncher features stay free; no Play Billing wired.
- [ ] Release build, lint, docs/privacy disclosure, and upstream invariants (metadata-only AppInfo, icon cache, no offscreen FBO, no material-icons-extended, Work/Private isolation, migration tests, backup allow-list) all pass.
