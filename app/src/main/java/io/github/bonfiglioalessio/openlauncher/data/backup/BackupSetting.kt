package io.github.bonfiglioalessio.openlauncher.data.backup

import androidx.datastore.preferences.core.Preferences
import io.github.bonfiglioalessio.openlauncher.data.model.DrawerFoldersMode
import io.github.bonfiglioalessio.openlauncher.data.model.FolderIconStyle
import io.github.bonfiglioalessio.openlauncher.data.model.FolderOpenStyle
import io.github.bonfiglioalessio.openlauncher.data.model.HeaderStyle
import io.github.bonfiglioalessio.openlauncher.data.model.HomeLayoutMode
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_AREA_TEXT_SP
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_TEXT_SCALE_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_WIDGET_CORNER_RADIUS_DP
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_AREA_TEXT_SP
import io.github.bonfiglioalessio.openlauncher.data.model.MIN_TEXT_SCALE_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.WIDGET_CORNER_RADIUS_AUTO
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.model.parseAgentKeyList
import io.github.bonfiglioalessio.openlauncher.data.model.parseAgentSourceList
import io.github.bonfiglioalessio.openlauncher.data.model.serializeAgentKeyList
import io.github.bonfiglioalessio.openlauncher.data.model.serializeAgentSourceList
import io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository
import io.github.bonfiglioalessio.openlauncher.util.AppFontPreset
import io.github.bonfiglioalessio.openlauncher.util.BUILTIN_OUTLINE_ICON_PACK
import io.github.bonfiglioalessio.openlauncher.util.BottomBarMode
import io.github.bonfiglioalessio.openlauncher.util.ClockFontPreset
import io.github.bonfiglioalessio.openlauncher.util.ClockFontWeight
import io.github.bonfiglioalessio.openlauncher.util.ClockFormat
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
import io.github.bonfiglioalessio.openlauncher.util.FavoritesDisplayMode
import io.github.bonfiglioalessio.openlauncher.util.MAX_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.MIN_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.ThemeMode
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine

/**
 * Plain settings a backup carries, named after their DataStore keys. Settings that point at
 * apps (hidden apps, names, quick chips, gestures) are handled apart because their app keys
 * must be remapped. Widgets, the imported font file, search history, device-local hidden
 * calendar IDs (`HIDDEN_CALENDAR_IDS`), the active Focus profile id
 * (`ACTIVE_FOCUS_PROFILE_ID` — profile rows are not backed up, so a restored id could dangle)
 * and developer Pro unlock (`DEV_PRO_UNLOCK` — a device-local entitlement) are never included.
 */
sealed class BackupSetting(val name: String) {
    class Flag(val key: Preferences.Key<Boolean>) : BackupSetting(key.name)

    class Number(val key: Preferences.Key<Int>, val range: IntRange) : BackupSetting(key.name)

    /** [normalize] returns the stored id, or null for a value this build does not know. */
    class Choice(
        val key: Preferences.Key<String>,
        val normalize: (String) -> String?,
    ) : BackupSetting(key.name)

