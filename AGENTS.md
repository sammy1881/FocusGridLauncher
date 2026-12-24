# AGENTS.md — Trellis Launcher (OpenLauncher fork)

## Repo state & identity

- Active repo: `/data/Documents/GitHub/FocusGridLauncher`; `origin` = `sammy1881/FocusGridLauncher` (fork), `upstream` = `bonfiglioalessio/openLauncher` (base `ff7b3c9`, GPL-3.0). Never push to `upstream`; GitHub repo is still named `FocusGridLauncher`.
- Old `/data/Documents/GitHub/MinLauncher` is a **superseded read-only reference** (old manual-DI app). Never copy its `AppContainer`/screens/keystore/APK assets; port logic only. Never inspect/copy the proprietary Niagara APK.
- App label is **Trellis**; `applicationId = "io.github.sammy1881.trellis"` (`versionCode 33`, `versionName 2.0.0-trellis.0`). Kotlin namespace/source package intentionally stays `io.github.bonfiglioalessio.openlauncher`; Trellis-only ported logic lives under `.../trellis/`.
- Read `IMPLEMENTATION_PLAN.md` for current status and remaining phases. Keep `CLAUDE.md` aligned with this file. Preserve `LICENSE`, `NOTICE`, and GPL-3.0 attribution.
- No `INTERNET` permission: weather must stay an optional Breezy/companion integration, never a network call or added permission. Keep the merged manifest free of `INTERNET`.

## Commands

Local machine requires a full JDK 21 (JDK 25 at `/usr/lib/jvm/java-25-openjdk` is JRE-only; system JDK 27 breaks MockK):

```bash
cd /data/Documents/GitHub/FocusGridLauncher
export JAVA_HOME=/home/sachin/jdk21/jdk-21
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME=/home/sachin/Android/Sdk
export ANDROID_SDK_ROOT=/home/sachin/Android/Sdk
./gradlew --no-daemon :app:testDebugUnitTest
```

- Single test class: `./gradlew --no-daemon :app:testDebugUnitTest --tests "io.github.bonfiglioalessio.openlauncher.trellis.pro.ProFeaturesTest"`.
- Other checks: `:app:lintDebug`, `:app:assembleDebug`, `:app:assembleRelease` (`app/build/outputs/apk/release/`). Release is signed only if untracked `key.properties` exists; use `-PdebugSignRelease=true` for a debug-signed local release build. Never commit keystores or `local.properties`.
- SDK is `/home/sachin/Android/Sdk`; packages are `platforms;android-37.0` and `build-tools;37.0.0` (there is no `android-37` package). First Gradle run downloads dependencies; allow long timeouts.
- No emulator/system image is set up by default. Never grant Notification Access or other permissions via `adb` workarounds; test through OS flows.
- If `rm -rf` is permission-rejected in this environment, use `find <dir> -delete`.

## Architecture facts that change how you edit

- Single `:app` module; Hilt + Compose Material 3 + Room/KSP + DataStore + Navigation Compose. Do **not** reintroduce manual DI. Toolchain: Gradle 9.7.1, AGP 9.3.2, Kotlin 2.4.10, `compileSdk 37`, `targetSdk 36`, `minSdk 26`, Java target 21. Keep `org.jetbrains.kotlin.android` unapplied and no `kotlinOptions {}` (AGP 9); `compileOptions` drives the target.
- **Home layouts and slots:** `HomeLayoutMode` (`LIST` default, `ICON_GRID`, `FOLDERS`) keeps shared gestures, modals, search, drawer, folders and Work/Private handling. Shared Home slots host the Focus profile bar and digest. Agenda visibility controls the upcoming-event card; the weather toggle remains disabled until a supported companion contract is available. Never delete favorites/folders when layout changes.
- **Prefs/backup:** every new persisted preference must be added to `BackupSetting.all` (or deliberately excluded with a comment) plus backup/prefs tests. Never export search history, notifications, widget IDs, or Private Space apps.
- **`trellis/` ported logic:** pure Kotlin/JVM only, unit tested; `trellis/model/FocusModels.kt` is still plain Kotlin (not Room entities). `ProFeatures` comments from old FocusGrid mention upstream features as Pro, but product rule: keep existing OpenLauncher features free (icon packs, widgets, full screen, custom icons); gate only Trellis additions (triggers, >2 Focus profiles, full digest history, and explicitly decided extras). Audit before wiring gates.
- **Room DB:** current version is 14 (`OpenLauncherDatabase`); Focus profile, context-trigger and digest tables are added by migrations 11→12, 12→13 and 13→14. Any schema change needs an explicit `Migration` and a Robolectric migration test; update the full chain tests in `data/db/`.
- **Work/Private isolation:** app/favorite keys are `"$packageName|$userSerialNumber"`; enumerate via `LauncherApps` + profiles, never `PackageManager.queryIntentActivities`. Private Space apps are never persisted (favorites, history, shortcuts, backups) and are excluded while locked. Legacy favorites query treats `userHandleString = ''` as `'0'` only for profile `'0'`.
- **Performance invariants:** `AppInfo` stays metadata-only; icons only via bounded `AppIconCache`/`ShortcutIconCache`. Never add `material-icons-extended`; add XML vector drawables. Never put `CompositingStrategy.Offscreen` + `BlendMode.DstIn` on full-screen LazyColumn layers. Read animation/scrub state only inside `graphicsLayer {}` lambdas, and keep `HomeScreen` system-bar `DisposableEffect` keyed on search mode only (no WindowManager IPC during scrubbing). Preserve existing A–Z scrub and edge-back gesture invariants in `AlphabetOverlay`/`NiagaraWaveRail`.
- **Notifications:** `MediaNotificationListener`/`NotificationPreviewStore` keep previews in RAM. The opt-in Focus Digest stores minimal filtered notification metadata in Room, excluded from backups and removed by explicit clear, profile deletion, or retention pruning. Never log or send this data. Keep README and privacy disclosures aligned.
- **Core-only Material Icons:** `combinedClickable` needs `@OptIn(ExperimentalFoundationApi::class)`. Wrap all Android APIs (`LauncherApps`, `WallpaperManager`, `AlarmManager`, Bluetooth/Wi-Fi, calendar, providers, widgets) in try/catch including `SecurityException`.
- **Localization:** strings live in `values`, `values-it`, `values-es`, `values-pt-rBR`, `values-el`, `values-fi`. New keys belong in all six files (or follow the upstream convention if intentionally untranslated). Never add language booleans or hardcoded date-word lists in Kotlin; see `translate-guide.md`.

## Testing & build gotchas

- JVM tests run against Android stubs unless using Robolectric: keep pure logic tests (`trellis/`, parsers, prefs, backup mapping, theme) free of Android framework calls. Never call `XmlPullParser` methods in plain JVM tests (stubs throw `Stub!`); use string-based parser tests.
- Existing test patterns: `PrefsRepositoryTest` creates a temp DataStore file; backup tests exercise `BackupSetting.all` round-trips; Room/migration tests use Robolectric in `data/db/`.
- Do not hardcode test counts in docs/AGENTS; run `:app:testDebugUnitTest` after changes.
