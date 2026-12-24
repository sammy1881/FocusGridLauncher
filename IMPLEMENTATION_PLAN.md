# Trellis Launcher — Implementation Plan

**Status:** Phases 1–7 are implemented and verified (`:app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease -PdebugSignRelease=true` — 97 suites, 495 tests, 0 failures; release merged manifest has no `INTERNET`). Remaining release-procedure steps: commit, push to `origin`, optional repo rename.
**Repository:** `sammy1881/FocusGridLauncher` (GitHub repo still under its old name; rename it later if desired) ← upstream `bonfiglioalessio/openLauncher`, base commit `ff7b3c9`, GPL-3.0.
**Active worktree:** `/data/Documents/GitHub/TrellisLauncher` (confirmed with `git rev-parse --show-toplevel`). Make the next implementation changes here. `/data/Documents/ChatGPT/TrellisLauncher` is a separate empty Git directory with no project files or commits; do not start implementation there.
**Old FocusGrid reference:** `/data/Documents/GitHub/MinLauncher` — superseded, kept read-only for logic/UX reference only.

**Product direction:** **Trellis** — a different, customizable, still-simple launcher. Users pick **List**, **Icon Grid**, or **Folders** on Home and adjust the experience through clear Settings toggles, not deep configuration trees. Differentiators carried over from FocusGrid: Focus profiles, context triggers, notification filtering/digest, optional agenda/weather header, and a local Pro unlock.

---

## Current baseline (already done — do not re-implement)

- **Identity:** `applicationId = "io.github.sammy1881.trellis"`, label **Trellis** in all locales, `versionCode 33`, `versionName "2.0.0-trellis.0"`, new adaptive/monochrome icon, `NOTICE`, README credit, CHANGELOG entry. Source package remains `io.github.bonfiglioalessio.openlauncher` for mergeability; Trellis-only code lives under `.../trellis/`.
- **Ported pure logic + JVM tests** in `.../trellis/`:
  `pro/ProFeatures`, `trigger/ContextTriggerEvaluator`, `schedule/ScheduleLogic`, `weather/WeatherCode + WeatherNow + HomeMood`, `timer/FocusTimer`, `summary/DaySummary`, `search/RelativeTime`, `launcher/AppClassifier`, `theme/DaylightDim + WallpaperTheming + Personalization`, `model/FocusModels`.
- **Home layout foundation:**
  - `data/model/HomeLayoutMode.kt` — `LIST` (default), `ICON_GRID`, `FOLDERS`; columns clamped 3–5.
  - `HomePrefs` + `PrefsRepository` keys/setters: `homeLayoutMode`, `gridColumns`, `showAgendaHeader`, `showWeatherHeader`, `showFocusDigest`, `showFocusProfilesBar`. All are in `BackupSetting.all`.
  - Settings → Home → **Home style** selector and column picker.
  - `ui/home/HomeLayouts.kt` renders Icon Grid and Folders; List keeps upstream behavior. Gestures, modals, folders, shortcuts, badges, and Work/Private handling are shared.
  - Tests: `HomeLayoutModeTest`, preference persistence/clamping in `PrefsRepositoryTest`, backup round-trip in `LauncherBackupTest`.
- **Latest completed verification:** `:app:testDebugUnitTest`, `:app:lintDebug`, and `:app:assembleDebug` passed together using the plan's JDK 21 setup. `python3 scripts/check-string-keys.py` passed across the six resource sets. Lint initially found Bluetooth permission checks and a missing coarse-location declaration; those were fixed before the successful run. The release build was started but interrupted before completion, so there is no verified release APK or release merged-manifest inspection yet.
- **Current worktree note:** All phases are implemented. Phase 4 adds Settings → Context triggers (list/add/delete/enable, permission and Pro states), a WorkManager periodic fallback alongside the inexact alarm, and reconciliation/tile-state tests. Phase 5 wires digest pruning on entitlement downgrade and adds listener/state/backup tests. Phase 6 adds agenda header states, a `WeatherProvider` interface with an always-`null` Breezy provider (weather toggle disabled until a production contract exists), and a backed-up header style choice. Phase 7 docs, lint, debug and release builds are verified; only commit/push remain.

