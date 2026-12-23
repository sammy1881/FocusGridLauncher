# Trellis Launcher on OpenLauncher — Implementation Plan

**Status:** In progress — Phase 0/1 kickstarted (Trellis, formerly Trellis)
**Fork:** `sammy1881/TrellisLauncher` (repository name to be renamed to Trellis later) ← `bonfiglioalessio/openLauncher` (base commit `ff7b3c9`, GPL-3.0)
**Local path:** `/data/Documents/GitHub/TrellisLauncher`
**Old FocusGrid reference:** `/data/Documents/GitHub/MinLauncher` (read-only source for feature logic/UX; do not copy third-party APK assets)

**Product direction:** **Trellis** — a different, customizable, still-simple launcher. Users choose **List**, **Icon Grid**, or **Folders** home layouts and change the experience through clear toggles in Settings — not deep configuration trees. Keep Trellis's differentiators: focus profiles, context triggers, notification digest/filtering, agenda/weather header, Pro/dev unlock.

---

## 0. Ground Rules (read before coding)

1. **Read upstream `AGENTS.md` and `CLAUDE.md` first.** They contain the architecture map and hard performance/privacy invariants. Keep them updated as the fork diverges; this plan intentionally supersedes upstream product/branding choices but not recorded technical invariants.
2. **GPL-3.0 obligations.** This fork stays GPL-3.0. Keep `LICENSE`, copyright notices and attribution; mark modified files clearly; ship corresponding source with any APK/AAB; no closed-source proprietary fork. Add a `NOTICE`/README fork credit to OpenLauncher and the yLauncher lineage. Replace `OpenLauncher` branding/name/logo with Trellis before release; do not use upstream trademarks as the product name. **Never inspect/decompile/copy from the Niagara APK or other closed-source APKs.**
3. **Retain OpenLauncher's stack:** Compose Material 3, Hilt, Room + KSP, DataStore, Navigation Compose, Gradle 9.7.1 / AGP 9.3.2 / Kotlin 2.4.10. Do **not** transplant Trellis's manual `AppContainer` or its old Compose screens wholesale. Port logic and ideas into Hilt/Room/HomePrefs.
4. **Hard technical invariants to preserve:**
   - `AppInfo` stays metadata-only (`@Immutable`); icons only via `AppIconCache` (bounded LRU).
   - No `material-icons-extended`; add small XML vector drawables in `res/drawable/`.
   - No full-screen offscreen FBOs; no composition-time state reads in animation/scrubbing paths (use `graphicsLayer` lambdas as upstream does).
   - Work Profile / Private Space keying stays `"$packageName|$userSerialNumber"`. Private Space apps are never persisted. Use `LauncherApps` + profiles, never `PackageManager.queryIntentActivities`.
   - Keep `org.jetbrains.kotlin.android` unapplied and no `kotlinOptions {}` (AGP 9 rule).
   - Any Room schema change needs an explicit `Migration` **and** a Robolectric migration test that chains old migrations to the new version.
   - Any new persisted preference must be added to `BackupSetting.all` (or deliberately excluded with a comment) and covered by backup tests.
   - All Android-facing APIs degrade gracefully with try/catch (`SecurityException` included).
   - Do not bypass OS permission grants (no ADB notification-listener grant, no `READ_CALENDAR`/location workarounds).

5. **Terminology:** call Trellis's logical profiles **"Focus profiles"** (`FocusProfile`, e.g. Personal/Work) to distinguish them from Android's Work Profile / Private Space (`ProfileKind`). Code should avoid ambiguous `Profile` names.

6. **Licensing of ported code:** old Trellis code is the user's own; porting it into this GPL-3.0 fork is fine. Do not copy Wallpaper/UI assets unless ownership is confirmed; OpenLauncher has its own launcher icon/fonts/screens.

---

## 1. Toolchain & Baseline Build (do this first)

Verified on this machine:
- JDK 25 exists at `/usr/lib/jvm/java-25-openjdk` (`openjdk 25.0.5.1`) but it is **JRE-only** (no `javac`) on this machine. Use the installed full **Temurin 21** at `/home/sachin/jdk21/jdk-21` for local Gradle runs; it compiles target 21 and all 435 tests + debug build pass. Use a full JDK 25 on CI/other machines.
- Android SDK is `/home/sachin/Android/Sdk` (cmdline-tools at `cmdline-tools/latest/bin/sdkmanager`, platform-tools installed).
- Only `platforms;android-35` / `build-tools;35.0.0` are installed; upstream needs `compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`.

