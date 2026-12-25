# Niagara baseline — v1.16.15 (Pro), 13 MB

Evidence only: `aapt2` manifest/strings dump + live emulator run
(`focusgrid_api35`, API 35, `-gpu off` — GPU modes segfault on this host).
No Niagara code copied; Trellis implementations are original.

## Runtime evidence (emulator)

- Home: single `RecyclerView` (`scroll_view`/`recycler_view`), clock + date
  top-left (`clock`, `date`), favorite rows (`container`/`icon_image_view`/
  `header_text_view`), right alphabet rail showing only letters with apps
  plus `☆` (favorites) and `○` (all apps). Dark purple gradient wallpaper.
- App list: single column, letter headers, `large_fab` "Search apps" bottom-right.
- `SettingsActivity` (non-exported) crashes/leaks a Google Play Services
  dialog under `-gpu off` and finishes; entry gesture unresolved — verify
  with `-gpu host` or a real device. Settings content below is from strings.

## Manifest

Package `bitpit.launcher`. Activities: `HomeActivity` (HOME/LAUNCHER),
`SettingsActivity`, `ThemeEditorActivity`, `ThemesActivity`,
`AtAGlanceStylesActivity`, `WallpaperCollectionActivity`,
`ApplyIconPackActivity`, `SesameConfigActivity`, `PermissionUsageActivity`,
`BatchedNotificationsActivity`, `PurchaseProActivity`.
Services: `NotificationListener`, `LockScreenService` (Accessibility).

Permissions: `INTERNET`, `QUERY_ALL_PACKAGES`, `PACKAGE_USAGE_STATS`,
`USE_BIOMETRIC`/`USE_FINGERPRINT`, `SET_WALLPAPER`/`SET_WALLPAPER_HINTS`,
`BIND_APPWIDGET`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`,
`READ_CALENDAR`, `READ_CONTACTS`, `ACCESS_COARSE_LOCATION`,
`ACCESS_NOTIFICATION_POLICY`, `EXPAND_STATUS_BAR`, `VIBRATE`,
`ACCESS_HIDDEN_PROFILES`, `REQUEST_DELETE_PACKAGES`, `POST_NOTIFICATIONS`.

## Features (strings, 1,654 default-locale)

| Area | Niagara | Trellis target |
|---|---|---|
| Home | Clock/date, favorites list, alphabet rail, scrim | Done (HomeScreen) |
| Pop-ups | Pop-up folders/widgets, universal pop-ups (Pro) | A2 `PopupContentPolicy` — wire UI |
| Widget stacks | Widget Stack, fill-screen, two-column | I4 placement grid — wire stacks |
| At a Glance | AtAGlanceStyles, weather widget, battery % | C agenda/weather — wire |
| Themes | Theme Studio/editor, ready-made + community themes, icon-pack optimisation, font/clock styles, wallpaper dimming | B1/B2/B3 — wire |
| Icons | Icon Assistant (suggestions, auto-restore, autocorrect), reshape legacy icons, dots pack | I6 — wire |
| Notifications | Notification Summary (~6h batching, silent include, exclude conversations), Quick Replies, notification dots | I2 digest — wire summary |
| Search | Smart search: apps + contacts + web suggestions, Sesame integration | A1/A4 — wire |
| Lock | Quick Lock: double-tap alphabet via Accessibility, biometric | G — add |
| Wellbeing | Usage Breaker, screen-time stats | F/G — add |
| Pro | Email-linked membership, theme collection | F Pro policy — audit |

## Next implementation order

1. Pop-ups (A2) and widget stacks (I4) — policies exist, wire UI.
2. At a Glance header (C) + theme editor (B1) — policies exist, wire UI.
3. Notification Summary batching (I2), Quick Lock (G), Usage Breaker (G).
4. Verify `SettingsActivity` entry on real device / `-gpu host`.
