package io.github.bonfiglioalessio.openlauncher.trellis.pro

/**
 * Central Free-vs-Pro feature gate (ported from the old FocusGrid launcher).
 *
 * Free core:
 *  - 2 focus profiles ("Personal" and "Work")
 *  - Up to 6 pinned apps, swipe-up gestures, fuzzy app search, agenda header
 *  - Notification filtering + latest 5 digest entries
 *
 * Pro (lifetime purchase or the local Developer / Sideload unlock):
 *  - Unlimited focus profiles
 *  - Automated context triggers (schedule, Wi-Fi SSID, Bluetooth)
 *  - Unlimited pinned apps and full notification digest history
 *
 * Upstream OpenLauncher features stay free unless explicitly gated by the product owner.
 */
object ProFeatures {
    const val PRO_PRODUCT_ID = "pro_lifetime_unlock"
    const val MAX_FREE_PROFILES = 2
    const val MAX_FREE_PINNED_APPS = 6
    const val FREE_DIGEST_HISTORY_LIMIT = 5

    /** Effective entitlement = store purchase OR local developer/sideload unlock. */
    fun isProUnlocked(playEntitled: Boolean, devUnlock: Boolean): Boolean = playEntitled || devUnlock

    fun canCreateProfile(isPro: Boolean, currentProfileCount: Int): Boolean =
        isPro || currentProfileCount < MAX_FREE_PROFILES

    fun canPinMoreApps(isPro: Boolean, currentPinnedCount: Int): Boolean =
        isPro || currentPinnedCount < MAX_FREE_PINNED_APPS

    fun canUseAutomatedTriggers(isPro: Boolean): Boolean = isPro

    fun canUseIconPacks(isPro: Boolean): Boolean = isPro

    fun canUseFullNotificationDigest(isPro: Boolean): Boolean = isPro

    /** Home-screen widgets (AppWidgetHost board) are Pro-only. */
    fun canUseWidgets(isPro: Boolean): Boolean = isPro

    /** Wallpaper-derived custom icon styles (Tinted/Themed) are Pro-only. */
    fun canUseCustomIcons(isPro: Boolean): Boolean = isPro

    /** Full-screen home (hide status bar) is Pro-only. */
    fun canHideStatusBar(isPro: Boolean): Boolean = isPro

    /** Free users can browse only the most recent [limit] digest entries. */
    fun <T> visibleDigestItems(
        isPro: Boolean,
        items: List<T>,
        limit: Int = FREE_DIGEST_HISTORY_LIMIT,
    ): List<T> = if (isPro) items else items.take(limit.coerceAtLeast(0))
}
