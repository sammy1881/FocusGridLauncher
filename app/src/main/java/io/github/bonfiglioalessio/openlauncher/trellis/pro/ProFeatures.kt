package io.github.bonfiglioalessio.openlauncher.trellis.pro

/**
 * Central Free-vs-Pro feature gate for Trellis additions only.
 *
 * Product rule: existing OpenLauncher features stay free (icon packs, widgets, full screen,
 * custom icons, swipe-up gestures, fuzzy search, agenda header). Pro gates only Trellis
 * additions:
 *
 * Free:
 *  - 2 focus profiles ("Personal" and "Work")
 *  - Notification filtering + latest 5 digest entries
 *
 * Pro (lifetime purchase or the local Developer / Sideload unlock):
 *  - Unlimited focus profiles
 *  - Automated context triggers (schedule, Wi-Fi SSID, Bluetooth)
 *  - Full notification digest history
 */
object ProFeatures {
    const val PRO_PRODUCT_ID = "pro_lifetime_unlock"
    const val MAX_FREE_PROFILES = 2
    const val FREE_DIGEST_HISTORY_LIMIT = 5

    /** Effective entitlement = store purchase OR local developer/sideload unlock. */
    fun isProUnlocked(playEntitled: Boolean, devUnlock: Boolean): Boolean = playEntitled || devUnlock

    /** Free users get [MAX_FREE_PROFILES] profiles; Pro users get unlimited. */
    fun canCreateProfile(isPro: Boolean, currentProfileCount: Int): Boolean =
        isPro || currentProfileCount < MAX_FREE_PROFILES

    /** Automated context triggers are Pro-only. */
    fun canUseAutomatedTriggers(isPro: Boolean): Boolean = isPro

    /** Full digest history is Pro; free users see the latest [FREE_DIGEST_HISTORY_LIMIT]. */
    fun canUseFullNotificationDigest(isPro: Boolean): Boolean = isPro

    /** Agent surface is free (mandatory release feature). */
    fun canUseAgents(isPro: Boolean): Boolean = true

    fun canUseWorkProfileMapping(isPro: Boolean): Boolean = true

    /** Free users can browse only the most recent [limit] digest entries. */
    fun <T> visibleDigestItems(
        isPro: Boolean,
        items: List<T>,
        limit: Int = FREE_DIGEST_HISTORY_LIMIT,
    ): List<T> = if (isPro) items else items.take(limit.coerceAtLeast(0))
}
