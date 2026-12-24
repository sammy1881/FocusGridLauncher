package io.github.bonfiglioalessio.openlauncher.trellis.model

import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileEntity
import io.github.bonfiglioalessio.openlauncher.trellis.pro.ProFeatures

/**
 * Pure validation and sanitization for Focus profile fields and per-profile app overrides.
 *
 * Free of Android/Room dependencies so it can be unit tested on the JVM.
 */
object FocusProfilePolicy {

    private val HEX_COLOR_REGEX = Regex("^#([0-9A-Fa-f]{6})$")

    /** Returns the normalized `#RRGGBB` hex, or `null` when it does not match. */
    fun sanitizeAccentHex(raw: String?): String? {
        val trimmed = raw?.trim() ?: return null
        return trimmed.takeIf { HEX_COLOR_REGEX.matches(it) }?.uppercase()
    }

    /** Returns the 24-bit RGB value for a valid accent hex, or `null`. */
    fun accentRgb(raw: String?): Int? =
        sanitizeAccentHex(raw)?.removePrefix("#")?.toIntOrNull(16)

    /**
     * Resolves the active profile from an ordered snapshot. Falls back to the first profile
     * when the stored id is null/missing, and when Free users point at a Pro-only profile
     * (position beyond [ProFeatures.MAX_FREE_PROFILES]).
     */
    fun resolveActiveProfile(
        profiles: List<FocusProfileEntity>,
        activeId: Int?,
        isPro: Boolean,
    ): FocusProfileEntity? {
        val ordered = profiles.sortedWith(compareBy({ it.orderIndex }, { it.id }))
        val found = activeId?.let { id -> ordered.firstOrNull { it.id == id } }
        if (found != null) {
            val position = ordered.indexOfFirst { it.id == found.id } + 1
            if (isPro || position <= ProFeatures.MAX_FREE_PROFILES) return found
        }
        return ordered.firstOrNull()
    }

    /** Clamps a wallpaper dim amount to 0.0–1.0. */
    fun clampDimAmount(value: Float): Float = value.coerceIn(0f, 1f)

    /** True when [appKey] is a plausible `package|serial` key (never blank, serial is numeric). */
    fun isValidAppKey(appKey: String): Boolean {
        if (appKey.isBlank()) return false
        val parts = appKey.split('|', limit = 2)
        if (parts.size != 2) return false
        if (parts[0].isBlank()) return false
        val serial = parts[1]
        return serial.isEmpty() || serial.all { it.isDigit() }
    }

    /**
     * Applies a profile's override list to a set of favorite app keys, returning the keys that
     * should be visible. An override with `isHidden = true` hides the app; `isHidden = false`
     * or `null` leaves it visible. Private Space keys (never stored) are unaffected.
     */
    fun applyHiddenOverrides(
        appKeys: List<String>,
        overrides: List<FocusProfileAppOverride>,
    ): List<String> {
        val hiddenKeys = overrides
            .filter { it.isHidden == true }
            .mapTo(HashSet()) { it.appKey }
        if (hiddenKeys.isEmpty()) return appKeys
        return appKeys.filterNot { it in hiddenKeys }
    }

    /**
     * Returns the app keys that a profile pins, in override order. Used to sort favorites
     * so pinned apps appear first.
     */
    fun pinnedAppKeys(overrides: List<FocusProfileAppOverride>): Set<String> =
        overrides.filter { it.isPinned == true }.mapTo(HashSet()) { it.appKey }

    /**
     * Orders [appKeys] so pinned apps come first (in their original relative order), followed
     * by the rest. Keys not in the override list keep their position.
     */
    fun applyPinnedOrder(
        appKeys: List<String>,
        overrides: List<FocusProfileAppOverride>,
    ): List<String> {
        val pinned = pinnedAppKeys(overrides)
        if (pinned.isEmpty()) return appKeys
        val pinnedOrdered = appKeys.filter { it in pinned }
        val rest = appKeys.filterNot { it in pinned }
        return pinnedOrdered + rest
    }

    /**
     * Resolves the swipe-up action URI for an app key under the active profile, or null when
     * no override exists.
     */
    fun resolveSwipeUpAction(
        appKey: String,
        overrides: List<FocusProfileAppOverride>,
    ): String? = overrides.firstOrNull { it.appKey == appKey }?.swipeUpActionUri
}

/**
 * Minimal snapshot of a profile app override used by the pure policy helpers. The Room entity
 * and the repository both map to this.
 */
data class FocusProfileAppOverride(
    val appKey: String,
    val isPinned: Boolean? = null,
    val isHidden: Boolean? = null,
    val swipeUpActionUri: String? = null,
)