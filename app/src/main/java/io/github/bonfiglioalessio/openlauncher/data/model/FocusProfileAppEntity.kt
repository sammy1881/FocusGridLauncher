package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index

/**
 * Per-profile override for a single app: pin, hide, or swipe-up shortcut.
 *
 * Keyed by `(profileId, appKey)` where [appKey] is `"$packageName|$userSerialNumber"`.
 * Private Space apps are never stored.
 */
@Immutable
@Entity(
    tableName = "focus_profile_apps",
    primaryKeys = ["profileId", "appKey"],
    indices = [Index(value = ["profileId"])],
)
data class FocusProfileAppEntity(
    val profileId: Int,
    /** `"$packageName|$userSerialNumber"` — never a Private Space app. */
    val appKey: String,
    /** Null means follow the default (not pinned). */
    val isPinned: Boolean? = null,
    /** Null means follow the default (not hidden). */
    val isHidden: Boolean? = null,
    /** Optional URI string for the swipe-up action. */
    val swipeUpActionUri: String? = null,
)