### Where to begin next

Start with **Phase 4d: Settings → Context triggers** in `/data/Documents/GitHub/TrellisLauncher`.

1. Read `AGENTS.md`, `CLAUDE.md`, this plan, then inspect `ContextTriggerRepository.kt`, `ContextTriggerEngine.kt`, `ContextTriggerEvaluator.kt`, `FocusProfileRepository.kt`, `SettingsScreen.kt`, `SettingsSections.kt`, and `SettingsViewModel.kt`.
2. Add a trigger-management Settings destination with list/add/delete/enable controls, trigger type input (schedule `HH:mm`, Wi-Fi SSID, Bluetooth MAC), target Focus profile selection, and permission/pro-lock states. Use explicit OS permission requests and preserve the existing lowest-trigger-ID conflict rule.
3. Add/update localized strings in all six resource sets and tests for the settings state plus engine reconciliation and tile cycling. Do not add exact-alarm access or `INTERNET` permission. Decide whether the current inexact AlarmManager fallback satisfies the product requirement or whether a unique WorkManager fallback is required; the current implementation has no WorkManager worker.
4. Then finish Phase 5 test coverage and retention/downgrade behavior, Phase 6 header styling and weather decision, and Phase 7 release/docs checks. Re-run the full verification command only after those gaps are closed.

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
6. **Scope of Pro gating:** keep existing OpenLauncher features free (icon packs, widgets, full-screen home, custom icons, etc.). Gate only Trellis additions: automated context triggers, more than 2 Focus profiles, full digest history, and any explicitly decided Trellis-only extras. `ProFeatures` currently also has helpers that label upstream features as Pro; do not wire those helpers. Audit or remove them before using `ProFeatures` as the source of gates.
7. **Licensing of ported code:** old FocusGrid code is the user's own and may be ported into this GPL-3.0 fork. Do not copy old wallpapers/UI assets unless ownership is confirmed.
8. **Documentation is continuous:** update `AGENTS.md`, `CLAUDE.md`, README, and privacy docs alongside each feature that changes them, not only at release time.

---

## Toolchain (verified)

