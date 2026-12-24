package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A Trellis Focus profile ("Personal", "Work", ...) that groups app visibility, wallpaper
 * dimming, accent colour and notification-filtering behaviour.
 *
 * Named "Focus profile" to distinguish it from Android's Work Profile / Private Space.
 */
@Immutable
@Entity(tableName = "focus_profiles")
data class FocusProfileEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    /** Accent colour as `#RRGGBB`. Validated on write. */
    val accentHex: String = "#3B82F6",
    /** Wallpaper dim alpha 0.0–1.0. */
    val dimAmount: Float = 0.25f,
    /** When true, non-essential notifications are filtered into the digest. */
    val filterNotifications: Boolean = false,
    /** Seeded Personal/Work profiles are true; user-created profiles are false. */
    val isBuiltIn: Boolean = false,
    /** Display order in the profile bar. */
    val orderIndex: Int = 0,
    /** Optional Android managed-profile user serial this Focus profile maps to (I1). */
    val mappedProfileSerial: Long? = null,
)