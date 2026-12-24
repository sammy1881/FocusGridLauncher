# CLAUDE.md — Trellis Launcher (OpenLauncher fork)

This file provides quick-reference instructions for Claude Code and other agents. **Read [`AGENTS.md`](AGENTS.md) first** — it is the canonical engineering guide covering the full architecture map, performance/UX invariants, Work Profile isolation rules, and Room database rules.

## Critical Build Rules (Do Not Skip)

- **Identity**: Trellis Launcher, `applicationId = "io.github.sammy1881.trellis"` (source package temporarily stays `io.github.bonfiglioalessio.openlauncher`; Trellis-only code under `trellis/`). Keep GPL-3.0 `LICENSE`/`NOTICE` and zero `INTERNET` permission.
- **Toolchain**: Gradle `9.7.1`, AGP `9.3.2`, Kotlin `2.4.10`, JDK 25 where available (this Linux machine uses Temurin 21 at `/home/sachin/jdk21/jdk-21` because `/usr/lib/jvm/java-25-openjdk` is JRE-only), `compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`, Java/Kotlin language level `21`.
- **Pin a full JDK** for every Gradle invocation:

  ```bash
  export JAVA_HOME=/home/sachin/jdk21/jdk-21   # or a full JDK 25 where available
  export PATH="$JAVA_HOME/bin:$PATH"
  export ANDROID_HOME=/home/sachin/Android/Sdk
  cd /data/Documents/GitHub/FocusGridLauncher
  ./gradlew --no-daemon <tasks>
  ```

  Do not use JDK 17 (too old), JRE-only `/usr/lib/jvm/java-25-openjdk` (no `javac`), or JDK 26/27 (breaks MockK unit tests at `ClassReader.java:200`).
- **AGP 9**: Do **not** apply `org.jetbrains.kotlin.android` and do **not** add `kotlinOptions {}` (`compileOptions` drives the Kotlin JVM target). Keep `org.jetbrains.kotlin.plugin.compose` applied. Keep `targetSdk` at `36` unless specifically testing Android 17 changes on-device.
- **Localization**: Keep `values/`, `values-it/`, `values-es/`, `values-pt-rBR/`, `values-el/`, and `values-fi/` in sync. Adding a language needs a new `values-<tag>/strings.xml` with `language_supported` set to `true` plus its locale in `localeFilters` (`app/build.gradle.kts`): the picker lists marked locales. Scheduling is explicit by default: the user writes the title and picks the date and time. A future text-based parser may only suggest a date (for example a tappable "Tomorrow 15:00?" chip) and must never rewrite the title or schedule by itself. Keep any date vocabulary in string resources and never add language booleans in Kotlin. Follow [`translate-guide.md`](translate-guide.md).

## Key Commands

- Unit tests: `:app:testDebugUnitTest`
- Android Lint: `:app:lintDebug`
- R8 release APK (~1.7 MB, auto-uses `key.properties` or local debug keystore): `:app:assembleRelease`
- Debug APK: `:app:assembleDebug`
- Signed Play Store bundle: `:app:bundleRelease` (`app/build/outputs/bundle/release/app-release.aab`; mapping & baseline profile are embedded)

## Releases

Uses pragmatic SemVer (`1.X.0` for feature batches, `1.X.Y` for fixes/packaging, `2.0.0` for breaking/major overhauls) and an `## [Unreleased]` section at the top of `CHANGELOG.md`. Every public release gets a lightweight `v`-prefixed git tag (`v<versionName>`):

1. Promote `CHANGELOG.md` `## [Unreleased]` to `## [<versionName>] - YYYY-MM-DD` and add `fastlane/metadata/android/{en-US,it-IT}/changelogs/<code>.txt`.
2. Bump `versionCode` (+1) and `versionName` in `app/build.gradle.kts` (or `just bump <versionName>`).
3. Run `:app:testDebugUnitTest :app:bundleRelease` with JDK 25 before `clean` wipes `app/build/`.
4. Commit as `Bump version to <versionName> (versionCode <code>)`.
5. Push `main`, then `git tag v<versionName> && git push origin v<versionName>`.
6. Release notes come from `scripts/release-notes.sh <tag>`: the `## [<versionName>]` CHANGELOG section plus a Contributors list (maintainer included) built from the PRs merged since the previous tag, and an "Ideas & reports" list crediting the authors of the issues those PRs close (`Closes #N`; maintainer and bots left out). Fix a published release with `just release-notes-publish v<versionName>`.
7. **Pre-releases (`v<version>-rc.1` / `v<version>-beta.1`)**: Any `v`-tag containing `-` publishes a GitHub **Pre-release** (`make_latest: false`), skips `update-fdroid-repo`, and falls back to `## [Unreleased]` notes in `scripts/release-notes.sh` (stable releases ignore pre-release tags when picking the previous tag). Always bump `versionCode` again for the final stable release so pre-release APK testers upgrade in-place.

## Database & Permissions Notes

- Room DB is at **v14** (`favorite_apps` with no foreign keys, `search_history`, `todo_tasks`, `home_folders` + `folder_apps`, `home_shortcuts`, `focus_profiles` + `focus_profile_apps` via `MIGRATION_11_12`, `context_triggers` via `MIGRATION_12_13`, and `digest_notifications` via `MIGRATION_13_14`; `home_folders.placement` stores `FolderPlacement` — home/drawer/both, and nullable `widgetId`/`widgetPackageName`/`widgetUserSerial`/`widgetHeight` store an optional Android widget per folder). Always scope profile queries/deletes by `(packageName, userHandleString)` without cross-profile collisions, and add a Robolectric migration test for any future schema bump. Fresh installs seed Personal and Work profiles idempotently through `FocusProfileRepository.seedIfEmpty()`.
- Zero `INTERNET` permission. Optional Context triggers request Wi-Fi/network, location and Bluetooth permissions; missing grants degrade silently, and Android's OS flow is the only way to grant them.
- Never grant `NotificationListenerService` access or bypass OS checks via ADB; `MediaNotificationListener` and `NotificationPreviewStore` keep notification previews in memory. Focus Digest is the explicit opt-in exception: minimal filtered notification metadata is stored locally in Room, excluded from backups, never logged/sent, and cleared explicitly, by profile deletion, or by retention pruning.
- Pro gating applies only to Trellis additions via `ProFeatures` + `EntitlementRepository` (local developer unlock only, no billing UI; developer unlock and active Focus profile ID are excluded from backups). Existing OpenLauncher features remain free.