Bootstrap:

```bash
cd /data/Documents/GitHub/TrellisLauncher
git remote -v   # origin = sammy1881/TrellisLauncher, upstream = bonfiglioalessio/openLauncher
printf 'sdk.dir=/home/sachin/Android/Sdk\n' > local.properties

export JAVA_HOME=/usr/lib/jvm/java-25-openjdk
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME=/home/sachin/Android/Sdk
export ANDROID_SDK_ROOT=/home/sachin/Android/Sdk
/home/sachin/Android/Sdk/cmdline-tools/latest/bin/sdkmanager "platforms;android-37"
# Install build-tools that AGP requests if the first build reports a missing buildToolsVersion.

./gradlew --no-daemon :app:testDebugUnitTest --stacktrace   # baseline: upstream 248 tests
./gradlew --no-daemon :app:assembleDebug --stacktrace
```

Use 600 s timeouts for first Gradle run (downloads Gradle 9.7.1 + dependencies). If `compileSdk 37` is unavailable in the SDK repo, stop and report; do not silently downgrade target/compile SDK.

---

## 2. What Exists vs What to Port

### Already in OpenLauncher — reuse, do not duplicate

- Launcher shell, Wallpaper-first home, gestures, A–Z drawer/wave rail, fuzzy search, calculator, contacts search.
- Favorites, folders, pinned shortcuts, home widget carousel (`AppWidgetHost` already correct), quick chips/buttons.
- Icon packs + outline pack + per-app icon/label overrides (`IconPackManager`, `AppIconCache`, `ChangeIconSheet`).
- Work Profile / Private Space sections and isolation; hidden apps; backup/restore; settings hub; clock/date/battery header; fonts; themes; media dock; CalendarRepository/Timeline; in-memory `NotificationListenerService`; accessibility double-tap lock.
- Tests: 248 JVM tests + migration tests already pass at baseline.

### Missing from OpenLauncher — port from `/data/Documents/GitHub/MinLauncher`

| Trellis capability | Old source reference | New home |
|---|---|---|
| Focus profiles + per-profile app config (pin/hidden/swipe-up URI) + profile switcher | `data/db/Daos.kt`, `data/model/Models.kt`, `LauncherViewModel.kt` | New Room entities/DAOs + `ui/focus/`, settings section; integrate with `HomeViewModel` |
| Context triggers (Wi-Fi SSID, Bluetooth, daily schedule, 15-min fallback) + QS tile | `trigger/*`, `tile/FocusTileService.kt`, `schedule/*` | `data/trigger/` + `service/FocusTileService.kt`, Hilt-injected engine started from `OpenLauncherApp` |
| Notification filtering + Focus Digest | `notification/FocusNotificationService.kt`, `summary/DaySummary.kt` | Extend `MediaNotificationListener` / add digest store + overlay/header card |
| Agenda header states/UI | `data/CalendarRepository.kt`, `ui/HomeScreen.kt` | Reuse existing `data/calendar/` repository; add toggleable home agenda header |
| Weather | `weather/WeatherRepository.kt`, `weather/Weather.kt` | New provider **without `INTERNET` permission** (Breezy Weather companion) |
| Pro limits + dev unlock | `pro/ProFeatures.kt`, `data/SettingsStore.kt` | Hilt entitlement repository + Settings toggle |
| Header themes / customization toggles | `ui/HeaderThemes.kt`, `theme/Personalization.kt` | Extend existing `ClockStyle`/`HomePrefs` instead of duplicating |
| Focus timer / day summary / relative time | `timer/FocusTimer.kt`, `summary/DaySummary.kt`, `search/RelativeTime.kt` | Port only if used by UI; pure logic + tests |

Do **not** port: old `TrellisApp` manual DI, old AndroidView/Compose theme stack, duplicate icon pack loader, duplicate search/drawer, old keystore/billing wiring, or old wallpapers/icons.

---

## 3. Implementation Phases

### Kickstart status (done in initial migration)

