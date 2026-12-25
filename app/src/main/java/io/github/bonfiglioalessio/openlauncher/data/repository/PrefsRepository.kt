package io.github.bonfiglioalessio.openlauncher.data.repository

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.bonfiglioalessio.openlauncher.data.model.APP_LABEL_BASE_SP
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_QUICK_BUTTON_SWIPE_UP
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_QUICK_BUTTON_TAP
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_QUICK_CHIPS
import io.github.bonfiglioalessio.openlauncher.data.model.QuickButtonAction
import io.github.bonfiglioalessio.openlauncher.data.model.DEFAULT_TEXT_SCALE_PERCENT
import io.github.bonfiglioalessio.openlauncher.data.model.WIDGET_CORNER_RADIUS_AUTO
import io.github.bonfiglioalessio.openlauncher.data.model.areaTextSpForScale
import io.github.bonfiglioalessio.openlauncher.data.model.clampAreaTextSp
import io.github.bonfiglioalessio.openlauncher.data.model.clampTextScalePercent
import io.github.bonfiglioalessio.openlauncher.data.model.clampWidgetCornerRadiusDp
import io.github.bonfiglioalessio.openlauncher.data.model.textScaleForAreaSp
import io.github.bonfiglioalessio.openlauncher.data.model.decodeAppKeyValues
import io.github.bonfiglioalessio.openlauncher.data.model.decodeCustomAppLabels
import io.github.bonfiglioalessio.openlauncher.data.model.encodeAppKeyValues
import io.github.bonfiglioalessio.openlauncher.data.model.encodeCustomAppLabels
import io.github.bonfiglioalessio.openlauncher.data.model.sanitizeCustomAppLabel
import io.github.bonfiglioalessio.openlauncher.data.model.MAX_HOME_WIDGETS
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChip
import io.github.bonfiglioalessio.openlauncher.data.model.StoredHomeWidget
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.model.parseQuickChips
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetPlacement
import io.github.bonfiglioalessio.openlauncher.data.model.migrateLegacyWidgets
import io.github.bonfiglioalessio.openlauncher.data.model.parseStoredHomeWidgets
import io.github.bonfiglioalessio.openlauncher.data.model.parseWidgetPlacements
import io.github.bonfiglioalessio.openlauncher.data.model.serializeWidgetPlacements
import io.github.bonfiglioalessio.openlauncher.data.model.serializeQuickChips
import io.github.bonfiglioalessio.openlauncher.data.model.serializeStoredHomeWidgets
import io.github.bonfiglioalessio.openlauncher.data.model.DrawerFoldersMode
import io.github.bonfiglioalessio.openlauncher.data.model.FolderIconStyle
import io.github.bonfiglioalessio.openlauncher.data.model.FolderOpenStyle
import io.github.bonfiglioalessio.openlauncher.data.model.HeaderStyle
import io.github.bonfiglioalessio.openlauncher.data.model.AgentPrefs
import io.github.bonfiglioalessio.openlauncher.data.model.parseAgentKeyList
import io.github.bonfiglioalessio.openlauncher.data.model.parseAgentSourceList
import io.github.bonfiglioalessio.openlauncher.data.model.serializeAgentKeyList
import io.github.bonfiglioalessio.openlauncher.data.model.serializeAgentSourceList
import io.github.bonfiglioalessio.openlauncher.data.model.HomeLayoutMode
import io.github.bonfiglioalessio.openlauncher.util.AppFontPreset
import io.github.bonfiglioalessio.openlauncher.util.BottomBarMode
import io.github.bonfiglioalessio.openlauncher.util.ClockFontPreset
import io.github.bonfiglioalessio.openlauncher.util.ClockFontWeight
import io.github.bonfiglioalessio.openlauncher.util.ClockFormat
import io.github.bonfiglioalessio.openlauncher.util.ClockStyle
import io.github.bonfiglioalessio.openlauncher.util.DEFAULT_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.FavoritesDisplayMode
import io.github.bonfiglioalessio.openlauncher.util.HomeSwipeAction
import io.github.bonfiglioalessio.openlauncher.util.MAX_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.MIN_CLOCK_POSITION_PERCENT
import io.github.bonfiglioalessio.openlauncher.util.ThemeMode
import io.github.bonfiglioalessio.openlauncher.util.WebSearchEngine
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
data class HomePrefs(
    val hideStatusBar: Boolean = true,
    val hideNavBar: Boolean = true,
    val leftHandMode: Boolean = false,
    val alphabetOnBothSides: Boolean = false,
    val textSizeScale: Float = 1f,
    /** When true, Home and the drawer use [homeTextSizeSp] and [drawerTextSizeSp] instead of [textSizeScale]. */
    val separateTextSizes: Boolean = false,
    val homeTextSizeSp: Int = APP_LABEL_BASE_SP,
    val drawerTextSizeSp: Int = APP_LABEL_BASE_SP,
    val showMediaWidget: Boolean = true,
    val iconPackPackage: String? = null,
    val clockFontPreset: String = ClockFontPreset.JOSEFIN_SANS.id,
    val clockFontWeight: String = ClockFontWeight.BOLD.id,
    val clockFontCustomName: String? = null,
    val appFontPreset: String = AppFontPreset.DEFAULT.id,
    val appFontCustomName: String? = null,
    val showNotificationPreviews: Boolean = true,
    /** Tapping an app's badge expands its notifications under the row, per surface. */
    val inlineNotificationsFavorites: Boolean = false,
    val inlineNotificationsFolders: Boolean = false,
    val inlineNotificationsAppList: Boolean = false,
    val wallpaperDimPercent: Int = 0,
    val clockStyle: String = ClockStyle.OUTLINE.id,
    val clockFormat: String = ClockFormat.SYSTEM.id,
    val showClock: Boolean = true,
    val clockPositionPercent: Int = DEFAULT_CLOCK_POSITION_PERCENT,
    val showGeminiBar: Boolean = false,
    val doubleTapToLock: Boolean = false,
    val showAlphabetOnHome: Boolean = false,
    val alphabetRailPositionPercent: Int = 50,
    val bottomBarMode: String = BottomBarMode.NONE.id,
    val webSearchEngine: String = WebSearchEngine.DUCKDUCKGO.id,
    /** Search lists matching contacts; also needs READ_CONTACTS. */
    val searchContacts: Boolean = false,
    val swipeRightAction: String? = null,
    val swipeLeftAction: String? = null,
    val showHomeWidgets: Boolean = true,
    val showQuickChips: Boolean = false,
    val quickChips: List<QuickChip> = DEFAULT_QUICK_CHIPS,
    val showQuickButton: Boolean = false,
    val quickButtonTapAction: String = QuickButtonAction.ID_SEARCH,
    val quickButtonSwipeUpAction: String = QuickButtonAction.ID_WEB_SEARCH,
    val mutedHubPackages: Set<String> = emptySet(),
    /** Device-local CalendarContract calendar IDs hidden from NOW & Timeline. */
    val hiddenCalendarIds: Set<Long> = emptySet(),
    val showFavoriteLabels: Boolean = true,
    val favoritesDisplayMode: String = FavoritesDisplayMode.DEFAULT.id,
    /** When false, Home shows no favorites, folders or shortcuts; the drawer still has them. */
    val showFavoritesOnHome: Boolean = true,
    /** How folders placed in the drawer are listed: sorted into A–Z or in their own section. */
    val drawerFoldersMode: String = DrawerFoldersMode.SORTED.id,
    /** How folder icons are drawn: on a rounded card or as a bare icon. */
    val folderIconStyle: String = FolderIconStyle.CARD.id,
    /** How a folder opens when tapped: bottom sheet or centered popup window. */
    val folderOpenStyle: String = FolderOpenStyle.BOTTOM_SHEET.id,
    val homeWidgets: List<StoredHomeWidget> = emptyList(),
    val widgetPlacements: List<WidgetPlacement> = emptyList(),
    val selectedWallpaperId: String? = null,
    val iconStyle: String = "ORIGINAL",
    val iconShape: String = "none",
    val selectedThemeId: String? = null,
    val clockTheme: String = "EDITORIAL",
    val iconAccentMode: String = "wallpaper",
    val widgetCarouselHeight: String = WidgetCarouselHeight.MEDIUM.id,
    val widgetMonochromeTheme: Boolean = true,
    val widgetCornerRadiusDp: Int = WIDGET_CORNER_RADIUS_AUTO,
    /** Home presentation: vertical list (upstream default), icon grid, or folders-first. */
    val homeLayoutMode: String = HomeLayoutMode.LIST.id,
    /** Column count for Icon Grid and Folders home layouts (3–5). */
    val gridColumns: Int = HomeLayoutMode.DEFAULT_GRID_COLUMNS,
    /** Trellis header/digest/profile toggles (foundation; UI wired in later phases). */
    val showAgendaHeader: Boolean = false,
    val showWeatherHeader: Boolean = false,
    val showFocusDigest: Boolean = false,
    val showFocusProfilesBar: Boolean = false,
    val hapticFeedback: Boolean = true,
    val allowHomeRotation: Boolean = false,
    val showBattery: Boolean = false,
    val showClockDate: Boolean = true,
    val weatherUnits: String = "celsius",
    val twoColumnLargeScreen: Boolean = false,
    val smartSort: Boolean = false,
    val pitchBlack: Boolean = false,
    val notificationSummary: Boolean = false,
    val notificationSummaryExcludeConversations: Boolean = true,
    val notificationSummaryIncludeSilent: Boolean = false,
    val usageBreaker: Boolean = false,
    val usageBreakerLimitMinutes: Int = 30,
    /** Id of the currently active Focus profile; null resolves to the first by orderIndex. */
    val activeFocusProfileId: Int? = null,
    /** Header style for the clock/date header area (standard spacing or compact). */
    val headerStyle: String = HeaderStyle.STANDARD.id,
) {
    val resolvedHomeLayoutMode: HomeLayoutMode
        get() = HomeLayoutMode.fromId(homeLayoutMode)

    val resolvedHeaderStyle: HeaderStyle
        get() = HeaderStyle.fromId(headerStyle)

    val resolvedFavoritesDisplayMode: FavoritesDisplayMode
        get() = FavoritesDisplayMode.fromId(favoritesDisplayMode)

    val showFavoriteIcons: Boolean
        get() = resolvedFavoritesDisplayMode.showIcon

    val resolvedDrawerFoldersMode: DrawerFoldersMode
        get() = DrawerFoldersMode.fromId(drawerFoldersMode)

    val resolvedFolderIconStyle: FolderIconStyle
        get() = FolderIconStyle.fromId(folderIconStyle)

    val resolvedFolderOpenStyle: FolderOpenStyle
        get() = FolderOpenStyle.fromId(folderOpenStyle)

    val resolvedQuickButtonTap: QuickButtonAction
        get() = QuickButtonAction.fromStorageValue(quickButtonTapAction, DEFAULT_QUICK_BUTTON_TAP)

    val resolvedQuickButtonSwipeUp: QuickButtonAction
        get() = QuickButtonAction.fromStorageValue(quickButtonSwipeUpAction, DEFAULT_QUICK_BUTTON_SWIPE_UP)

    /** True when at least one surface shows notifications inline, so their texts must be read. */
    val anyInlineNotifications: Boolean
        get() = inlineNotificationsFavorites || inlineNotificationsFolders || inlineNotificationsAppList

    /** Typography scale for the Home screen. */
    val homeTextScale: Float
        get() = if (separateTextSizes) textScaleForAreaSp(homeTextSizeSp) else textSizeScale

    /** Typography scale for the app drawer: A–Z list, recent installs and search. */
    val drawerTextScale: Float
        get() = if (separateTextSizes) textScaleForAreaSp(drawerTextSizeSp) else textSizeScale
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "openlauncher_prefs")

