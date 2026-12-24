package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "digest_notifications",
    indices = [Index(value = ["notificationKey"], unique = true), Index(value = ["profileId", "postedAt"])],
)
data class DigestNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val notificationKey: String,
    val packageName: String,
    val appLabel: String?,
    val title: String?,
    val text: String?,
    val postedAt: Long,
    val profileId: Int,
)
