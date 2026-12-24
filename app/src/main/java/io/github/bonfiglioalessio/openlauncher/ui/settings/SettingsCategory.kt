package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.bonfiglioalessio.openlauncher.R

internal enum class SettingsCategory(
    @param:StringRes val titleRes: Int,
    @param:StringRes val subtitleRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    APPEARANCE(
        titleRes = R.string.settings_section_appearance,
        subtitleRes = R.string.settings_category_appearance_desc,
        iconRes = R.drawable.ic_palette,
    ),
    HOME(
        titleRes = R.string.settings_category_home,
        subtitleRes = R.string.settings_category_home_desc,
        iconRes = R.drawable.ic_home,
    ),
    FOCUS_PROFILES(
        titleRes = R.string.settings_category_focus_profiles,
        subtitleRes = R.string.settings_category_focus_profiles_desc,
        iconRes = R.drawable.ic_person,
    ),
    CONTEXT_TRIGGERS(
        titleRes = R.string.settings_category_context_triggers,
        subtitleRes = R.string.settings_category_context_triggers_desc,
        iconRes = R.drawable.ic_bolt,
    ),
    NAVIGATION_AND_SEARCH(
        titleRes = R.string.settings_category_navigation_search,
        subtitleRes = R.string.settings_category_navigation_search_desc,
        iconRes = R.drawable.ic_search,
    ),
    SYSTEM_AND_BACKUP(
        titleRes = R.string.settings_category_system_backup,
        subtitleRes = R.string.settings_category_system_backup_desc,
        iconRes = R.drawable.ic_settings,
    ),
    AGENTS(
        titleRes = R.string.settings_category_agents,
        subtitleRes = R.string.settings_category_agents_desc,
        iconRes = R.drawable.ic_voice_wave,
    ),
}

internal fun SettingsCategory.needsAttention(
    notifAccessMissing: Boolean,
    accessibilityMissing: Boolean,
    contactsPermissionMissing: Boolean,
): Boolean = when (this) {
    SettingsCategory.HOME -> notifAccessMissing
    SettingsCategory.NAVIGATION_AND_SEARCH -> accessibilityMissing || contactsPermissionMissing
    SettingsCategory.APPEARANCE,
    SettingsCategory.FOCUS_PROFILES,
    SettingsCategory.CONTEXT_TRIGGERS,
    SettingsCategory.SYSTEM_AND_BACKUP,
    SettingsCategory.AGENTS,
    -> false
}
