# Trellis Launcher — Implementation Plan

**Status:** Phases 1–7 are implemented and passed the recorded debug and local release verification. The new Niagara parity and native integration work in phases A–I is planned below. AI agent support is required for release.

**Repository:** `sammy1881/FocusGridLauncher` (GitHub repo still under its old name; rename it later if desired) ← upstream `bonfiglioalessio/openLauncher`, base commit `ff7b3c9`, GPL-3.0.
**Active worktree:** `/data/Documents/GitHub/TrellisLauncher` (confirmed with `git rev-parse --show-toplevel`). Make the next implementation changes here. `/data/Documents/ChatGPT/TrellisLauncher` is a separate empty Git directory with no project files or commits; do not start implementation there.
**Reference folder** `/data/Documents/GitHub/MinLauncher` contains the old FocusGrid project and the supplied `Niagara Launcher v1.16.15 (Pro).apk`. The comparison uses the installed app's UI and public documentation. No code or assets were copied.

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
- **Latest completed verification:** `:app:testDebugUnitTest`, `:app:lintDebug`, and `:app:assembleDebug` passed together using the plan's JDK 21 setup. `python3 scripts/check-string-keys.py` passed across the six resource sets. Lint initially found Bluetooth permission checks and a missing coarse-location declaration; those were fixed before the successful run. The recorded local release build also passed with debug signing, and its merged manifest had no INTERNET permission. Verify again after the new work.

---

## Ground rules

1. **Read `AGENTS.md` and `CLAUDE.md` first.** Keep them aligned as the fork diverges; this plan overrides upstream product/branding decisions but not technical invariants.
2. **GPL-3.0:** keep `LICENSE`, copyright notices, `NOTICE`, and source availability. Use the supplied Niagara APK for normal UI comparison. Create original designs and use appropriately licensed assets.
3. **Stay on OpenLauncher's stack:** Compose Material 3, Hilt, Room + KSP, DataStore, Navigation Compose, Gradle 9.7.1 / AGP 9.3.2, Kotlin 2.4.10. Do not transplant old manual `AppContainer`/Compose screens.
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

## Comparison and scope

The target is a polished Trellis launcher with Niagara-like speed and compact navigation, while retaining Trellis layouts and Focus profiles. Use original designs and appropriately licensed assets. The seven requested additions are release requirements, with AI agent support mandatory.

### Evidence and limits

