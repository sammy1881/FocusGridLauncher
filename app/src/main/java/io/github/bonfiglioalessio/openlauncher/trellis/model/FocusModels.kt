package io.github.bonfiglioalessio.openlauncher.trellis.model

/**
 * Pure Trellis domain models.
 *
 * These mirror the old FocusGrid launcher models and are intentionally free of Android/Room
 * annotations until the focus-profile persistence phase wires them into `OpenLauncherDatabase`.
 */

/** Trigger types supported by the context-aware focus engine. */
enum class TriggerType { SCHEDULE, WIFI_SSID, BLUETOOTH }

/**
 * A logical Focus profile ("Personal", "Work", ...) that groups app visibility, gestures,
 * wallpaper dimming, accent colour and notification filtering behaviour.
 *
 * Named "Focus profile" to distinguish it from Android's Work profile / Private Space.
 */
data class FocusProfile(
    val id: Long = 0L,
    val name: String,
    val isProOnly: Boolean = false,
    val wallpaperDimAlpha: Float = 0.25f,
    val accentHex: String = "#3B82F6",
    val filterNotifications: Boolean = false,
)

/** Per-profile configuration for a single launcher activity (pin / hide / swipe-up shortcut). */
data class ProfileApp(
    val profileId: Long,
    val componentName: String,
    val userSerialNumber: Long,
    val isPinned: Boolean = false,
    val isHidden: Boolean = false,
    val swipeUpActionUri: String? = null,
)

/** Automated context trigger that switches the launcher to [profileId]. */
data class ContextTrigger(
    val id: Long = 0L,
    val profileId: Long,
    val triggerType: TriggerType,
    val triggerValue: String,
    val isEnabled: Boolean = true,
)

/** Minimal notification metadata stored by the opt-in Focus Digest. */
data class FilteredNotification(
    val id: Long = 0L,
    val packageName: String,
    val title: String? = null,
    val text: String? = null,
    val postedAt: Long,
    val profileId: Long,
)

/** Pure agenda-event snapshot used by the on-device day summary. */
data class SummaryEvent(
    val title: String,
    val begin: Long,
    val end: Long,
    val location: String?,
    val allDay: Boolean,
)