- **Phase 0 done:** `applicationId = "io.github.sammy1881.trellis"`, label **Trellis** in all locales, `versionCode 33` / `versionName "2.0.0-trellis.0"`, new launcher icon, `NOTICE`, README fork credit, CHANGELOG entry. Source package remains `io.github.bonfiglioalessio.openlauncher`; new code lives under `.../trellis/`.
- **Pure logic + tests ported** into `.../trellis/`: `pro/ProFeatures`, `trigger/ContextTriggerEvaluator`, `schedule/ScheduleLogic`, `weather/Weather + HomeMood`, `timer/FocusTimer`, `summary/DaySummary`, `search/RelativeTime`, `launcher/AppClassifier`, `theme/DaylightDim + WallpaperTheming + Personalization`, `model/FocusModels` (pure, no Room yet).
- **Phase 1 core done:** `data/model/HomeLayoutMode.kt`; `HomePrefs` + `PrefsRepository` keys/setters `homeLayoutMode`, `gridColumns` (3–5), `showAgendaHeader`, `showWeatherHeader`, `showFocusDigest`, `showFocusProfilesBar`; all added to `BackupSetting.all`; Settings → Home → Home style selector + grid columns; `ui/home/HomeLayouts.kt` renders **Icon Grid** and **Folders** layouts in `HomeScreen` (List unchanged). Tests added for mode parsing/clamping, prefs persistence/clamping, backup round-trip.
- **Not done yet:** agenda/weather/digest/profile toggles are persisted but not wired to UI/Actions; folder/workspace persistence, Focus profiles Room migration, triggers/tile, digest, weather, Pro entitlement repo + dev toggle, translations for new strings (English keys added only).
- **Verified:** `:app:testDebugUnitTest` green (435 tests, 0 failures), `:app:assembleDebug` green, APK package `io.github.sammy1881.trellis`, label `Trellis`, merged manifest has no `INTERNET`.

### Phase 0 — Fork hygiene & baseline (small)

