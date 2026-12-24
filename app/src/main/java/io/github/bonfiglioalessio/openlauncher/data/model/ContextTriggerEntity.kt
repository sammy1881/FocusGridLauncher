package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "context_triggers",
    indices = [Index(value = ["profileId"]), Index(value = ["isEnabled"])],
)
data class ContextTriggerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Int,
    val triggerType: String,
    val triggerValue: String,
    val isEnabled: Boolean = true,
)