- Local build must use the full JDK 21 at `/home/sachin/jdk21/jdk-21` (the machine's `/usr/lib/jvm/java-25-openjdk` is JRE-only, and system JDK 27 breaks MockK). CI may use a full JDK 25.
- Android SDK: `/home/sachin/Android/Sdk`, with `platforms;android-37.0` and `build-tools;37.0.0` installed (`android-37` is **not** a valid package name). `compileSdk 37`, `targetSdk 36`, `minSdk 26`.
- Wrapper only: `./gradlew --no-daemon`.

```bash
cd /data/Documents/GitHub/TrellisLauncher
export JAVA_HOME=/home/sachin/jdk21/jdk-21
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME=/home/sachin/Android/Sdk
export ANDROID_SDK_ROOT=/home/sachin/Android/Sdk
./gradlew --no-daemon :app:testDebugUnitTest
./gradlew --no-daemon :app:assembleDebug
```

---

## Phase dependency order

Phases are reordered so that each phase's dependencies are satisfied before it starts:

| Phase | Depends on | Reason |
|-------|-----------|--------|
| 1. Finish Home experience | — | Toggles already persisted; no new data |
| 2. Pro entitlement (minimal) | — | Entitlement interface + dev unlock; needed by 3, 4, 5 |
| 3. Focus profiles | 1, 2 | Profile bar needs toggle wired (1); Pro gate needs entitlement (2) |
| 4. Context triggers | 2, 3 | Triggers target profiles (3); Pro gate needs entitlement (2) |
| 5. Notification filtering + digest | 2, 3 | Digest stores profileId (3); Pro gate for full history (2) |
| 6. Agenda + weather header | 1 | Header slots already exist from Phase 1 |
| 7. QA, docs, release | all | Final verification |

---

## Remaining work

### 1. Finish the Home experience

The layout switch exists; complete the simple Settings toggles and shared chrome.

1. **Settings toggles:** add switches for `showAgendaHeader`, `showWeatherHeader`, `showFocusDigest`, `showFocusProfilesBar` in the Home settings section (plain switches next to Home style; defaults remain `false`).
   - **Rule for unavailable features:** each toggle is always visible. When the feature it controls is not yet implemented, the toggle is shown in a **disabled** state with a short explanation (e.g. "Requires Focus profiles"). A feature's implementation re-enables it. This avoids hidden/unhidden logic and gives users a preview of what's coming.
2. **Shared header/digest/profile slots:** place header, profile bar, and digest card in a shared slot above the layout content in `HomeScreen` so List / Icon Grid / Folders all get them without duplicating gesture/controller code.
3. **Layout parity audit:** verify widgets, folders/popups, favorites ordering, swipe gestures, hidden apps, search, long-press modals, and Work/Private isolation work in all three modes. Extract a `HomeListLayout` only if it reduces duplication without changing upstream behavior.
4. **Translations:** add the new Home-style/grid/toggle strings to `values-el`, `values-es`, `values-fi`, `values-it`, `values-pt-rBR` (or add English keys consistently with the upstream translation convention).
5. **Tests to add/update:**
   - Update `data/model/HomeLayoutModeTest`, `data/repository/PrefsRepositoryTest`, and `data/backup/LauncherBackupTest` for layout modes, defaults/persistence, and backup round-trip.
   - Add `ui/home/HomeLayoutSelectionTest` for layout selection and preservation of layout-independent state.
   - Update `ui/home/HomeViewModelTest`, `HomeViewModelFolderTest`, and `HomeViewModelWidgetTest` for shared behavior where applicable.
   - Add `scripts/check-string-keys.py` to check that each new key exists in all six locale resource files.

**Slices:**
- 1a: Settings toggles (4 switches, disabled states, strings in all locales).
- 1b: Shared header/profile/digest slots in HomeScreen (composable slot functions, no feature logic yet).
- 1c: Layout parity audit + translations + tests.

Acceptance: switching modes updates Home immediately, persists, round-trips through backup, and no existing Home behavior regresses in any mode. Toggles are visible in Settings with correct disabled/enabled state.

### 2. Pro entitlement (minimal)

Provides the `ProStatus` interface and local developer implementation that Phases 3–5 gate against. No Play Billing wiring.

1. **Data model:** add only `dev_pro_unlock` (Boolean) to `PrefsRepository`, toggled by the user in Settings → Pro card. Exclude it from `BackupSetting.all` with a comment and test because it is a device-local entitlement. Do not add a persisted `play_pro_entitled` flag before a real billing source exists; leave a future billing-backed entitlement as an implementation of the repository interface.
2. **Entitlement repository:** Hilt `@Singleton` `EntitlementRepository` exposing:
   - `val isPro: Flow<Boolean>` — effective Pro from currently available entitlement sources (the developer unlock in this phase).
   - `val isProState: StateFlow<Boolean>` — synchronous snapshot.
   - `suspend fun setDevProUnlock(enabled: Boolean)`.
3. **Gating contract:** `ProFeatures` is pure policy for Trellis additions only. The entitlement repository feeds it. Keep gates only for profiles above two, automated triggers, and full digest history. Remove or stop using the current pin-count, icon-pack, widget, custom-icon, and full-screen-home Pro gates; they contradict the product rule that existing OpenLauncher features stay free.
4. **Settings UI:** a **Pro card** in Settings (under a new `PRO` category or inside `SYSTEM_AND_BACKUP`) showing:
   - Current status: "Free" or "Pro (Developer unlock)".
   - Feature list: unlimited profiles, automated triggers, full digest history.
   - **Developer / Sideload Pro Unlock** switch (clearly labelled as local, not a purchase).
   - No billing purchase UI.
5. **Tests to add/update:** add `data/repository/EntitlementRepositoryTest` for default Free state and reactive developer toggle; update `data/repository/PrefsRepositoryTest` for the flag default/persistence; update `data/backup/LauncherBackupTest` to prove the flag is neither exported nor restored; update `trellis/pro/ProFeaturesTest` for Free/Pro boundaries on profile count, triggers, and digest history, and remove obsolete assertions that icon packs, widgets, custom icons, status-bar visibility, or pin count are Pro-gated.

**Slices:**
- 2a: PrefsRepository keys + EntitlementRepository + backup exclusion test.
- 2b: Settings Pro card UI + switch.
- 2c: Pro prompt dialog composable (used by later phases).

Acceptance: free flows work; dev toggle flips `isPro` immediately; no billing purchase UI or unused Play entitlement preference appears; the developer flag is excluded from backup; existing OpenLauncher features remain free.

### 3. Focus profiles (Room migration v11 → v12)

#### Data model

**`focus_profiles` table:**

| Column | Type | Notes |
|--------|------|-------|
| `id` | INTEGER PK AUTOINCREMENT | |
| `name` | TEXT NOT NULL | User-visible label |
| `accentHex` | TEXT NOT NULL | `#RRGGBB`, validated on write |
| `dimAmount` | REAL NOT NULL | 0.0–1.0, wallpaper dim alpha |
| `filterNotifications` | INTEGER NOT NULL | Boolean (Room stores as INTEGER) |
| `isBuiltIn` | INTEGER NOT NULL | Seeded Personal/Work are true |
| `orderIndex` | INTEGER NOT NULL | Display order |

**`focus_profile_apps` table:**

| Column | Type | Notes |
|--------|------|-------|
| `profileId` | INTEGER NOT NULL | Logical reference to `focus_profiles.id`; no FK constraint, matching existing pattern |
| `appKey` | TEXT NOT NULL | `"$packageName|$userSerialNumber"`, never Private Space |
| `isPinned` | INTEGER | Nullable Boolean |
| `isHidden` | INTEGER | Nullable Boolean |
| `swipeUpActionUri` | TEXT | Nullable URI string |
| | | PRIMARY KEY(`profileId`, `appKey`) |

**Deletion behavior:** there is no Room foreign-key cascade in this schema. `FocusProfileRepository.deleteProfile` performs an application-managed transaction: delete its `focus_profile_apps` rows (and, in later schema versions, associated triggers/digest rows), delete the profile, then reassign the active profile if needed. Prevent deleting the final profile.

**Index:** `CREATE INDEX IF NOT EXISTS index_focus_profile_apps_profileId ON focus_profile_apps(profileId)` for efficient per-profile queries; match the current Room entity annotation.

**Seeding:** `MIGRATION_11_12` creates both tables and inserts two rows for existing installs:
- Personal: `name='Personal'`, `accentHex='#FFB300'`, `dimAmount=0.25`, `filterNotifications=0`, `isBuiltIn=1`, `orderIndex=0`.
- Work: `name='Work'`, `accentHex='#3B82F6'`, `dimAmount=0.30`, `filterNotifications=0`, `isBuiltIn=1`, `orderIndex=1`.

Fresh installs do not run `MIGRATION_11_12`, so add an idempotent database-creation or repository-initialization seeder that inserts these same defaults when the profile table is empty. Migrations run once as part of the version transition; the fresh-install seeder must be safe to call repeatedly.

**Active profile:** persisted in `PrefsRepository` as `active_focus_profile_id` (Int, default null → resolves to first profile by order_index). Exclude this key from `BackupSetting.all` with a comment and backup test: profile rows are not backed up, so an integer ID restored on another install could refer to a different or missing profile.

#### Implementation

1. **Database:** the current worktree declares v12 and contains the two profile entities/DAOs; `MIGRATION_11_12` is now present and registered in `di/AppModule.kt`. Validate the migration SQL against the Room schema and existing data. Add the missing fresh-install seeder. Do not bump the version again for this phase.
2. **Repository:** Hilt `@Singleton` `FocusProfileRepository` with:
   - `observeProfiles(): Flow<List<FocusProfileEntity>>`
   - `getProfile(id: Int): FocusProfileEntity?`
   - `upsertProfile(profile: FocusProfileEntity): Int` (returns id)
   - `deleteProfile(id: Int)` (cascade deletes, reassigns active)
   - `observeProfileApps(profileId: Int): Flow<List<FocusProfileAppEntity>>`
   - `getProfileAppOverride(profileId: Int, appKey: String): FocusProfileAppEntity?`
   - `setProfileAppOverride(profileId, appKey, isPinned, isHidden, swipeUpActionUri)`
   - `resolveActiveProfile(): FocusProfileEntity?` — reads `activeFocusProfileId` from prefs, falls back to first profile if missing/deleted.
   - `setActiveProfile(id: Int)` — writes to prefs.
3. **PrefsRepository:** add `ACTIVE_FOCUS_PROFILE_ID` key, `activeFocusProfileId` in `HomePrefs`, and setter. Deliberately omit it from `BackupSetting.all` as described above.
4. **Home integration:** profile bar in shared slot when `showFocusProfilesBar` is on. Chips show accent dot + name. Tapping switches profile. Active profile's accent/dim apply. Per-profile hidden/pinned filtering layered on top of existing favorites.
5. **Settings → Focus profiles:** list/edit/delete. Free max 2 (via `ProFeatures.canCreateProfile`), Pro unlimited. Edit dialog: name, accent hex (validated `#RRGGBB`), dim slider 0.0–1.0, notification-filter toggle. Cannot delete last profile. App rules editor per profile.
6. **Tests to add/update:**
   - Add `data/db/Migration11To12Test` for v11 upgrade, schema shape, and preservation of existing tables/data.
   - Add `data/db/ProfileDaoTest` for CRUD and per-profile/per-user isolation.
   - Add `data/repository/FocusProfileRepositoryTest` for upgrade/fresh-install seeding, idempotence, last-profile protection, active-profile fallback, deletion, and Pro downgrade.
   - Add `trellis/model/FocusProfilePolicyTest` for validation, override precedence, and Private Space exclusion.
   - Update `data/repository/PrefsRepositoryTest` for active-profile preference behavior and `data/backup/LauncherBackupTest` to prove active profile ID is excluded.
   - Update every existing migration test that registers a migration chain to include `MIGRATION_11_12`; retain focused migration tests and add a full v5→v12 upgrade test if no single end-to-end chain test exists.

**Slices:**
- 3a: Room entities + DAOs + migration v11→v12 + migration test.
- 3b: FocusProfileRepository + PrefsRepository active profile + backup.
- 3c: Home profile bar (shared slot integration).
- 3d: Settings Focus profiles UI (list, add, edit, delete).
- 3e: Per-profile app overrides (hidden/pinned filtering on Home).

Acceptance: Personal and Work are seeded exactly once on both fresh installs and v11 upgrades; Room’s v12 schema matches the migration; switching changes filtering/dim/accent/filter flag; deletion and Pro downgrade degrade safely; every migration-chain test reaches v12.

### 4. Context triggers + Quick Settings tile

#### Trigger data model

**`context_triggers` table:**

| Column | Type | Notes |
|--------|------|-------|
| `id` | INTEGER PK AUTOINCREMENT | |
| `profile_id` | INTEGER NOT NULL | Target Focus profile |
| `trigger_type` | TEXT NOT NULL | `"schedule"`, `"wifi_ssid"`, `"bluetooth"` |
| `trigger_value` | TEXT NOT NULL | SSID string, MAC address, or schedule spec |
| `is_enabled` | INTEGER NOT NULL | Boolean |

**Deletion behavior:** the profile repository transaction deletes triggers targeting the profile; do not rely on a database FK cascade unless the schema is changed to add and test one.

#### Trigger semantics

- **Schedule:** `trigger_value` is one local wall-clock time in the `HH:mm` format already supported by `ContextTriggerEvaluator`. A matching minute is a trigger event; the periodic fallback may use a bounded recent-minute window to recover after process delay. Re-evaluate after clock/time-zone changes. Do not describe this as a `ScheduleLogic` spec unless the model and evaluator are deliberately expanded to support windows or weekday rules.
- **Wi-Fi SSID:** `trigger_value` is the target SSID string. Matched against `ConnectivityManager` current network capabilities.
- **Bluetooth:** `trigger_value` is the target device MAC address. Matched against `BluetoothManager.getConnectedDevices`.
- **Conflict resolution:** match the existing evaluator: among all matching enabled triggers, the lowest stable trigger ID wins, regardless of trigger type. If none match, leave the active profile unchanged. Manual profile selection remains active until a later evaluation finds a matching trigger. This rule requires no event-history field and behaves the same after process restart.
- **Failure states:**
  - No permissions → trigger is shown as "disabled" in Settings with a permission request action. Evaluation skips it silently.
  - SSID/Bluetooth unavailable (airplane mode, no devices) → evaluation returns no match; no crash.
  - Profile target deleted → trigger is cascade-deleted.
  - Pro-only profile targeted while locked → trigger is skipped during evaluation; Settings shows a Pro prompt.

#### Engine design (required behavior, candidate mechanisms)

**Required behavior:**
- Evaluate triggers when: app starts, Wi-Fi state changes, Bluetooth device connects/disconnects, a scheduled time is reached, or triggers/Pro state change.
- Switch the active profile when a trigger matches.
- Degrade gracefully when permissions or providers are missing.

**Candidate mechanisms** (adjust as needed for Android background limits):
- Wi-Fi: `ConnectivityManager.NetworkCallback` + current capabilities check.
- Bluetooth: `BroadcastReceiver` for `ACTION_ACL_CONNECTED`/`ACTION_ACL_DISCONNECTED` + `BluetoothManager.getConnectedDevices`.
- Schedule: inexact repeating `AlarmManager` alarms (no exact-alarm permission).
- Fallback: 15-minute periodic WorkManager with unique work name and `ExistingPeriodicWorkPolicy.KEEP`.

#### Implementation

1. **Room:** add `ContextTriggerEntity` + `ContextTriggerDao` in `MIGRATION_12_13`. Profile tables are already the v12 schema in the current worktree; do not condition the version path on release timing.
2. **Engine:** Hilt `@Singleton` `ContextTriggerEngine` owning its scope, started from app init.
3. **Receiver/worker/tile:** `TriggerReceiver` (`exported=false`, `goAsync()` + `finally { pendingResult.finish() }`); `TriggerEvaluationWorker`; `FocusTileService` cycling allowed profiles (skip Pro-only when locked, label ~14 chars, update on profile change).
4. **Manifest:** `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `ACCESS_FINE_LOCATION`, `NEARBY_WIFI_DEVICES`, `BLUETOOTH` (maxSdk 30), `BLUETOOTH_CONNECT`; exported tile service with `BIND_QUICK_SETTINGS_TILE`; non-exported receiver. Zero `INTERNET`.
   - Add the WorkManager dependency if the periodic fallback is retained; it is not currently present in the app dependencies. Keep the fallback optional if event-driven scheduling is sufficient.
5. **Settings → Context triggers:** list/add/delete/enable. Type picker (Schedule / Wi-Fi / Bluetooth). Target profile picker. Permission request from explicit user action. Disabled state when missing. Pro prompt when locked.
6. **Tests to add/update:** update `trellis/trigger/ContextTriggerEvaluatorTest` for lowest-ID conflict resolution, no-match behavior, unavailable context, Pro lock, and delayed schedule window; update `trellis/schedule/ScheduleLogicTest` only for schedule behavior that actually uses `ScheduleLogic`; add `data/db/Migration12To13Test`, `data/repository/ContextTriggerRepositoryTest`, `trellis/trigger/TriggerReconciliationTest`, `service/TriggerEvaluationWorkerTest`, and `service/FocusTileStateTest` for schema/cascade, CRUD, recovery, worker scheduling, and tile cycling. Update the full migration chain through v13.

**Slices:**
- 4a: Room entity + DAO + `MIGRATION_12_13`.
- 4b: ContextTriggerEngine + receiver + worker.
- 4c: FocusTileService.
- 4d: Settings triggers UI.
- 4e: Tests.

Acceptance: no crashes without permissions/providers; with permitted context, Wi-Fi/Bluetooth/schedule events switch to the lowest-ID matching enabled trigger’s profile; no match leaves the active profile unchanged; tile cycles only currently allowed profiles; alarms are inexact and fallback work is unique/`KEEP`; no exact-alarm or `INTERNET` permission is added.

### 5. Notification filtering + Focus Digest

#### Privacy and lifecycle rules

**Stored data per digest entry:** `package`, optional app label, `title`, `text`, `postedAt`, `profileId`. Minimal metadata only.

**Retention policy:**
- **Cap:** maximum 200 entries (Pro) or 50 entries (free) in the digest table. Oldest entries are pruned on insert and immediately after an entitlement downgrade when the applicable cap is exceeded.
- **Dismissal:** a digest entry is a history record, not a mirror of the system notification list. Do not delete it when the filtered notification is cancelled by Trellis or later dismissed from the system shade; delete only on explicit Clear, profile deletion, or retention pruning.
- **Profile deletion:** cascade — deleting a profile removes its digest entries.
- **Filtering turned off:** existing entries remain (they're history); no new entries are added.
- **Backup:** digest is **excluded** from backups (device-local, like search history).

**Failure handling:** if storing a digest record fails (Room error), the notification is **not** cancelled — filtering must not lose notifications. The cancel happens only after a successful insert.

#### Implementation

1. **Data:** add `digest_notifications` in `MIGRATION_13_14` after profiles (v12) and triggers (v13). DAO: observe, insert/upsert, clear, count, and prune. Use application-managed transactional deletion when a profile is removed, consistent with the profile tables’ no-FK schema.
2. **Filter policy:** pure `NotificationFilterPolicy` (reuses ported `DaySummary` helpers). Filter only non-essential notifications when active profile has `filterNotifications=true`:
   - Never filter: ongoing, foreground-service, group-summary.
   - Exempt categories: call, alarm, event, reminder, transport, service, progress, navigation, stopwatch.
   - Then: store metadata → `cancelNotification(key)`.
3. **Service:** extend `MediaNotificationListener` to delegate to media/preview handling + filter/digest. Handle missing Notification Access gracefully.
4. **UI:** `showFocusDigest` card on Home: today's count, Enable button (opens `Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS` when access is off), Open digest sheet, Clear button. Free shows latest 5; Pro shows all (via `ProFeatures.visibleDigestItems`).
5. **Tests to add/update:** add `data/notification/NotificationFilterPolicyTest`, `data/db/Migration13To14Test`, `data/db/DigestNotificationDaoTest`, `service/FocusDigestListenerLogicTest`, and `ui/home/FocusDigestStateTest`; update `data/backup/LauncherBackupTest` to prove digest rows never export or restore; update the full migration chain through v14. Cover policy exemptions, profile opt-in, persist-before-cancel failure behavior, row caps/pruning, profile deletion, free five-item view, Pro history view, and missing Notification Access.

**Slices:**
- 5a: Room entity + DAO + migration + backup exclusion.
- 5b: NotificationFilterPolicy (pure) + tests.
- 5c: MediaNotificationListener delegation + digest storage.
- 5d: Home digest card UI + digest sheet.
- 5e: Tests.

Acceptance: access off → no crash and enable path works; filtering only cancels/stores intended notifications; digest persists locally but never appears in backups; media/previews stay in-memory.

### 6. Agenda header, weather, and header styling

1. **Agenda:** reuse existing `data/calendar/` repository/permission flow and hidden-calendar preferences; add compact header states controlled by `showAgendaHeader` (Loading, PermissionRequired with Allow action, Empty, Upcoming with time/location).
2. **Weather:** keep zero `INTERNET`. Contract research found Breezy Weather's content provider is still experimental and its [announcement](https://github.com/breezy-weather/breezy-weather/discussions/2089) says it is available in debug builds only. Keep the user-facing feature disabled until Breezy documents a production-supported contract, including package/provider, permission/export rules, and response schema. Do not ship against an unstable contract.
   - **Provider interface:** `WeatherProvider` with `suspend fun getCurrentWeather(): WeatherNow?`.
   - **Breezy Weather companion contract:** implement only the provider or other IPC mechanism verified in the companion contract. Return `null` if the companion is absent, sharing is disabled, access is denied, or its response is invalid.
   - **Unavailable state:** weather toggle is off/disabled with a short explanation ("Requires Breezy Weather companion app").
   - No network call, no disk cache, no location lookup in Trellis. Use ported `WeatherCode`/`WeatherNow` mapping.
3. **Header style:** add a small style choice for the clock/date/weather header reusing existing `ClockStyle`/theme utilities and `HomePrefs` (add settings + backup entries if persisted). No new icon dependency; use XML vectors if needed.
4. **Settings:** switches for agenda/weather and header style, backed by `HomePrefs` + `BackupSetting.all`. (Phase 1 added the toggles; this phase wires the features behind them.)
5. **Tests to add/update:** update `data/calendar/CalendarRepositoryTest` and `GlanceMergerTest`; add `ui/home/AgendaHeaderStateTest`, `trellis/weather/WeatherProviderResultTest`, and `data/model/HeaderStyleTest`; update `trellis/weather/WeatherCodeTest`, `HomeMoodTest`, `PrefsRepositoryTest`, and `LauncherBackupTest` if the new style is persisted. Cover permission denial/revocation, no events, upcoming events, companion absent/incompatible/malformed responses, and no network fallback. Run the locale key checker for new strings.

**Slices:**
- 6a: Agenda header states + wiring.
- 6b: Weather provider interface + Breezy integration + disabled state.
- 6c: Header style choice + Settings.
- 6d: Tests.

Acceptance: permission denied or no calendar → graceful agenda card; weather unavailable/companion missing → clean disabled state; merged manifest still has no `INTERNET`.

### 7. QA, docs, release

1. **Documentation (should already be updated per-feature; verify and finalize):**
   - `AGENTS.md`, `CLAUDE.md`: Focus Digest storage, zero-INTERNET weather, Focus profiles, release commands.
   - `README.md`: feature list, privacy summary.
   - `CHANGELOG.md`: release notes.
   - `docs/privacy-policy.html`: Focus Digest disclosure, weather companion note.
   - Translated `strings.xml` files key-complete across all six locales.
2. **Verification:**
   ```bash
   ./gradlew --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease -PdebugSignRelease=true --stacktrace
   ```
   `-PdebugSignRelease=true` allows a local release build when untracked `key.properties` is absent; omit it only when testing the configured release key. Inspect the release manifest for permissions (no `INTERNET`), exported services/receiver flags, and signing. Release APK: `app/build/outputs/apk/release/app-release.apk`.
3. **GPL-3.0 compliance:** `LICENSE`, `NOTICE`, source availability, no upstream trademarks used as product branding.
4. **Release procedure** (separate from product acceptance):
   - Commit logically on `main`, push to `origin`; never push to `upstream`.
   - Optionally rename the GitHub repository from `FocusGridLauncher` to a Trellis name and update remotes/docs.
   - Follow the release process in `CLAUDE.md` (bump version, tag, etc.).

---

## Remaining acceptance checklist

- [x] Home style List / Icon Grid / Folders works with shared header/digest/profile slots and Settings toggles; all new strings present across the six locales.
- [x] Pro entitlement: dev toggle flips gating; flags excluded from backup; no billing UI.
- [x] Focus profiles (Personal/Work) seeded, switchable, per-profile overrides applied, settings editor + validation, migration test green.
- [x] Context triggers (Wi-Fi/Bluetooth/schedule) + 15-min fallback + QS tile work and degrade gracefully; inexact alarms and unique KEEP work only. Settings management UI, WorkManager fallback, and engine/reconciliation/tile-state tests implemented.
- [x] Notification filtering + opt-in digest works; media/previews stay in-memory; digest excluded from backups and documented. Listener/state tests and downgrade pruning wired in `OpenLauncherApp`.
- [x] Agenda header + optional Breezy weather work with graceful disabled states; merged manifest has no `INTERNET`. Agenda header states wired; weather provider returns `null` until a production-supported companion contract exists; header style selection implemented. Release merged-manifest inspected: no `INTERNET`.
- [x] Final QA and release: `:app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease -PdebugSignRelease=true` passed (97 suites, 495 tests, 0 failures); locale key checker passed; release APK at `app/build/outputs/apk/release/app-release.apk`.

**Test invocation:** for a focused phase run `./gradlew --no-daemon :app:testDebugUnitTest --tests '<fully.qualified.TestClass>'` once per named class, followed by `./gradlew --no-daemon :app:assembleDebug`. Run the locale check with `python3 scripts/check-string-keys.py`. In Phase 7 run the complete verification command above. Update every existing migration test that registers a migration chain through v14, not only the newest migration test.