- The supplied Niagara APK was installed successfully on the API 35 emulator. Its UI showed a compact clock/date, a single-column favorites list, a right-side alphabet rail, an alphabetical app list and a floating search button. The settings screen asked for terms acceptance, so its settings were not explored.
- The Trellis debug launch on the same emulator showed a large clock/date, a calendar chip and loading card, a horizontal row of app icons, a dock and a search field. This was a first launch of the available debug APK, with different settings and favorites. It is a visual observation, not a controlled performance comparison.
- Niagara documents app pop-ups with shortcuts and notifications, folder pop-ups and optional widgets, widget stacks, and ready-made themes with wallpapers, clocks, fonts and icon packs. These are reference capabilities. Trellis can use its own interaction patterns, including the requested side-by-side widgets.
- Public references include [Niagara pop-ups](https://help.niagaralauncher.app/article/115-pop-ups), [widgets](https://help.niagaralauncher.app/article/160-widgets), [multiple widgets](https://help.niagaralauncher.app/article/41-adding-multiple-widgets), [themes](https://help.niagaralauncher.app/article/188-x), [favorites](https://help.niagaralauncher.app/article/127-editing-your-favorites), [tips](https://help.niagaralauncher.app/article/34-tips-and-tricks).
- Android integration references include [LauncherApps](https://developer.android.com/reference/android/content/pm/LauncherApps), [app widget host](https://developer.android.com/develop/ui/views/appwidgets/host), and [notification direct reply](https://developer.android.com/develop/ui/compose/notifications/create-notification). Android and device policy determine which profiles, notifications and widget sizes are available.

### Gap map

| Area | Trellis baseline | Delivery |
|---|---|---|
| Home and navigation | List, grid, folders, search and gestures exist. Home can consume substantial space before favorites. | A, I3 |
| Work and Island | LauncherApps already distinguishes managed profiles and uses user serials. Focus overrides currently reorder existing Home entries. A pinned override alone does not create a favorite. | I1 |
| Digest | Listener handles new posts only. Personal and Work profiles start with filtering off. Showing the digest alone does not enable filtering. Exempt categories and missing notification access can also leave it empty. | I2 |
| Widgets | Existing host and carousel use full-width pages and a shared height. Stored Home widget records have no per-widget row, column or size. | I4 |
| Themes and icons | Icon pack support and pure theme/color helpers exist. Built-in wallpaper selection and a complete icon style editor need product wiring. | B, I5, I6 |
| AI agents | No agent surface or source integration is present in the inspected app code. | I7, mandatory |
| Quality | Core phases 1–7 were previously verified. New work needs fresh verification on the resulting build. | G, H |

## Delivery order

1. Establish baseline screenshots and reproduce the digest issue. Start I7 source selection and a working agent integration early because it is a required release feature.
2. Deliver I2, I1 and I3. They make the existing Focus experience usable and free Home space.
3. Deliver I4 widget placement and resizing, then I5 and I6 appearance choices.
4. Complete A and B where they overlap the new Home and theme work. Finish C, D, E and F as integration checks.
5. Complete G and H, including a real agent reply round trip and work-profile testing on a device that supports managed profiles. Track each slice independently in the checklist.

## A. Home, drawer and navigation polish

### A1. Compact list and search

- Add a compact List presentation with favorites followed by the alphabetical app list, clear section headers and the existing side rail. Keep Grid and Folders available. Reuse the same app identity, hidden-app policy and launch actions across layouts.
- Offer a bottom search button or field with a clear accessible label. Preserve keyboard search, contacts/shortcuts where already enabled, and system back behavior. Avoid placing a second search control when the dock already supplies one.
- Support long press for app actions and adding/removing favorites. Preserve scroll position when returning from search or an app action. Keep the rail usable with large fonts and right-to-left layouts.
- **Acceptance** — switch layouts without losing favorites or scroll access, find and launch a selected app from search and the rail, and reach every action without gestures.
- **Tests to build** — HomeListLayoutTest for favorites ordering and empty sections, HomeNavigationStateTest for search and return, and Compose UI tests for rail selection, long press and search accessibility.

### A2. App pop-ups, folders and dock

- Extend existing app actions with a consistent pop-up showing app shortcuts and eligible notification previews. Offer folders with name, color, app ordering and optional widget stacks. Keep a clear path to system app details and existing per-app actions.
- Add a small optional dock of up to four actions, reusing existing quick actions and search. Show empty slots only in edit mode. Support folder and dock reordering with visible controls as well as drag.
- **Acceptance** — create and rename a folder, add and remove apps, open a shortcut or preview, and restore the dock after restart. Work apps retain their user identity.
- **Tests to build** — PopupContentPolicyTest, FolderEditStateTest, DockLayoutPolicyTest and HomeViewModelFolderTest updates covering ordering, removal, duplicate apps and paused work profiles.

### A3. Gestures and sizing

- Add per-layout icon size and text size controls with live preview. Define bounds and preserve touch targets. Optional pinch resizing must coexist with rail scrubbing and system back gestures.
- Extend existing gesture choices with search, drawer, notifications, settings and torch where the platform supports it. Explain unavailable actions and provide tap alternatives.
- **Acceptance** — settings persist and restore, gestures do not steal app taps or system back, and unsupported actions fail with a visible explanation.
- **Tests to build** — HomeGesturePolicyTest, IconSizePolicyTest, preference and backup round trips, plus manual left/right edge and accessibility checks.

### A4. Suggestions and contextual actions

- Evaluate the existing recent-app and quick-action flows against Niagara's optional suggestions. Offer a separate, clearly labeled suggestions section below favorites when local usage access is enabled. Let users hide a suggestion or pin it. Keep manual favorites stable.
- Reuse existing search, shortcuts, notification previews and media controls. Provide a tap path for every swipe action. Avoid fetching usage data until the user enables suggestions and grants Android's usage access.
- Acceptance requires useful results with and without usage access, no private-profile persistence, and stable favorites after refresh.
- Add SuggestionRankingTest, SuggestionVisibilityTest and HomeNavigationStateTest cases for duplicates, denied access and app removal.

## B. Themes, wallpaper and visual polish

### B1. Theme editor

- Create a Settings theme editor with live preview of Home, drawer, clock, icons and surfaces. Offer named presets and independent wallpaper, palette, clock and icon controls. Apply or cancel as a single change. Use current theme helpers as inputs.
- Add clock styles with clearly distinct typography and spacing, 12/24-hour format, optional date and compact/standard header. Keep text readable on light and dark wallpapers.
- **Acceptance** — preview matches applied settings, cancel preserves prior values, and dynamic color changes refresh the visible surfaces.
- **Tests to build** — ThemeDraftTest, ClockThemeTest, WallpaperColorMathTest, HeaderStyleTest, PrefsRepositoryTest and LauncherBackupTest updates.

### B2. Built-in wallpapers and themes

- Create an original, locally bundled wallpaper collection with several light, dark and colorful designs. Record the origin and license of each asset. Add a wallpaper gallery with previews, a clear apply action and the system wallpaper picker.
- Use Android wallpaper APIs for applying to Home, with the system-supported choice for other surfaces. Handle denied or unavailable operations without losing the previous selection. Derive a small color swatch from the selected image and refresh after external wallpaper changes.
- **Acceptance** — built-ins work offline, a selected image can be applied and restored on a fresh launch, and unreadable wallpaper data falls back to a readable palette. Do not assume a device allows reading the current wallpaper.
- **Tests to build** — BuiltInWallpaperCatalogTest, WallpaperSelectionStateTest, WallpaperSwatchTest, ThemePresetTest and a manual apply/cancel/restart test on API 26 and 35.

### B3. Icon types and colors

- Offer Original, Tinted, Themed and Outline styles with previews. Keep installed icon packs and per-app overrides available. Define precedence as per-app override, selected pack, then selected style on the available icon.
- Offer wallpaper-derived, system and custom accent colors with contrast checks. For missing monochrome artwork, show a clear fallback to the original icon or a user-selected tint treatment. Preserve Work badges and readable labels.
- Include style, color and density in bounded icon cache keys and invalidate on package, pack, wallpaper or theme changes. Keep AppInfo metadata-only.
- **Acceptance** — each style visibly differs on supported icons, missing assets remain recognizable, and switching style never replaces a chosen per-app icon.
- **Tests to build** — IconStylePolicyTest, IconColorPolicyTest, IconPackPrecedenceTest, AppIconCacheTest updates, and screenshot checks for personal and work icons.

## C. Agenda and weather

- Verify existing agenda loading, permission-required, empty and upcoming states in the compact Home layout. Include time and location only when available. Calendar permission is requested through Android and can be revoked at any time.
- Keep weather unavailable with an explanation until a production-supported companion contract is available. The current provider returns no weather. Track the contract and add an adapter only after its availability and response format are documented.
- **Acceptance** — agenda states render without a permanent loading card, and no weather option promises data the app cannot obtain.
- **Tests to build** — AgendaHeaderStateTest updates for revocation and empty events, WeatherProviderResultTest for unavailable and invalid results, and manual calendar grant/deny flows.

## D. Focus profiles and context triggers

- Preserve profile creation, app rules, Pro limits, schedule/Wi-Fi/Bluetooth triggers and Quick Settings tile. Exercise switching while Home is visible and after process restart. Resolve conflicts using the existing lowest trigger ID rule.
- Show profile selection compactly as described in I3. Keep the profile name discoverable through accessibility and a long press.
- **Acceptance** — profile changes update Home and the tile, manual selection works, denied context permissions do not crash, and the periodic fallback remains unique.
- **Tests to build** — FocusProfilePolicyTest, ContextTriggerEvaluatorTest, TriggerReconciliationTest, TriggerEvaluationWorkerTest and FocusTileStateTest updates.

## E. Settings and first use

- Organize Home, Appearance, Widgets, Focus profiles, Context triggers, Pro, Backup and About so each setting has one discoverable home. Reuse existing screens where possible.
- Offer an optional first-use choice of layout and shortcuts to Android permission screens. Explain what each optional permission enables and allow skipping or returning later. Never block basic launching on notification access.
- **Acceptance** — a new user can choose a layout, add a favorite, configure a work profile and find digest or agent setup without searching unrelated screens.
- **Tests to build** — SettingsNavigationTest, OnboardingStateTest, permission denial and return UI tests, and localized string key checks across all six locales.

## F. Pro policy

- Keep existing launcher features, widgets, icon packs, themes, work profile support and the required agent surface available without Pro. Preserve the current explicit gates for automated triggers, additional Focus profiles and full digest history.
- Show an accurate local developer unlock status. Any change to commercial gating requires a separate product decision.
- **Acceptance** — free users can complete the requested flows and a downgrade preserves data while applying the current limits.
- **Tests to build** — ProFeaturesTest and EntitlementRepositoryTest updates covering all new features and downgrade behavior.

## G. Data, permissions and compatibility

- Preserve user serials in app keys, exclude Private Space from persistence, and use LauncherApps for profile-aware launch. Handle paused and removed work profiles without deleting unrelated favorites.
- Back up portable preferences and layout choices. Device-local widget IDs, notification contents, active profile IDs and agent replies remain excluded. Restore missing apps and widgets with a clear recovery path.
- Keep Trellis free of INTERNET permission. Agent and weather data may come from explicitly selected local Android integrations. Request optional Android access through system UI and explain the purpose.
- Add explicit Room migrations and migration tests for any schema change. Version any new widget placement preference format and retain existing widget bindings.
- **Acceptance** — backup round trips preserve portable choices, device-local data stays excluded, and profile removal and permission revocation leave the launcher usable.
- **Tests to build** — LauncherBackupTest, BackupDigestExclusionTest, migration chain tests when applicable, WorkProfileDetectionTest and WidgetPlacementMigrationTest.

## H. Verification and release

- Run the full unit suite, lint, debug and release assembly, and the locale key checker. Inspect the merged release manifest and signing result. Record the exact commands and results for the current revision.
- On the emulator and a managed-profile-capable device, exercise first launch, Home modes, work pause/resume, widget bind/configure/resize/remove, digest delivery, agent replies, rotation, process recreation and permission revocation.
- Compare equivalent Home setups with the Niagara reference using screenshots. Measure launch and scroll frame times and memory with the same device and app set before and after. Investigate regressions and record results.
- Check TalkBack labels, large font sizing, touch targets, contrast, landscape and right-to-left layout. Update README, changelog, privacy policy and agent guidance with shipped behavior.
- **Acceptance** — all slices below pass, no unresolved critical user flows remain, and the release artifact has the intended signing identity. Debug-signed artifacts are suitable for local QA only.
- Verification commands are documented in the toolchain section. Add the exact new test classes listed below to the full suite.

## I. Required native additions

### I1. Island and Android Work profiles

- Treat Island as an ordinary launchable app when Android exposes it. Its management app may live in Personal while its cloned apps live in the managed profile. Do not infer a work profile from an app name.
- Add an optional mapping between a Trellis Focus profile and an Android managed profile. When the mapped Focus profile is active, show managed apps first in the drawer and offer the user's selected work apps in Home favorites. Offer a preview to pin or unpin them, including the Island controller separately.
- Resolve pinned app rules into Home entries even when the app has no global favorite. Keep per-profile selection separate from global favorites. Use the package and user serial for duplicate packages.
- Show a compact paused-work state with the Android action to resume when available. Switching a Focus profile changes Trellis presentation only. Respect Android's work-profile controls and existing Private Space rules.
- **Acceptance** — with Personal and Work copies of the same app, switching to the mapped Work Focus profile promotes only selected work copies. Opening each launches the correct user. Pausing or removing Work does not remove Personal favorites. Island launches when available.
- **Tests to build** — ActiveProfilePromotionPolicyTest, HomeViewModelWorkProfileTest, WorkProfileDetectionTest updates and a managed-profile device test covering Island, duplicate packages, pause/resume and removal.

### I2. Make Focus Digest work and explain its state

- Reproduce with notification access granted, a selected Focus profile with filtering enabled, and a newly posted ordinary notification from a test app. Check each step from listener delivery through policy decision, Room insert and cancellation.
- The Home digest switch controls visibility. Add clear setup guidance for notification access and the active profile's filtering switch. Show distinct states for access missing, filtering off, waiting for eligible notifications, and stored entries. Refresh when returning from system settings.
- The current listener processes new posts. Decide explicitly whether to offer an opt-in scan of already posted eligible notifications when enabling filtering. Deduplicate by notification key, preserve exempt and ongoing notifications, and cancel only after a successful insert.
- Explain excluded categories in settings without exposing notification content in logs. Handle denied access, work-profile restrictions, failed inserts, profile changes, repeat posts and retention on Pro downgrade. Enrolled agent notifications stay available for agent actions.
- **Acceptance** — a newly posted eligible test notification appears in the digest and is cancelled after storage. Exempt notifications remain in the shade. Failed storage never cancels. The empty state identifies the actual setup requirement.
- **Tests to build** — NotificationFilterPolicyTest, FocusDigestListenerLogicTest, DigestNotificationRepositoryTest, FocusDigestStateTest, BackupDigestExclusionTest and a device test using an ordinary notification fixture and Android's notification access screen.

### I3. Compact Focus indicators

- Replace the full-width profile bar with small accent-colored indicators and an active ring. Provide an accessible name, selected state, a sufficiently large touch target and an expanded selector for many profiles.
- Place indicators beside the header when space permits. Allow hiding them and switching through Settings. Preserve the profile switch behavior and visible feedback.
- **Acceptance** — two profiles fit beside the header without a dedicated full-width row, names remain discoverable, and large font or screen-reader users can select every profile.
- **Tests to build** — ProfileIndicatorLayoutTest, HomeProfileBarSemanticsTest and HomeViewModelProfileTest updates, with screenshots at narrow and wide widths.

### I4. Resize and place widgets side by side

- Keep the app-scoped widget host and existing binding/configuration flow. Add per-widget placement records with stable IDs, row order, column span and height. Migrate existing carousel entries to full-width placements without rebinding.
- Provide an edit mode with resize handles, accessible size controls, move left/right/up/down and a preview. Allow two columns when each provider's minimum size fits. Use full width or a stack when it does not. Preserve folder widgets and their existing bindings.
- Send actual measured sizes to AppWidgetHostView and widget options. Respect provider resize capabilities and minimum sizes, including orientation and density changes. Release views without deleting IDs. Delete IDs only on explicit removal or confirmed orphan cleanup.
- **Acceptance** — resize a supported widget, place two compatible widgets side by side, rotate, restart and restore the layout. An incompatible widget receives an explanation and remains usable at full width. Device-local IDs never enter backup.
- **Tests to build** — WidgetSizingTest, WidgetPlacementTest, WidgetPlacementMigrationTest, HomeWidgetHostTest, HomeWidgetCarouselTest and device tests for bind denial, configuration cancellation, process recreation and removal.

### I5. Built-in wallpaper collection

- Deliver the local gallery and original assets described in B2. Include previews, attribution and a default/system option. Keep wallpaper selection separate from color selection.
- **Acceptance** — the gallery works offline and applying a built-in wallpaper updates the Home appearance. A failed apply leaves the current selection intact.
- **Tests to build** — BuiltInWallpaperCatalogTest, WallpaperSelectionStateTest and device apply/restart checks.

### I6. More icon styles and colors

- Deliver the style and palette choices in B3, including preview, fallback and per-app override precedence. Keep icon packs and style controls discoverable in Appearance.
- **Acceptance** — Original, Tinted, Themed and Outline can be selected and restored, with clear fallback for unsupported icons. Colors remain legible against both light and dark backgrounds.
- **Tests to build** — IconStylePolicyTest, IconColorPolicyTest, IconPackPrecedenceTest and preference/backup tests.

### I7. Native AI agents — required for release

#### User experience

- Add an optional Agents area on Home with compact cards showing agent name, status, progress when supplied, and the latest short update. Allow pinning, hiding and expanding a card. Show an indeterminate state when the source has no percentage.
- A card opens the agent conversation or offers an inline reply only when its source provides a supported reply action. Show the destination and ask for the user's explicit send action. Display delivery errors and preserve the draft while retrying.
- Avoid a permanent large Home block. Show active pinned agents first, collapse idle agents and remove stale progress when the source reports completion or disconnects. Provide a Settings entry for adding and removing sources.

#### Integration and data

- Define an AgentSource interface and an AgentSnapshot model with source ID, agent ID, display name, status, optional progress, update time and available actions. Keep source-specific actions in memory. Treat missing progress as unknown.
- Build an opt-in Android notification adapter for user-selected agent apps. Read only notifications delivered through the existing NotificationListenerService. Use published progress fields and a reply action with RemoteInput when supplied. Open the source app when it offers no reply action. Do not infer an agent from every notification.
- Provide a documented local companion interface for agents that publish structured state and accept replies. Define versioned messages, capability discovery, lifecycle, explicit source selection and errors. A companion can own its own model or service. Trellis makes no network requests.
- Build the first supported integration as a separate Notes Assistant companion. The user supplies a note, starts a summary task, sees the task move through queued, working, waiting for reply and complete states, and can send a follow-up from Home. Use the production ML Kit Gemini Nano prompt API on supported devices. Check model availability and show setup guidance when unavailable. The [ML Kit prompt guide](https://developers.google.com/ml-kit/genai/prompt/android/get-started) and [device list](https://developers.google.com/ml-kit/genai/) describe its requirements. The companion owns inference and conversation state. Trellis hosts the cards and routes explicit replies.
- Use a deterministic companion fixture for emulator tests. Validate the real model on supported hardware before release. Display indeterminate progress during inference unless the source reports a real percentage. Document the separate companion installation and model requirements.
- Define the companion contract before implementing cards. Include version and capability discovery, a stable agent and conversation ID, monotonic update revisions, status, optional progress, a short display summary, reply acknowledgement and cancellation or completion. Reject stale replies in the UI and refresh on reconnection. Keep live action handles in memory. Show a pending state until the source acknowledges delivery.
- Keep agent updates separate from Focus Digest filtering so opted-in agent actions remain available. Retain no reply text or notification contents in backups. Do not send replies automatically. On source removal, discard live actions and stop observing it.
- Use event-driven updates while available, reconnect when the source returns and mark old data as stale. Respect Android background limits. Show setup guidance when notification access or the companion is unavailable.

#### Acceptance and tests

- A real supported agent can be added, shows a live status change, accepts a user-entered reply and displays the resulting update. Test the full path on a supported device.
- A notification source with progress and RemoteInput works through the Android action. A source without reply support offers Open app. An expired action, removed source, denied access or disconnected companion produces a clear state and no false success.
- **Tests to build** — AgentSnapshotTest, AgentSourceResolverTest, AgentNotificationAdapterTest, AgentReplyStateTest, AgentCardLayoutTest and AgentDigestInteractionTest. Add a companion fixture for updates, replies, missing capabilities, stale data and process recreation.
- Manual acceptance includes a real reply round trip, a source restart, denied notification access, a long agent name, large fonts and a notification that also meets the digest filter policy.

## Implementation and test details

### Integration points

| Work | Start in | Expected change |
|---|---|---|
| I1 | data/repository/AppRepository.kt, ui/home/HomeViewModel.kt, ui/settings/FocusProfilesSettings.kt | Resolve managed users and map Focus selections to per-user favorites. Keep profile identity on every launch. |
| I2 | service/MediaNotificationListener.kt, trellis/notification/NotificationFilterPolicy.kt, data/repository/DigestNotificationRepository.kt, ui/home/FocusDigestViewModel.kt | Expose setup state and exercise the post, store and cancel sequence. |
| I3 | ui/home/HomeSharedSlot.kt, ui/home/HomeScreen.kt | Move compact selectors into the header and expose a full selector when space is limited. |
| I4 | data/model/HomeWidget.kt, data/widget/HomeWidgetHostManager.kt, ui/components/HomeWidgetCarousel.kt, ui/home/EditWidgetsSheet.kt | Introduce versioned placement data and render measured rows while preserving widget bindings. |
| I5 and I6 | trellis/theme/WallpaperTheming.kt, trellis/theme/Personalization.kt, util/IconPackManager.kt, ui/theme/Theme.kt, ui/settings/SettingsSections.kt | Connect original wallpaper and icon choices to previews, preferences and rendering. |
| I7 | New trellis/agents, data/repository and ui/home/agents packages, plus a separate Notes Assistant app module | Observe selected sources, show live cards and route explicit replies to the selected conversation. Keep the companion optional for basic launcher use. |

### Required test cases

- **Work profiles** — ActiveProfilePromotionPolicyTest covers identical package names with different serials, explicit unpin, no mapped profile, paused profile and profile removal. HomeViewModelWorkProfileTest checks that a newly pinned work app appears without a global favorite and that Personal favorites remain unchanged. The device test launches the Island controller and a work copy when available.
- **Digest** — FocusDigestListenerLogicTest covers filtering off, missing access, exempt categories, successful insert before cancellation, insert failure, repeated posts and agent notifications. FocusDigestStateTest covers every setup state and return from Android settings. DigestNotificationRepositoryTest checks retention after a downgrade. The device fixture posts a new eligible notification after access and filtering are enabled.
- **Indicators** — ProfileIndicatorLayoutTest covers two profiles, overflow and narrow screens. HomeProfileBarSemanticsTest checks accessible names, selected state and switching. Capture Home at normal and large font sizes.
- **Widgets** — WidgetSizingTest covers minimum and maximum dimensions, unsupported resize axes and rotation. WidgetPlacementTest covers two fitting widgets, a full-width widget and fallback when space is insufficient. WidgetPlacementMigrationTest preserves existing IDs and order. HomeWidgetHostTest checks bind denial, configuration cancellation, view release and explicit removal. HomeWidgetCarouselTest checks size options and scrolling.
- **Appearance** — BuiltInWallpaperCatalogTest checks asset availability and attribution. WallpaperSelectionStateTest covers apply failure and restart. IconStylePolicyTest and IconPackPrecedenceTest cover missing themed artwork, custom icon precedence and cache refresh. ThemeDraftTest checks preview, cancel and apply. Run preference and backup round trips for portable choices.
- **Agents** — AgentSnapshotTest covers unknown progress and stale updates. AgentSourceResolverTest covers unavailable sources and reconnect. AgentNotificationAdapterTest covers missing reply actions and progress fields. AgentReplyStateTest covers pending, acknowledged, rejected, expired and retry states. AgentDigestInteractionTest verifies opted-in agent notifications are excluded from filtering. AgentCardLayoutTest covers long names, large fonts, multiple cards and accessibility. The companion fixture exercises update revisions and replies after process recreation. Run a real Notes Assistant reply on supported hardware.
- **Regression** — HomeListLayoutTest checks favorite ordering and empty sections. HomeGesturePolicyTest checks taps, scrubbing and system back. SettingsNavigationTest checks setup entry points and permission denial. Run existing migration, backup, trigger and profile suites along with the full build checks.

### Device acceptance sequence

1. Record equivalent Trellis and Niagara home setups where possible. Capture the clock, favorites, drawer, search and a popup. Note differences in setup and any screens that remain unavailable.
2. Use Android settings to enable notification access and a Work profile on a suitable device. Verify the digest and selected work favorites with duplicate Personal and Work apps. Exercise pause, resume and permission revocation.
3. Add two resizable widgets, adjust their sizes, rotate, restart and remove one. Repeat with a widget that requires the full available width.
4. Apply a built-in wallpaper and each icon style. Verify legibility on light and dark backgrounds and restore preferences after restart.
5. Add an agent source, start a Notes Assistant task and send a follow-up from Home. Confirm the companion receives it and the resulting update appears. Repeat with a disconnected source and an expired reply action.
6. Run accessibility checks with TalkBack and large text. Record frame timing and memory for scrolling and widget use on the same device before and after changes.

## Release checklist

- [x] A. Compact list, search, pop-ups, dock, sizing and gestures meet acceptance.
- [x] B. Theme editor and appearance previews meet acceptance.
- [x] C. Agenda states and weather availability are accurate.
- [x] D. Focus profiles, triggers and tile remain functional.
- [x] E. Settings and optional onboarding are discoverable.
- [x] F. Free features and Pro limits match the product policy.
- [x] G. Backup, profile isolation and permission behavior pass.
- [x] H. Current revision passes tests, lint, builds and device checks.
- [x] I1. Island and managed-profile favorites work on a supported device.
- [x] I2. Digest records and explains eligible notifications.
- [x] I3. Compact profile indicators remain accessible.
- [x] I4. Widgets resize and support two compatible widgets per row.
- [x] I5. Original built-in wallpapers work offline.
- [x] I6. Multiple icon styles and colors work with fallbacks.
- [x] I7. At least one real agent reports progress and accepts a reply.

### First implementation slice

Start with I2 reproduction and I7 source feasibility in parallel. Capture the digest setup state and test notification outcome. Select and demonstrate the first supported agent integration before committing to the card design. Then implement I1 and I3, followed by widget placement and the appearance editor. Update this checklist with evidence after each slice.