Files:
- `app/build.gradle.kts`: set `applicationId = "io.github.sammy1881.trellis"` (keep namespace/source package `io.github.bonfiglioalessio.openlauncher` for now to avoid a noisy import rewrite; note this in README). Keep `versionCode` increasing from upstream. Fresh product = old Trellis APK can be uninstalled; do not promise in-place upgrade from old Trellis.
- `res/values/strings.xml`: `app_name` → `Trellis`; update launcher label.
- Replace launcher icon/monochrome foreground with Trellis assets (new/simple vector; don't copy Niagara assets).
- Add `NOTICE` and a README fork section crediting OpenLauncher/yLauncher + GPL-3.0; update `CHANGELOG.md` `[Unreleased]`.
- Add `upstream` remote is already configured; keep upstream merges manual/selective because product direction diverges.

Acceptance: `:app:testDebugUnitTest :app:assembleDebug` green; app installs as `io.github.sammy1881.trellis` with label Trellis; GPL files intact.

### Phase 1 — Preference & Settings foundation + **Home layout switch** (user priority)

Goal: make the launcher feel like Trellis immediately: one clear choice of home style plus simple toggles.

1. Extend `HomePrefs` (`data/repository/PrefsRepository.kt`) with:
   - `homeLayoutMode`: enum `ListView`, `IconGrid`, `Folders` stored as string id (`app/src/main/.../data/model/HomeLayoutMode.kt`). Default `LIST` preserves existing upstream home.
   - `drawerLayoutMode` (optional same phase or later): `LIST` / `GRID`, default `LIST`.
   - `showAgendaHeader` (default false initially or true? choose `false` to preserve clean default; settings toggle), `showWeatherHeader`, `showFocusDigest`, `showFocusProfilesBar`.
   - Grid customization only if simple: `gridColumns` (3–5), `gridIconSizePercent` or reuse existing icon/text scale; keep defaults sensible.
2. Add keys + setters in `PrefsRepository`, map into `HomePrefs` with clamping/defaults, and add to `BackupSetting.all` (flags/choices/numbers) + backup/restore tests.
3. Refactor `ui/home/HomeScreen.kt` minimally:
   - Extract current vertical favorites/folders/shortcuts/widgets composition into `HomeListLayout.kt` without changing behavior or animation invariants.
   - Add `HomeGridLayout.kt`: top header (clock/optional agenda/weather) + home widget card + grid of resolved favorites and folder tiles; long-press uses existing app/folder action modals; respects hidden/profile filtering and `FavoritesDisplayMode`.
   - Add `HomeFoldersLayout.kt`: prominent folder tiles grid + favorites/quick shortcuts; folder popup/sheet reuses existing `FolderPopupSheet`/`InWindowBottomSheet`.
   - Shared layout chrome: profile bar, agenda header, digest card, status/nav bar handling, wallpaper dim, gestures must work across all three modes. Do not duplicate gesture/nav code paths; keep one controller and switch only the content slot.
   - Respect `HomePrefs.showFavoritesOnHome` etc. when switching modes; never delete existing favorites/folders when changing layout.
4. Settings UI:
   - Put a **Home style** segmented choice (`List`, `Icon grid`, `Folders`) at the top of Appearance/Home settings.
   - Add simple switches for show clock, show agenda, show weather, show digest, show media dock, show profiles bar; link to existing settings for icon pack, clock fonts, icon size, folders. Group under `SettingsCategory.APPEARANCE` and `HOME`; avoid nested deep menus.
5. Tests: pure mapping/serialization tests for `HomeLayoutMode`, PrefsRepository default/clamp tests, backup round-trip, and existing HomeViewModel tests unchanged. Compose UI smoke previews only if existing test pattern supports it; no flaky instrumentation requirement in this phase.

Acceptance: switching List / Icon Grid / Folders updates Home immediately, persists across restart, backs up/restores, and all existing home functionality (folders, widgets, favorites, gestures, search, long-press, Work/Private apps) still works in every mode.

### Phase 2 — Focus profiles (logical focus modes)

1. Room migration **v11 → v12** (check current latest `AppDatabase` version before edit; update migration chain tests):
   - `focus_profiles` (`id`, `name`, `accentHex`, `wallpaperDimAlpha`, `filterNotifications`, `isProOnly`, `sortOrder`). Seed defaults Personal (`#FFB300`, dim 0.25) and Work (`#3B82F6`, dim 0.30) on first run, both free.
   - `focus_profile_apps` (`profileId`, `appKey`/`packageName` + `userSerial`, `isPinned`, `isHidden`, `swipeUpActionUri`) keyed profile-scoped like existing favorites (no cross-profile collisions). Private Space keys never persisted.
   - Optionally `profileId` scoping on favorites/folders only if needed; recommended: keep existing OpenLauncher favorites/folders global and layer Focus-profile overrides (hidden/pinned/swipe-up) on top. Document this choice.
2. Active profile: `activeFocusProfileId` in DataStore (`PrefsRepository`), with valid-profile fallback if deleted. `FocusProfileRepository` exposes flows; Hilt module `di/AppModule.kt` additions.
3. Integrate with Home:
   - Profile switcher bar (simple horizontal chips) on Home when `showFocusProfilesBar` is enabled and on the Focus settings screen; tapping switches active profile and updates wallpaper dim/accent/notification filter.
   - Apply active profile hidden apps to `buildAppIndex`/search/folders/quick chips alongside global `hiddenAppKeys`; show Work/Private sections still isolated. Per-profile pinned apps/swipe-up behavior can map onto existing favorites/quick actions only if it stays simple; otherwise expose profile app config in a dedicated sheet and reuse launch URI handling from old `LauncherRepository` (`shortcut:`, `component:`, `intent` URI parsing with fallback banner).
4. Settings: new **Focus profiles** category with add/edit/delete (free max 2, Pro unlimited), color/dim pickers, notification-filter toggle, app rules editor. Validate deletion (cannot delete last) and active-profile reassignment.
5. Tests: migration test `Migration11To12Test`; pure logic tests for profile resolution/fallback, hidden filtering by profile and Work/Private isolation, app config round-trip/sanitization.

Acceptance: two seeded profiles work out of the box; switching changes home filtering/dim/notification behavior; config persists and is excluded/remapped correctly in backups (decide and document backup inclusion for profiles; never export Private Space keys).

### Phase 3 — Context triggers + Quick Settings tile

1. Port from old Trellis:
   - `ContextTriggerEngine` (Hilt `@Singleton`, own `CoroutineScope(SupervisorJob() + Dispatchers.Default)`, starts from app init safely inside try/catch).
   - Trigger types: Wi-Fi SSID (`ConnectivityManager.NetworkCallback` + current network capabilities check), Bluetooth device (`BluetoothManager.getConnectedDevices` + receiver), daily schedule (`AlarmManager.setInexactRepeating`, no exact-alarm permission), 15-minute periodic WorkManager fallback with unique work name and `ExistingPeriodicWorkPolicy.KEEP`. Engine checks entitlement/pro state and active triggers dynamically; stop listeners when no triggers/disabled.
   - `TriggerReceiver` (`exported=false`, uses `goAsync()` + `finally { pendingResult.finish() }`) for scheduled alarms and Bluetooth broadcasts.
   - `FocusTileService` (`TileService`, tap cycles allowed profiles, skips Pro-only profiles when not Pro, label ≤ ~14 chars, updates on profile change).
   - Add pure `ContextTriggerEvaluator` + `ScheduleLogic` port with tests.
2. Manifest: add only permissions needed: `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `NEARBY_WIFI_DEVICES`, `BLUETOOTH` (maxSdk 30), `BLUETOOTH_CONNECT`; exported QS tile service with `BIND_QUICK_SETTINGS_TILE` + meta-data; receiver as above. Keep zero `INTERNET` in this phase. Existing `READ_CALENDAR`, notification listener, accessibility remain.
3. Settings: Focus triggers editor (list/add/delete/enable, trigger type + value + target profile); runtime permission requests for Nearby Wi-Fi/location/Bluetooth only when user enables corresponding trigger; graceful disabled state when permission missing. Keep simple toggles/cards.
4. Tests: pure evaluator/schedule tests; worker/receiver logic where possible (Robolectric only if existing patterns support; add unit tests for trigger matching and profile selection).

Acceptance: build/test green without permissions or providers (no crashes); with permissions, Wi-Fi/Bluetooth/schedule triggers switch profile; QS tile cycles profiles; no exact alarms; WorkManager unique work kept across app restarts.

### Phase 4 — Notification filtering + Focus Digest

Decision: Trellis's persisted digest is a deliberate product feature that conflicts with upstream OpenLauncher's "zero notification disk persistence" invariant. Replace that invariant explicitly for this fork:
- Keep **media controls and inline notification previews in memory only** (no persistence).
- Add an **opt-in Focus Digest** that stores only minimal filtered-notification metadata (`package`, `appLabel` snapshot, `title`, `text`, `postedAt`, `profileId?`) locally in Room; exclude digest from backups; never log notification content; never send over network. Update `AGENTS.md`, README privacy text, and privacy policy HTML (`docs/privacy-policy.html`) to disclose this before release. User must grant Notification Access in system settings; never bypass it.

1. Room migration for `digest_notifications` (profile-scoped optional) + DAO with clear/delete-old; pure filtering policy in `data/notification/NotificationFilterPolicy.kt`: when active Focus profile has `filterNotifications=true`, filter non-essential notifications (do not filter ongoing/foreground-service/group-summary; exempt call/alarm/event/reminder/transport/service/progress/navigation/stopwatch categories); store digest entry and call `cancelNotification(key)` for filtered ones. Handle missing access gracefully.
2. Extend existing `MediaNotificationListener` (`service/MediaNotificationListener.kt`) or add a second listener only if manifest/OS allows cleanly; preferred: one listener delegates to media monitor + notification filter/digest + existing preview store.
3. UI: home digest card/header toggle (`showFocusDigest`) with today count, "Enable" opens `Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS` when access off, "Open" opens digest dialog/sheet (free latest 5, Pro all; clear button). Keep simple.
4. Tests: pure filter policy tests (exemptions/essential categories), grouping/day-summary tests ported from old `DaySummary.kt`/`Notifications`, DAO tests via existing Robolectric pattern, backup exclusion test.

Acceptance: notification access off → no crash and enable card works; filtering stores/cancels only intended notifications; digest survives restart (opt-in path) but never appears in backup; media/previews remain in-memory.

### Phase 5 — Agenda header & weather (zero INTERNET)

1. Agenda header:
   - Reuse existing `data/calendar/CalendarRepository.kt` and permission flow; add a compact home header mode (states: Loading, PermissionRequired with button, Empty, Upcoming) controlled by `showAgendaHeader`; reuse Timeline/Glance data rather than querying CalendarContract twice. Respect hidden calendar IDs.
2. Weather:
   - Keep **no `INTERNET` permission**. Integrate Breezy Weather as an optional companion/weather provider (if unavailable, settings explains/weather toggle hides gracefully). Do not add location/network fetch inside Trellis; show last known weather if companion provides it.
   - Abstract provider interface (`data/weather/WeatherProvider.kt`) + pure `WeatherCodeTest` mapping; cache transiently in memory only (do not add network/disk cache).
3. Header themes: extend existing `ClockStyle`/header composables with Trellis's header themes (editorial/minimal/serif/mono) as simple style picker; derive colors from existing `WallpaperContrast`/theme utilities. No new `material-icons-extended`; use XML icons for calendar/weather if needed.
4. Settings: toggles for agenda/weather and header style; all backed by `HomePrefs` + `BackupSetting.all` where appropriate.

Acceptance: permission denied → graceful agenda card; no calendar providers → no crash; weather unavailable/Breezy missing → clean disabled state; zero `INTERNET` permission verified in merged manifest.

### Phase 6 — Pro entitlement & dev unlock

1. Port `ProFeatures` rules as pure object + Hilt `EntitlementRepository` reading DataStore `dev_pro_unlock` and optional `play_pro_entitled` (same `proUnlocked = playProEntitled || devProUnlock`; **no Play Billing wiring/UI in this phase**; keep billing dependency out unless already present — it is not in OpenLauncher).
2. Keep upstream OpenLauncher features free unless product explicitly decides otherwise; gate Trellis additions: context triggers, >2 Focus profiles, full digest history (free latest 5), optional advanced Trellis styling packs. Add concise Pro markers/prompt dialog and a clearly labelled **"Developer / Sideload Pro Unlock"** switch in Settings.
3. Tests: pure `ProFeaturesTest` for limits/gating, entitlement repository tests; ensure default free behavior works and dev toggle persists/backups per decision.

Acceptance: all free flows work; dev toggle flips gating immediately; no billing/Android purchase UI appears unless explicitly requested.

### Phase 7 — QA, docs, release

1. Update `AGENTS.md`, `CLAUDE.md`, `README.md`, `CHANGELOG.md`, `docs/privacy-policy.html`, `translate-guide` notes; add `FOCUSGRID_IMPLEMENTATION_PLAN` status section/checkboxes if useful. Keep translated `strings.xml` files key-complete for new strings (at minimum add English keys to all `values-*` files; mark untranslated consistently with upstream convention) and keep `localeFilters` valid.
2. Verify:
   ```bash
   export JAVA_HOME=/usr/lib/jvm/java-25-openjdk
   export PATH="$JAVA_HOME/bin:$PATH"
   export ANDROID_HOME=/home/sachin/Android/Sdk
   ./gradlew --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease --stacktrace
   ```
   Inspect release APK manifest permissions (`aapt2 dump permissions` or apkanalyzer) to confirm no `INTERNET`, correct services/permissions, release signing config; release APK path `app/build/outputs/apk/release/app-release.apk`.
3. Update tests count/docs; commit logically on fork `main` and push to `origin` (`sammy1881/TrellisLauncher`), never push to `upstream`.
4. Add/update `AGENTS.md` with fork-specific commands (JDK 25 path, SDK 37 requirement, zero INTERNET invariant, digest privacy exception, Focus profiles naming, home layout invariants).

---

## 4. Acceptance Checklist (end state)

- [ ] Fork builds on JDK 25 / compileSdk 37 and all upstream + new JVM tests pass.
- [ ] App identity/label/icon are Trellis; GPL-3.0 LICENSE/attribution preserved; no upstream/third-party trademarks or assets misused.
- [ ] Home style switch: List / Icon Grid / Folders, persisted and backed up, with simple toggles for clock, agenda, weather, digest, media, profiles bar and charts/settings.
- [ ] Focus profiles seeded (Personal/Work), switchable, per-profile app overrides, notification filter toggle, wallpaper dim/accent applied.
- [ ] Context triggers (Wi-Fi/Bluetooth/schedule) + 15-min fallback + QS tile work and degrade gracefully without permissions; inexact alarms/unique KEEP work only.
- [ ] Notification filtering + opt-in digest works; media/previews stay in-memory; digest excluded from backups and documented; no OS permission bypass.
- [ ] Agenda header + Breezy weather integration work with graceful disabled states; merged manifest has **no `INTERNET`** permission.
- [ ] Pro limits + "Developer / Sideload Pro Unlock" toggle work; no Play Billing wired.
- [ ] Upstream invariants (AppInfo metadata-only, icon cache, no offscreen FBO, no material-icons-extended, Work/Private isolation, migration tests, backup allow-list) still hold in review.