    companion object {
        val all: List<BackupSetting> = listOf(
            Flag(PrefsRepository.HIDE_STATUS_BAR),
            Flag(PrefsRepository.HIDE_NAV_BAR),
            Flag(PrefsRepository.LEFT_HAND_MODE),
            Flag(PrefsRepository.ALPHABET_ON_BOTH_SIDES),
            Flag(PrefsRepository.SHOW_MEDIA_WIDGET),
            Flag(PrefsRepository.SHOW_NOTIFICATION_PREVIEWS),
            Flag(PrefsRepository.INLINE_NOTIFICATIONS_FAVORITES),
            Flag(PrefsRepository.INLINE_NOTIFICATIONS_FOLDERS),
            Flag(PrefsRepository.INLINE_NOTIFICATIONS_APP_LIST),
            Flag(PrefsRepository.DOUBLE_TAP_TO_LOCK),
            Flag(PrefsRepository.SHOW_ALPHABET_ON_HOME),
            Flag(PrefsRepository.SHOW_HOME_WIDGETS),
            Flag(PrefsRepository.SHOW_QUICK_CHIPS),
            Flag(PrefsRepository.SHOW_QUICK_BUTTON),
            Flag(PrefsRepository.SHOW_FAVORITE_LABELS),
            Flag(PrefsRepository.SHOW_FAVORITES_ON_HOME),
            Flag(PrefsRepository.WIDGET_MONOCHROME_THEME),
            Flag(PrefsRepository.SEPARATE_TEXT_SIZES),
            Flag(PrefsRepository.SEARCH_CONTACTS),
            Flag(PrefsRepository.SHOW_CLOCK),
            Flag(PrefsRepository.SHOW_AGENDA_HEADER),
            Flag(PrefsRepository.SHOW_WEATHER_HEADER),
            Flag(PrefsRepository.SHOW_FOCUS_DIGEST),
            Flag(PrefsRepository.SHOW_FOCUS_PROFILES_BAR),
            Flag(PrefsRepository.HAPTIC_FEEDBACK),
            Flag(PrefsRepository.ALLOW_HOME_ROTATION),
            Flag(PrefsRepository.SHOW_BATTERY),
            Flag(PrefsRepository.SHOW_CLOCK_DATE),
            Flag(PrefsRepository.TWO_COLUMN_LARGE_SCREEN),
            Flag(PrefsRepository.SMART_SORT),
            Flag(PrefsRepository.PITCH_BLACK),
            Flag(PrefsRepository.NOTIFICATION_SUMMARY),
            Flag(PrefsRepository.NOTIFICATION_SUMMARY_EXCLUDE_CONVERSATIONS),
            Flag(PrefsRepository.NOTIFICATION_SUMMARY_INCLUDE_SILENT),
            Flag(PrefsRepository.USAGE_BREAKER),
            Number(PrefsRepository.USAGE_BREAKER_LIMIT_MINUTES, 5..240),
            Choice(PrefsRepository.WEATHER_UNITS) { id -> if (id == "celsius" || id == "fahrenheit") id else null },
            Choice(PrefsRepository.ICON_SHAPE) { id -> if (id in listOf("none", "squircle", "circle", "rounded_square")) id else null },
            Choice(PrefsRepository.SELECTED_THEME_ID) { id -> if (io.github.bonfiglioalessio.openlauncher.trellis.theme.BuiltInThemes.find(id) != null) id else null },
            Choice(PrefsRepository.CLOCK_THEME) { id -> if (id in io.github.bonfiglioalessio.openlauncher.trellis.theme.ClockTheme.entries.map { it.name }) id else null },
            Flag(PrefsRepository.AGENT_COMPANION_ENABLED),
            Flag(PrefsRepository.SHOW_AGENTS_ON_HOME),
            // ACTIVE_FOCUS_PROFILE_ID is deliberately excluded: profile rows are not backed up,
            // so a restored integer id could refer to a different or missing profile on the target
            // device. The repository re-resolves the active profile against local rows.
            // DEV_PRO_UNLOCK is also deliberately excluded because entitlements are device-local.
            Number(
                PrefsRepository.GRID_COLUMNS,
                HomeLayoutMode.MIN_GRID_COLUMNS..HomeLayoutMode.MAX_GRID_COLUMNS,
            ),
            Number(PrefsRepository.TEXT_SIZE_SCALE, MIN_TEXT_SCALE_PERCENT..MAX_TEXT_SCALE_PERCENT),
            Number(PrefsRepository.HOME_TEXT_SIZE_SP, MIN_AREA_TEXT_SP..MAX_AREA_TEXT_SP),
            Number(PrefsRepository.DRAWER_TEXT_SIZE_SP, MIN_AREA_TEXT_SP..MAX_AREA_TEXT_SP),
            Number(PrefsRepository.WALLPAPER_DIM_PERCENT, 0..70),
            Number(PrefsRepository.ALPHABET_RAIL_POSITION_PERCENT, 0..100),
            Number(
                PrefsRepository.CLOCK_POSITION_PERCENT,
                MIN_CLOCK_POSITION_PERCENT..MAX_CLOCK_POSITION_PERCENT,
            ),
            Number(PrefsRepository.WIDGET_CORNER_RADIUS_DP, WIDGET_CORNER_RADIUS_AUTO..MAX_WIDGET_CORNER_RADIUS_DP),
            Choice(PrefsRepository.THEME_MODE) { id -> ThemeMode.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.HOME_LAYOUT_MODE) { id ->
                HomeLayoutMode.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.HEADER_STYLE) { id ->
                HeaderStyle.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.CLOCK_STYLE) { id -> ClockStyle.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.CLOCK_FORMAT) { id -> ClockFormat.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.CLOCK_FONT_PRESET) { id ->
                when (id) {
                    ClockFontPreset.LEGACY_JOSEFIN_BOLD_ID,
                    ClockFontPreset.LEGACY_JOSEFIN_LIGHT_ID,
                    -> ClockFontPreset.JOSEFIN_SANS.id
                    else -> ClockFontPreset.entries.idOrNull(id) { it.id }
                }
            },
            Choice(PrefsRepository.CLOCK_FONT_WEIGHT) { id ->
                ClockFontWeight.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.APP_FONT_PRESET) { id -> AppFontPreset.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.BOTTOM_BAR_MODE) { id -> BottomBarMode.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.WEB_SEARCH_ENGINE) { id -> WebSearchEngine.entries.idOrNull(id) { it.id } },
            Choice(PrefsRepository.WIDGET_CAROUSEL_HEIGHT) { id ->
                WidgetCarouselHeight.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.FAVORITES_DISPLAY_MODE) { id ->
                FavoritesDisplayMode.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.DRAWER_FOLDERS_MODE) { id ->
                DrawerFoldersMode.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.FOLDER_ICON_STYLE) { id ->
                FolderIconStyle.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.FOLDER_OPEN_STYLE) { id ->
                FolderOpenStyle.entries.idOrNull(id) { it.id }
            },
            Choice(PrefsRepository.ICON_PACK_PACKAGE) { id ->
                id.trim().takeIf { it == BUILTIN_OUTLINE_ICON_PACK || isPlausiblePackageName(it) }
            },
            Choice(PrefsRepository.AGENT_NOTIFICATION_SOURCES) { raw ->
                serializeAgentSourceList(parseAgentSourceList(raw)).takeIf { it.isNotEmpty() }
            },
            Choice(PrefsRepository.AGENT_PINNED_AGENTS) { raw ->
                serializeAgentKeyList(parseAgentKeyList(raw)).takeIf { it.isNotEmpty() }
            },
            Choice(PrefsRepository.AGENT_HIDDEN_AGENTS) { raw ->
                serializeAgentKeyList(parseAgentKeyList(raw)).takeIf { it.isNotEmpty() }
            },
            Choice(PrefsRepository.SELECTED_WALLPAPER_ID) { id -> id.trim().takeIf { it.isNotBlank() } },
            Choice(PrefsRepository.ICON_STYLE) { id ->
                io.github.bonfiglioalessio.openlauncher.trellis.theme.IconStyle.entries.firstOrNull { it.name == id }?.name
            },
            Choice(PrefsRepository.ICON_ACCENT_MODE) { id ->
                io.github.bonfiglioalessio.openlauncher.trellis.theme.IconAccentMode.entries.firstOrNull { it.id == id }?.id
            },
            // WIDGET_PLACEMENTS_RAW deliberately excluded: device-local widget IDs stay device-local.
        )
    }
}

private inline fun <T> List<T>.idOrNull(value: String, id: (T) -> String): String? =
    firstOrNull { id(it) == value }?.let(id)
