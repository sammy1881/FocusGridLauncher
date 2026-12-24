package io.github.bonfiglioalessio.openlauncher.trellis.model

import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileAppEntity
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileEntity

/** I1: mapped Focus profile -> managed Android profile promotion of pinned work apps. */
object ActiveProfilePromotionPolicy {
    fun isMapped(profile: FocusProfileEntity?, serial: Long?): Boolean =
        profile != null && serial != null && profile.mappedProfileSerial == serial

    /** Pinned overrides whose app lives in the mapped serial, excluding hidden/paused/private. */
    fun promotedApps(
        profile: FocusProfileEntity?,
        overrides: List<FocusProfileAppEntity>,
        apps: List<AppInfo>,
    ): List<AppInfo> {
        val serial = profile?.mappedProfileSerial ?: return emptyList()
        val hidden = overrides.filter { it.isHidden == true }.mapTo(HashSet()) { it.appKey }
        val pinned = overrides.filter { it.isPinned == true }.mapTo(HashSet()) { it.appKey }
        if (pinned.isEmpty()) return emptyList()
        return apps.filter {
            it.userSerialNumber == serial && it.appKey in pinned &&
                it.appKey !in hidden && !it.isProfilePaused && !it.isPrivateSpace
        }.sortedBy { it.appLabel.lowercase() }
    }

    /** Drawer order: mapped-profile apps first, then everything else, preserving input order otherwise. */
    fun drawerOrder(apps: List<AppInfo>, mappedSerial: Long?): List<AppInfo> {
        if (mappedSerial == null) return apps
        return apps.sortedByDescending { it.userSerialNumber == mappedSerial }
    }
}