@Singleton
class PrefsRepository internal constructor(
    private val dataStore: DataStore<Preferences>,
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(context.dataStore)

    companion object Keys {
        val HIDE_STATUS_BAR = booleanPreferencesKey("hide_status_bar")
        val HIDE_NAV_BAR = booleanPreferencesKey("hide_nav_bar")
        val LEFT_HAND_MODE = booleanPreferencesKey("left_hand_mode")
        val ALPHABET_ON_BOTH_SIDES = booleanPreferencesKey("alphabet_on_both_sides")
        val TEXT_SIZE_SCALE = intPreferencesKey("text_size_scale")
        val SEPARATE_TEXT_SIZES = booleanPreferencesKey("separate_text_sizes")
        /** App-name size on Home, in sp; unset follows [TEXT_SIZE_SCALE]. */
        val HOME_TEXT_SIZE_SP = intPreferencesKey("home_text_size_sp")
        /** App-name size in the drawer, in sp; unset follows [TEXT_SIZE_SCALE]. */
        val DRAWER_TEXT_SIZE_SP = intPreferencesKey("drawer_text_size_sp")
        val SHOW_MEDIA_WIDGET = booleanPreferencesKey("show_media_widget")
        val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
        val CLOCK_FONT_PRESET = stringPreferencesKey("clock_font_preset")
        val CLOCK_FONT_WEIGHT = stringPreferencesKey("clock_font_weight")
        val CLOCK_FONT_CUSTOM_NAME = stringPreferencesKey("clock_font_custom_name")
        val APP_FONT_PRESET = stringPreferencesKey("app_font_preset")
        val APP_FONT_CUSTOM_NAME = stringPreferencesKey("app_font_custom_name")
        val SHOW_NOTIFICATION_PREVIEWS = booleanPreferencesKey("show_notification_previews")
        val INLINE_NOTIFICATIONS_FAVORITES = booleanPreferencesKey("inline_notifications_favorites")
        val INLINE_NOTIFICATIONS_FOLDERS = booleanPreferencesKey("inline_notifications_folders")
        val INLINE_NOTIFICATIONS_APP_LIST = booleanPreferencesKey("inline_notifications_app_list")
        val WALLPAPER_DIM_PERCENT = intPreferencesKey("wallpaper_dim_percent")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val CLOCK_FORMAT = stringPreferencesKey("clock_format")
        val SHOW_CLOCK = booleanPreferencesKey("show_clock")
        val CLOCK_POSITION_PERCENT = intPreferencesKey("clock_position_percent")
        val SHOW_GEMINI_BAR = booleanPreferencesKey("show_gemini_bar")
        val DOUBLE_TAP_TO_LOCK = booleanPreferencesKey("double_tap_to_lock")
        val SHOW_ALPHABET_ON_HOME = booleanPreferencesKey("show_alphabet_on_home")
        val ALPHABET_RAIL_POSITION_PERCENT = intPreferencesKey("alphabet_rail_position_percent")
        val BOTTOM_BAR_MODE = stringPreferencesKey("bottom_bar_mode")
        val WEB_SEARCH_ENGINE = stringPreferencesKey("web_search_engine")
        val SEARCH_CONTACTS = booleanPreferencesKey("search_contacts")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SWIPE_RIGHT_ACTION = stringPreferencesKey("swipe_right_action")
        val SWIPE_LEFT_ACTION = stringPreferencesKey("swipe_left_action")
        /** `AppInfo.appKey`s (`package|userSerial`) the user hid from the drawer. */
        val HIDDEN_APP_KEYS = stringSetPreferencesKey("hidden_app_keys")
        /** Names the user gave apps, as `appKey` + separator + label entries. */
        val CUSTOM_APP_LABELS = stringSetPreferencesKey("custom_app_labels")
        /** Icons the user picked, as `appKey` + separator + `AppIconOverride.id` entries. */
        val CUSTOM_APP_ICONS = stringSetPreferencesKey("custom_app_icons")
        val SHOW_HOME_WIDGETS = booleanPreferencesKey("show_home_widgets")
        val SHOW_QUICK_CHIPS = booleanPreferencesKey("show_quick_chips")
        val QUICK_CHIPS_RAW = stringPreferencesKey("quick_chips_raw")
        val SHOW_QUICK_BUTTON = booleanPreferencesKey("show_quick_button")
        val QUICK_BUTTON_TAP_ACTION = stringPreferencesKey("quick_button_tap_action")
        val QUICK_BUTTON_SWIPE_UP_ACTION = stringPreferencesKey("quick_button_swipe_up_action")
        val MUTED_HUB_PACKAGES = stringSetPreferencesKey("muted_hub_packages")
        /** Device-local CalendarContract._ID values the user unticked from NOW & Timeline. */
        val HIDDEN_CALENDAR_IDS = stringSetPreferencesKey("hidden_calendar_ids")
        val SHOW_FAVORITE_LABELS = booleanPreferencesKey("show_favorite_labels")
        val FAVORITES_DISPLAY_MODE = stringPreferencesKey("favorites_display_mode")
        val SHOW_FAVORITES_ON_HOME = booleanPreferencesKey("show_favorites_on_home")
        val DRAWER_FOLDERS_MODE = stringPreferencesKey("drawer_folders_mode")
        val FOLDER_ICON_STYLE = stringPreferencesKey("folder_icon_style")
        val FOLDER_OPEN_STYLE = stringPreferencesKey("folder_open_style")
        val HOME_WIDGETS_RAW = stringPreferencesKey("home_widgets_raw")
        val WIDGET_PLACEMENTS_RAW = stringPreferencesKey("widget_placements_raw")
        val SELECTED_WALLPAPER_ID = stringPreferencesKey("selected_wallpaper_id")
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val SELECTED_THEME_ID = stringPreferencesKey("selected_theme_id")
        val CLOCK_THEME = stringPreferencesKey("clock_theme")
        val ICON_ACCENT_MODE = stringPreferencesKey("icon_accent_mode")
        val WIDGET_CAROUSEL_HEIGHT = stringPreferencesKey("widget_carousel_height")
        val WIDGET_MONOCHROME_THEME = booleanPreferencesKey("widget_monochrome_theme")
        val WIDGET_CORNER_RADIUS_DP = intPreferencesKey("widget_corner_radius_dp")
        val HOME_LAYOUT_MODE = stringPreferencesKey("home_layout_mode")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val SHOW_AGENDA_HEADER = booleanPreferencesKey("show_agenda_header")
        val SHOW_WEATHER_HEADER = booleanPreferencesKey("show_weather_header")
        val SHOW_FOCUS_DIGEST = booleanPreferencesKey("show_focus_digest")
        val SHOW_FOCUS_PROFILES_BAR = booleanPreferencesKey("show_focus_profiles_bar")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val ALLOW_HOME_ROTATION = booleanPreferencesKey("allow_home_rotation")
        val SHOW_BATTERY = booleanPreferencesKey("show_battery")
        val SHOW_CLOCK_DATE = booleanPreferencesKey("show_clock_date")
        val WEATHER_UNITS = stringPreferencesKey("weather_units")
        val TWO_COLUMN_LARGE_SCREEN = booleanPreferencesKey("two_column_large_screen")
        val SMART_SORT = booleanPreferencesKey("smart_sort")
        val PITCH_BLACK = booleanPreferencesKey("pitch_black")
        val NOTIFICATION_SUMMARY = booleanPreferencesKey("notification_summary")
        val NOTIFICATION_SUMMARY_EXCLUDE_CONVERSATIONS = booleanPreferencesKey("notification_summary_exclude_conversations")
        val NOTIFICATION_SUMMARY_INCLUDE_SILENT = booleanPreferencesKey("notification_summary_include_silent")
        val USAGE_BREAKER = booleanPreferencesKey("usage_breaker")
        val USAGE_BREAKER_LIMIT_MINUTES = intPreferencesKey("usage_breaker_limit_minutes")
        /** Id of the currently active Focus profile; null resolves to the first by orderIndex. */
        val ACTIVE_FOCUS_PROFILE_ID = intPreferencesKey("active_focus_profile_id")
        val DEV_PRO_UNLOCK = booleanPreferencesKey("dev_pro_unlock")
        val HEADER_STYLE = stringPreferencesKey("header_style")
        val AGENT_NOTIFICATION_SOURCES = stringPreferencesKey("agent_notification_sources")
        val AGENT_COMPANION_ENABLED = booleanPreferencesKey("agent_companion_enabled")
        val AGENT_PINNED_AGENTS = stringPreferencesKey("agent_pinned_agents")
        val AGENT_HIDDEN_AGENTS = stringPreferencesKey("agent_hidden_agents")
        val SHOW_AGENTS_ON_HOME = booleanPreferencesKey("show_agents_on_home")
    }

    /** Apps hidden from the drawer (A–Z, Work, recent installs); search shows them only on an exact full-name match. */
    val hiddenAppKeys: Flow<Set<String>> = dataStore.data
        .map { it[HIDDEN_APP_KEYS] ?: emptySet() }
        .distinctUntilChanged()

    /** `appKey -> name` for apps the user renamed. */
    val customAppLabels: Flow<Map<String, String>> = dataStore.data
        .map { decodeCustomAppLabels(it[CUSTOM_APP_LABELS] ?: emptySet()) }
        .distinctUntilChanged()

    /** `appKey -> AppIconOverride.id` for apps with a picked icon. */
    val customAppIcons: Flow<Map<String, String>> = dataStore.data
        .map { decodeAppKeyValues(it[CUSTOM_APP_ICONS] ?: emptySet()) }
        .distinctUntilChanged()

    val themeMode: Flow<ThemeMode> = dataStore.data
        .map { ThemeMode.fromId(it[THEME_MODE]) }
        .distinctUntilChanged()

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.id }
    }

    val textSizeScale: Flow<Float> = dataStore.data.map { prefs ->
        textScaleOf(prefs)
    }.distinctUntilChanged()

    val appFontPreset: Flow<AppFontPreset> = dataStore.data
        .map { AppFontPreset.fromId(it[APP_FONT_PRESET]) }
        .distinctUntilChanged()

    private fun textScaleOf(prefs: Preferences): Float =
        clampTextScalePercent(prefs[TEXT_SIZE_SCALE] ?: DEFAULT_TEXT_SCALE_PERCENT) / 100f

    val homePrefs: Flow<HomePrefs> = dataStore.data.map { p ->
        val resolvedBottomBarMode = p[BOTTOM_BAR_MODE]?.let { BottomBarMode.fromId(it).id }
            ?: if (p[SHOW_GEMINI_BAR] == true) BottomBarMode.GEMINI.id else BottomBarMode.NONE.id
        val resolvedFavoritesDisplayMode = p[FAVORITES_DISPLAY_MODE]?.let { FavoritesDisplayMode.fromId(it) }
            ?: if (p[SHOW_FAVORITE_LABELS] == false) FavoritesDisplayMode.ICONS_ONLY else FavoritesDisplayMode.DEFAULT
        val textScale = textScaleOf(p)
        HomePrefs(
            hideStatusBar = p[HIDE_STATUS_BAR] ?: true,
            hideNavBar = p[HIDE_NAV_BAR] ?: true,
            leftHandMode = p[LEFT_HAND_MODE] ?: false,
            alphabetOnBothSides = p[ALPHABET_ON_BOTH_SIDES] ?: false,
            textSizeScale = textScale,
            separateTextSizes = p[SEPARATE_TEXT_SIZES] ?: false,
            homeTextSizeSp = p[HOME_TEXT_SIZE_SP]?.let(::clampAreaTextSp) ?: areaTextSpForScale(textScale),
            drawerTextSizeSp = p[DRAWER_TEXT_SIZE_SP]?.let(::clampAreaTextSp) ?: areaTextSpForScale(textScale),
            showMediaWidget = p[SHOW_MEDIA_WIDGET] ?: true,
            iconPackPackage = p[ICON_PACK_PACKAGE]?.takeIf { it.isNotBlank() },
            clockFontPreset = ClockFontPreset.fromId(p[CLOCK_FONT_PRESET]).id,
            clockFontWeight = p[CLOCK_FONT_WEIGHT]?.let { ClockFontWeight.fromId(it).id }
                ?: if (p[CLOCK_FONT_PRESET] == ClockFontPreset.LEGACY_JOSEFIN_LIGHT_ID) {
                    ClockFontWeight.LIGHT.id
                } else {
                    ClockFontWeight.BOLD.id
                },
            clockFontCustomName = p[CLOCK_FONT_CUSTOM_NAME]?.takeIf { it.isNotBlank() },
            appFontPreset = AppFontPreset.fromId(p[APP_FONT_PRESET]).id,
            appFontCustomName = p[APP_FONT_CUSTOM_NAME]?.takeIf { it.isNotBlank() },
            showNotificationPreviews = p[SHOW_NOTIFICATION_PREVIEWS] ?: true,
            inlineNotificationsFavorites = p[INLINE_NOTIFICATIONS_FAVORITES] ?: false,
            inlineNotificationsFolders = p[INLINE_NOTIFICATIONS_FOLDERS] ?: false,
            inlineNotificationsAppList = p[INLINE_NOTIFICATIONS_APP_LIST] ?: false,
            wallpaperDimPercent = (p[WALLPAPER_DIM_PERCENT] ?: 0).coerceIn(0, 70),
            clockStyle = p[CLOCK_STYLE] ?: ClockStyle.OUTLINE.id,
            clockFormat = ClockFormat.fromId(p[CLOCK_FORMAT]).id,
            showClock = p[SHOW_CLOCK] ?: true,
            clockPositionPercent = (p[CLOCK_POSITION_PERCENT] ?: DEFAULT_CLOCK_POSITION_PERCENT)
                .coerceIn(MIN_CLOCK_POSITION_PERCENT, MAX_CLOCK_POSITION_PERCENT),
            showGeminiBar = resolvedBottomBarMode == BottomBarMode.GEMINI.id,
            doubleTapToLock = p[DOUBLE_TAP_TO_LOCK] ?: false,
            showAlphabetOnHome = p[SHOW_ALPHABET_ON_HOME] ?: false,
            alphabetRailPositionPercent = (p[ALPHABET_RAIL_POSITION_PERCENT] ?: 50).coerceIn(0, 100),
            bottomBarMode = resolvedBottomBarMode,
            webSearchEngine = WebSearchEngine.fromId(p[WEB_SEARCH_ENGINE]).id,
            searchContacts = p[SEARCH_CONTACTS] ?: false,
            swipeRightAction = HomeSwipeAction.fromStorageValue(p[SWIPE_RIGHT_ACTION]).toStorageValue(),
            swipeLeftAction = HomeSwipeAction.fromStorageValue(p[SWIPE_LEFT_ACTION]).toStorageValue(),
            showHomeWidgets = p[SHOW_HOME_WIDGETS] ?: true,
            showQuickChips = p[SHOW_QUICK_CHIPS] ?: false,
            quickChips = parseQuickChips(p[QUICK_CHIPS_RAW]),
            showQuickButton = p[SHOW_QUICK_BUTTON] ?: false,
            quickButtonTapAction = QuickButtonAction.fromStorageValue(
                p[QUICK_BUTTON_TAP_ACTION],
                DEFAULT_QUICK_BUTTON_TAP,
            ).toStorageValue(),
            quickButtonSwipeUpAction = QuickButtonAction.fromStorageValue(
                p[QUICK_BUTTON_SWIPE_UP_ACTION],
                DEFAULT_QUICK_BUTTON_SWIPE_UP,
            ).toStorageValue(),
            mutedHubPackages = p[MUTED_HUB_PACKAGES] ?: emptySet(),
            hiddenCalendarIds = (p[HIDDEN_CALENDAR_IDS] ?: emptySet())
                .mapNotNullTo(HashSet()) { it.toLongOrNull() },
            showFavoriteLabels = resolvedFavoritesDisplayMode.showLabel,
            favoritesDisplayMode = resolvedFavoritesDisplayMode.id,
            showFavoritesOnHome = p[SHOW_FAVORITES_ON_HOME] ?: true,
            drawerFoldersMode = DrawerFoldersMode.fromId(p[DRAWER_FOLDERS_MODE]).id,
            folderIconStyle = FolderIconStyle.fromId(p[FOLDER_ICON_STYLE]).id,
            folderOpenStyle = FolderOpenStyle.fromId(p[FOLDER_OPEN_STYLE]).id,
            homeWidgets = parseStoredHomeWidgets(p[HOME_WIDGETS_RAW]),
            widgetPlacements = parseWidgetPlacements(p[WIDGET_PLACEMENTS_RAW]).ifEmpty {
                migrateLegacyWidgets(parseStoredHomeWidgets(p[HOME_WIDGETS_RAW]))
            },
            selectedWallpaperId = p[SELECTED_WALLPAPER_ID]?.takeIf { it.isNotBlank() },
            iconStyle = p[ICON_STYLE] ?: "ORIGINAL",
            iconShape = p[ICON_SHAPE] ?: "none",
            selectedThemeId = p[SELECTED_THEME_ID]?.takeIf { it.isNotBlank() },
            clockTheme = p[CLOCK_THEME] ?: "EDITORIAL",
            iconAccentMode = p[ICON_ACCENT_MODE] ?: "wallpaper",
            widgetCarouselHeight = WidgetCarouselHeight.fromId(p[WIDGET_CAROUSEL_HEIGHT]).id,
            widgetMonochromeTheme = p[WIDGET_MONOCHROME_THEME] ?: true,
            widgetCornerRadiusDp = p[WIDGET_CORNER_RADIUS_DP]?.let(::clampWidgetCornerRadiusDp)
                ?: WIDGET_CORNER_RADIUS_AUTO,
            homeLayoutMode = HomeLayoutMode.fromId(p[HOME_LAYOUT_MODE]).id,
            gridColumns = HomeLayoutMode.clampGridColumns(
                p[GRID_COLUMNS] ?: HomeLayoutMode.DEFAULT_GRID_COLUMNS,
            ),
            showAgendaHeader = p[SHOW_AGENDA_HEADER] ?: false,
            showWeatherHeader = p[SHOW_WEATHER_HEADER] ?: false,
            showFocusDigest = p[SHOW_FOCUS_DIGEST] ?: false,
            showFocusProfilesBar = p[SHOW_FOCUS_PROFILES_BAR] ?: false,
            hapticFeedback = p[HAPTIC_FEEDBACK] ?: true,
            allowHomeRotation = p[ALLOW_HOME_ROTATION] ?: false,
            showBattery = p[SHOW_BATTERY] ?: false,
            showClockDate = p[SHOW_CLOCK_DATE] ?: true,
            weatherUnits = p[WEATHER_UNITS] ?: "celsius",
            twoColumnLargeScreen = p[TWO_COLUMN_LARGE_SCREEN] ?: false,
            smartSort = p[SMART_SORT] ?: false,
            pitchBlack = p[PITCH_BLACK] ?: false,
            notificationSummary = p[NOTIFICATION_SUMMARY] ?: false,
            notificationSummaryExcludeConversations = p[NOTIFICATION_SUMMARY_EXCLUDE_CONVERSATIONS] ?: true,
            notificationSummaryIncludeSilent = p[NOTIFICATION_SUMMARY_INCLUDE_SILENT] ?: false,
            usageBreaker = p[USAGE_BREAKER] ?: false,
            usageBreakerLimitMinutes = p[USAGE_BREAKER_LIMIT_MINUTES] ?: 30,
            activeFocusProfileId = p[ACTIVE_FOCUS_PROFILE_ID],
            headerStyle = HeaderStyle.fromId(p[HEADER_STYLE]).id,
        )
    }.distinctUntilChanged()

    val devProUnlock: Flow<Boolean> = dataStore.data.map { it[DEV_PRO_UNLOCK] ?: false }.distinctUntilChanged()

    val agentPrefs: Flow<AgentPrefs> = dataStore.data.map { p ->
        AgentPrefs(
            notificationSources = parseAgentSourceList(p[AGENT_NOTIFICATION_SOURCES]),
            companionEnabled = p[AGENT_COMPANION_ENABLED] ?: false,
            pinnedAgents = parseAgentKeyList(p[AGENT_PINNED_AGENTS]),
            hiddenAgents = parseAgentKeyList(p[AGENT_HIDDEN_AGENTS]),
            showAgentsOnHome = p[SHOW_AGENTS_ON_HOME] ?: true,
        )
    }.distinctUntilChanged()

    suspend fun setAgentNotificationSource(packageName: String, enabled: Boolean) {
        val clean = packageName.trim()
        if (parseAgentSourceList(clean).size != 1) return
        dataStore.edit { prefs ->
            val current = parseAgentSourceList(prefs[AGENT_NOTIFICATION_SOURCES])
            val updated = if (enabled) current + clean else current - clean
            val serialized = serializeAgentSourceList(updated)
            if (serialized.isEmpty()) prefs.remove(AGENT_NOTIFICATION_SOURCES)
            else prefs[AGENT_NOTIFICATION_SOURCES] = serialized
        }
    }

    suspend fun setAgentCompanionEnabled(enabled: Boolean) {
        dataStore.edit { it[AGENT_COMPANION_ENABLED] = enabled }
    }

    suspend fun setAgentPinned(agentKey: String, pinned: Boolean) {
        updateAgentKeySet(AGENT_PINNED_AGENTS, agentKey, pinned)
    }

    suspend fun setAgentHidden(agentKey: String, hidden: Boolean) {
        updateAgentKeySet(AGENT_HIDDEN_AGENTS, agentKey, hidden)
    }

    private suspend fun updateAgentKeySet(
        key: Preferences.Key<String>,
        agentKey: String,
        include: Boolean,
    ) {
        val clean = agentKey.trim()
        if (parseAgentKeyList(clean).size != 1) return
        dataStore.edit { prefs ->
            val current = parseAgentKeyList(prefs[key])
            val updated = if (include) current + clean else current - clean
            val serialized = serializeAgentKeyList(updated)
            if (serialized.isEmpty()) prefs.remove(key) else prefs[key] = serialized
        }
    }

    suspend fun setShowAgentsOnHome(show: Boolean) {
        dataStore.edit { it[SHOW_AGENTS_ON_HOME] = show }
    }

    suspend fun setDevProUnlock(enabled: Boolean) {
        dataStore.edit { it[DEV_PRO_UNLOCK] = enabled }
    }

    suspend fun setHideStatusBar(hide: Boolean) {
        dataStore.edit { it[HIDE_STATUS_BAR] = hide }
    }

    suspend fun setHideNavBar(hide: Boolean) {
        dataStore.edit { it[HIDE_NAV_BAR] = hide }
    }

    suspend fun setLeftHandMode(enabled: Boolean) {
        dataStore.edit { it[LEFT_HAND_MODE] = enabled }
    }

    suspend fun setAlphabetOnBothSides(enabled: Boolean) {
        dataStore.edit { it[ALPHABET_ON_BOTH_SIDES] = enabled }
    }

    suspend fun setTextSizeScale(scalePercent: Int) {
        dataStore.edit { it[TEXT_SIZE_SCALE] = clampTextScalePercent(scalePercent) }
    }

    /**
     * Turning separate sizes on saves the sizes Home and the drawer show at that moment, so
     * nothing changes on screen and later app text changes no longer move them.
     */
    suspend fun setSeparateTextSizes(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[SEPARATE_TEXT_SIZES] = enabled
            if (enabled) {
                val current = areaTextSpForScale(textScaleOf(prefs))
                if (prefs[HOME_TEXT_SIZE_SP] == null) prefs[HOME_TEXT_SIZE_SP] = current
                if (prefs[DRAWER_TEXT_SIZE_SP] == null) prefs[DRAWER_TEXT_SIZE_SP] = current
            }
        }
    }

    suspend fun setHomeTextSizeSp(sp: Int) {
        dataStore.edit { it[HOME_TEXT_SIZE_SP] = clampAreaTextSp(sp) }
    }

    suspend fun setDrawerTextSizeSp(sp: Int) {
        dataStore.edit { it[DRAWER_TEXT_SIZE_SP] = clampAreaTextSp(sp) }
    }

    suspend fun setShowMediaWidget(show: Boolean) {
        dataStore.edit { it[SHOW_MEDIA_WIDGET] = show }
    }

    suspend fun setIconPackPackage(packageName: String?) {
        dataStore.edit { prefs ->
            val trimmed = packageName?.trim().orEmpty()
            if (trimmed.isEmpty()) {
                prefs.remove(ICON_PACK_PACKAGE)
            } else {
                prefs[ICON_PACK_PACKAGE] = trimmed
            }
        }
    }

    suspend fun setClockFont(presetId: String, customName: String? = null) {
        val resolved = ClockFontPreset.fromId(presetId)
        dataStore.edit { prefs ->
            prefs[CLOCK_FONT_PRESET] = resolved.id
            val trimmedCustom = customName?.trim().orEmpty()
            if (trimmedCustom.isNotEmpty()) {
                prefs[CLOCK_FONT_CUSTOM_NAME] = trimmedCustom
            } else if (resolved != ClockFontPreset.CUSTOM) {
                // Preserve existing custom font display name unless switching away only leaves it untouched
            }
        }
    }

    suspend fun setClockFontWeight(weightId: String) {
        dataStore.edit { it[CLOCK_FONT_WEIGHT] = ClockFontWeight.fromId(weightId).id }
    }

    suspend fun setAppFont(presetId: String, customName: String? = null) {
        val resolved = AppFontPreset.fromId(presetId)
        dataStore.edit { prefs ->
            prefs[APP_FONT_PRESET] = resolved.id
            val trimmedCustom = customName?.trim().orEmpty()
            if (trimmedCustom.isNotEmpty()) {
                prefs[APP_FONT_CUSTOM_NAME] = trimmedCustom
            }
        }
    }

    suspend fun setShowNotificationPreviews(show: Boolean) {
        dataStore.edit { it[SHOW_NOTIFICATION_PREVIEWS] = show }
    }

    suspend fun setInlineNotificationsFavorites(enabled: Boolean) {
        dataStore.edit { it[INLINE_NOTIFICATIONS_FAVORITES] = enabled }
    }

    suspend fun setInlineNotificationsFolders(enabled: Boolean) {
        dataStore.edit { it[INLINE_NOTIFICATIONS_FOLDERS] = enabled }
    }

    suspend fun setInlineNotificationsAppList(enabled: Boolean) {
        dataStore.edit { it[INLINE_NOTIFICATIONS_APP_LIST] = enabled }
    }

    suspend fun setWallpaperDimPercent(percent: Int) {
        dataStore.edit { it[WALLPAPER_DIM_PERCENT] = percent.coerceIn(0, 70) }
    }

    suspend fun setClockStyle(styleId: String) {
        dataStore.edit { it[CLOCK_STYLE] = ClockStyle.fromId(styleId).id }
    }

    suspend fun setClockFormat(formatId: String) {
        dataStore.edit { it[CLOCK_FORMAT] = ClockFormat.fromId(formatId).id }
    }

    suspend fun setShowClock(show: Boolean) {
        dataStore.edit { it[SHOW_CLOCK] = show }
    }

    suspend fun setClockPositionPercent(percent: Int) {
        dataStore.edit {
            it[CLOCK_POSITION_PERCENT] = percent.coerceIn(
                MIN_CLOCK_POSITION_PERCENT,
                MAX_CLOCK_POSITION_PERCENT,
            )
        }
    }

    suspend fun setShowGeminiBar(show: Boolean) {
        dataStore.edit {
            it[SHOW_GEMINI_BAR] = show
            it[BOTTOM_BAR_MODE] = if (show) BottomBarMode.GEMINI.id else BottomBarMode.NONE.id
        }
    }

    suspend fun setSearchContacts(enabled: Boolean) {
        dataStore.edit { it[SEARCH_CONTACTS] = enabled }
    }

    suspend fun setDoubleTapToLock(enabled: Boolean) {
        dataStore.edit { it[DOUBLE_TAP_TO_LOCK] = enabled }
    }

    suspend fun setShowAlphabetOnHome(show: Boolean) {
        dataStore.edit { it[SHOW_ALPHABET_ON_HOME] = show }
    }

    suspend fun setAlphabetRailPositionPercent(percent: Int) {
        dataStore.edit { it[ALPHABET_RAIL_POSITION_PERCENT] = percent.coerceIn(0, 100) }
    }

    suspend fun setBottomBarMode(modeId: String) {
        val resolved = BottomBarMode.fromId(modeId)
        dataStore.edit {
            it[BOTTOM_BAR_MODE] = resolved.id
            it[SHOW_GEMINI_BAR] = resolved == BottomBarMode.GEMINI
        }
    }

    suspend fun setWebSearchEngine(engineId: String) {
        dataStore.edit { it[WEB_SEARCH_ENGINE] = WebSearchEngine.fromId(engineId).id }
    }

    suspend fun setSwipeRightAction(action: HomeSwipeAction) {
        setSwipeAction(SWIPE_RIGHT_ACTION, action)
    }

    suspend fun setSwipeLeftAction(action: HomeSwipeAction) {
        setSwipeAction(SWIPE_LEFT_ACTION, action)
    }

    private suspend fun setSwipeAction(
        key: Preferences.Key<String>,
        action: HomeSwipeAction,
    ) {
        dataStore.edit { prefs ->
            val value = action.toStorageValue()
            if (value == null) {
                prefs.remove(key)
            } else {
                prefs[key] = value
            }
        }
    }

    suspend fun setAppHidden(appKey: String, hidden: Boolean) {
        if (appKey.isBlank()) return
        dataStore.edit { prefs ->
            val current = prefs[HIDDEN_APP_KEYS] ?: emptySet()
            val updated = if (hidden) current + appKey else current - appKey
            if (updated.isEmpty()) {
                prefs.remove(HIDDEN_APP_KEYS)
            } else {
                prefs[HIDDEN_APP_KEYS] = updated
            }
        }
    }

    /** Saves [label] as the name of [appKey]; a blank label restores the system name. */
    suspend fun setCustomAppLabel(appKey: String, label: String?) {
        if (appKey.isBlank()) return
        val clean = label?.let(::sanitizeCustomAppLabel).orEmpty()
        dataStore.edit { prefs ->
            val current = decodeCustomAppLabels(prefs[CUSTOM_APP_LABELS] ?: emptySet())
            val updated = if (clean.isEmpty()) current - appKey else current + (appKey to clean)
            if (updated.isEmpty()) {
                prefs.remove(CUSTOM_APP_LABELS)
            } else {
                prefs[CUSTOM_APP_LABELS] = encodeCustomAppLabels(updated)
            }
        }
    }

    /** Saves the icon picked for [appKey]; null goes back to the icon pack default. */
    suspend fun setCustomAppIcon(appKey: String, overrideId: String?) {
        if (appKey.isBlank()) return
        dataStore.edit { prefs ->
            val current = decodeAppKeyValues(prefs[CUSTOM_APP_ICONS] ?: emptySet())
            val updated = if (overrideId.isNullOrBlank()) current - appKey else current + (appKey to overrideId)
            if (updated.isEmpty()) {
                prefs.remove(CUSTOM_APP_ICONS)
            } else {
                prefs[CUSTOM_APP_ICONS] = encodeAppKeyValues(updated)
            }
        }
    }

    suspend fun setShowHomeWidgets(show: Boolean) {
        dataStore.edit { it[SHOW_HOME_WIDGETS] = show }
    }

    suspend fun setShowQuickChips(show: Boolean) {
        dataStore.edit { it[SHOW_QUICK_CHIPS] = show }
    }

    suspend fun setQuickChips(chips: List<QuickChip>) {
        dataStore.edit { it[QUICK_CHIPS_RAW] = serializeQuickChips(chips) }
    }

    suspend fun setShowQuickButton(show: Boolean) {
        dataStore.edit { it[SHOW_QUICK_BUTTON] = show }
    }

    suspend fun setQuickButtonTapAction(action: QuickButtonAction) {
        dataStore.edit { it[QUICK_BUTTON_TAP_ACTION] = action.toStorageValue() }
    }

    suspend fun setQuickButtonSwipeUpAction(action: QuickButtonAction) {
        dataStore.edit { it[QUICK_BUTTON_SWIPE_UP_ACTION] = action.toStorageValue() }
    }

    suspend fun setHubPackageMuted(packageName: String, muted: Boolean) {
        if (packageName.isBlank()) return
        dataStore.edit { prefs ->
            val current = prefs[MUTED_HUB_PACKAGES] ?: emptySet()
            val updated = if (muted) current + packageName else current - packageName
            if (updated.isEmpty()) {
                prefs.remove(MUTED_HUB_PACKAGES)
            } else {
                prefs[MUTED_HUB_PACKAGES] = updated
            }
        }
    }

    suspend fun setCalendarHidden(calendarId: Long, hidden: Boolean) {
        val key = calendarId.toString()
        dataStore.edit { prefs ->
            val current = prefs[HIDDEN_CALENDAR_IDS] ?: emptySet()
            val updated = if (hidden) current + key else current - key
            if (updated.isEmpty()) {
                prefs.remove(HIDDEN_CALENDAR_IDS)
            } else {
                prefs[HIDDEN_CALENDAR_IDS] = updated
            }
        }
    }

    suspend fun setHiddenCalendarIds(ids: Set<Long>) {
        dataStore.edit { prefs ->
            if (ids.isEmpty()) {
                prefs.remove(HIDDEN_CALENDAR_IDS)
            } else {
                prefs[HIDDEN_CALENDAR_IDS] = ids.mapTo(HashSet()) { it.toString() }
            }
        }
    }

    suspend fun setFavoritesDisplayMode(mode: FavoritesDisplayMode) {
        dataStore.edit { prefs ->
            prefs[FAVORITES_DISPLAY_MODE] = mode.id
            prefs[SHOW_FAVORITE_LABELS] = mode.showLabel
        }
    }

    suspend fun setShowFavoritesOnHome(show: Boolean) {
        dataStore.edit { it[SHOW_FAVORITES_ON_HOME] = show }
    }

    suspend fun setDrawerFoldersMode(mode: DrawerFoldersMode) {
        dataStore.edit { it[DRAWER_FOLDERS_MODE] = mode.id }
    }

    suspend fun setFolderIconStyle(style: FolderIconStyle) {
        dataStore.edit { it[FOLDER_ICON_STYLE] = style.id }
    }

    suspend fun setFolderOpenStyle(style: FolderOpenStyle) {
        dataStore.edit { it[FOLDER_OPEN_STYLE] = style.id }
    }

    suspend fun setShowFavoriteLabels(show: Boolean) {
        setFavoritesDisplayMode(if (show) FavoritesDisplayMode.DEFAULT else FavoritesDisplayMode.ICONS_ONLY)
    }

    suspend fun setHomeWidgets(widgets: List<StoredHomeWidget>) {
        dataStore.edit { prefs ->
            val serialized = serializeStoredHomeWidgets(widgets)
            if (serialized.isEmpty()) {
                prefs.remove(HOME_WIDGETS_RAW)
            } else {
                prefs[HOME_WIDGETS_RAW] = serialized
            }
        }
    }

    suspend fun addHomeWidget(widget: StoredHomeWidget) {
        if (widget.appWidgetId <= 0 || widget.packageName.isBlank()) return
        dataStore.edit { prefs ->
            val current = parseStoredHomeWidgets(prefs[HOME_WIDGETS_RAW])
            if (current.any { it.appWidgetId == widget.appWidgetId } || current.size >= MAX_HOME_WIDGETS) {
                return@edit
            }
            prefs[HOME_WIDGETS_RAW] = serializeStoredHomeWidgets(current + widget)
        }
    }

    suspend fun removeHomeWidget(appWidgetId: Int) {
        dataStore.edit { prefs ->
            val updated = parseStoredHomeWidgets(prefs[HOME_WIDGETS_RAW])
                .filterNot { it.appWidgetId == appWidgetId }
            val serialized = serializeStoredHomeWidgets(updated)
            if (serialized.isEmpty()) {
                prefs.remove(HOME_WIDGETS_RAW)
            } else {
                prefs[HOME_WIDGETS_RAW] = serialized
            }
        }
    }

    suspend fun setWidgetCarouselHeight(heightId: String) {
        dataStore.edit { it[WIDGET_CAROUSEL_HEIGHT] = WidgetCarouselHeight.fromId(heightId).id }
    }

    suspend fun setWidgetMonochromeTheme(enabled: Boolean) {
        dataStore.edit { it[WIDGET_MONOCHROME_THEME] = enabled }
    }

    suspend fun setWidgetCornerRadiusDp(radiusDp: Int) {
        dataStore.edit { it[WIDGET_CORNER_RADIUS_DP] = clampWidgetCornerRadiusDp(radiusDp) }
    }

    suspend fun setHomeWidgetPlacements(placements: List<WidgetPlacement>) {
        dataStore.edit { prefs ->
            val serialized = serializeWidgetPlacements(placements)
            if (serialized.isEmpty()) prefs.remove(WIDGET_PLACEMENTS_RAW) else prefs[WIDGET_PLACEMENTS_RAW] = serialized
        }
    }

    suspend fun setSelectedWallpaperId(id: String?) {
        dataStore.edit { prefs ->
            if (id.isNullOrBlank()) prefs.remove(SELECTED_WALLPAPER_ID) else prefs[SELECTED_WALLPAPER_ID] = id
        }
    }

    suspend fun setIconStyle(style: io.github.bonfiglioalessio.openlauncher.trellis.theme.IconStyle) {
        dataStore.edit { it[ICON_STYLE] = style.name }
    }

    suspend fun setIconShape(shape: String) {
        dataStore.edit { it[ICON_SHAPE] = shape }
    }

    suspend fun setSelectedThemeId(id: String?) {
        dataStore.edit { prefs ->
            if (id.isNullOrBlank()) prefs.remove(SELECTED_THEME_ID) else prefs[SELECTED_THEME_ID] = id
        }
    }

    suspend fun setClockTheme(theme: io.github.bonfiglioalessio.openlauncher.trellis.theme.ClockTheme) {
        dataStore.edit { it[CLOCK_THEME] = theme.name }
    }

    suspend fun setIconAccentMode(mode: io.github.bonfiglioalessio.openlauncher.trellis.theme.IconAccentMode) {
        dataStore.edit { it[ICON_ACCENT_MODE] = mode.id }
    }

    suspend fun setHomeLayoutMode(mode: HomeLayoutMode) {
        dataStore.edit { it[HOME_LAYOUT_MODE] = mode.id }
    }

    suspend fun setGridColumns(columns: Int) {
        dataStore.edit { it[GRID_COLUMNS] = HomeLayoutMode.clampGridColumns(columns) }
    }

    suspend fun setShowAgendaHeader(show: Boolean) {
        dataStore.edit { it[SHOW_AGENDA_HEADER] = show }
    }

    suspend fun setShowWeatherHeader(show: Boolean) {
        dataStore.edit { it[SHOW_WEATHER_HEADER] = show }
    }

    suspend fun setShowFocusDigest(show: Boolean) {
        dataStore.edit { it[SHOW_FOCUS_DIGEST] = show }
    }

    suspend fun setShowFocusProfilesBar(show: Boolean) {
        dataStore.edit { it[SHOW_FOCUS_PROFILES_BAR] = show }
    }

    suspend fun setHapticFeedback(enabled: Boolean) { dataStore.edit { it[HAPTIC_FEEDBACK] = enabled } }
    suspend fun setAllowHomeRotation(enabled: Boolean) { dataStore.edit { it[ALLOW_HOME_ROTATION] = enabled } }
    suspend fun setShowBattery(enabled: Boolean) { dataStore.edit { it[SHOW_BATTERY] = enabled } }
    suspend fun setShowClockDate(enabled: Boolean) { dataStore.edit { it[SHOW_CLOCK_DATE] = enabled } }
    suspend fun setWeatherUnits(units: String) { dataStore.edit { it[WEATHER_UNITS] = units } }
    suspend fun setTwoColumnLargeScreen(enabled: Boolean) { dataStore.edit { it[TWO_COLUMN_LARGE_SCREEN] = enabled } }
    suspend fun setSmartSort(enabled: Boolean) { dataStore.edit { it[SMART_SORT] = enabled } }
    suspend fun setPitchBlack(enabled: Boolean) { dataStore.edit { it[PITCH_BLACK] = enabled } }
    suspend fun setNotificationSummary(enabled: Boolean) { dataStore.edit { it[NOTIFICATION_SUMMARY] = enabled } }
    suspend fun setNotificationSummaryExcludeConversations(enabled: Boolean) { dataStore.edit { it[NOTIFICATION_SUMMARY_EXCLUDE_CONVERSATIONS] = enabled } }
    suspend fun setNotificationSummaryIncludeSilent(enabled: Boolean) { dataStore.edit { it[NOTIFICATION_SUMMARY_INCLUDE_SILENT] = enabled } }
    suspend fun setUsageBreaker(enabled: Boolean) { dataStore.edit { it[USAGE_BREAKER] = enabled } }
    suspend fun setUsageBreakerLimitMinutes(minutes: Int) { dataStore.edit { it[USAGE_BREAKER_LIMIT_MINUTES] = minutes.coerceIn(5, 240) } }

    suspend fun setActiveFocusProfileId(id: Int) {
        dataStore.edit { it[ACTIVE_FOCUS_PROFILE_ID] = id }
    }

    suspend fun setHeaderStyle(style: HeaderStyle) {
        dataStore.edit { it[HEADER_STYLE] = style.id }
    }

    /** The stored values as they are now, for a backup. */
    suspend fun snapshot(): Preferences = dataStore.data.first()

    /**
     * Restores a backup in one edit: every key in [ownedKeys] is cleared, then [values] are written,
     * so settings the backup does not set go back to their defaults.
     */
    suspend fun replaceValues(
        ownedKeys: Collection<Preferences.Key<*>>,
        values: Map<Preferences.Key<*>, Any>,
    ) {
        dataStore.edit { prefs ->
            ownedKeys.forEach { prefs -= it }
            values.forEach { (key, value) ->
                @Suppress("UNCHECKED_CAST")
                prefs[key as Preferences.Key<Any>] = value
            }
        }
    }
}
