package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileEntity
import io.github.bonfiglioalessio.openlauncher.trellis.model.ContextTrigger
import io.github.bonfiglioalessio.openlauncher.trellis.model.TriggerType
import io.github.bonfiglioalessio.openlauncher.trellis.trigger.ContextTriggerEvaluator

/** Whether a trigger type's OS permissions are currently granted. */
data class TriggerPermissionState(
    val locationGranted: Boolean = false,
    val bluetoothGranted: Boolean = false,
)

fun TriggerType.needsPermission(state: TriggerPermissionState): Boolean = when (this) {
    TriggerType.SCHEDULE -> false
    TriggerType.WIFI_SSID -> !state.locationGranted
    TriggerType.BLUETOOTH -> !state.bluetoothGranted
}

@Composable
internal fun ContextTriggersSettingsContent(
    triggers: List<ContextTrigger>,
    profiles: List<FocusProfileEntity>,
    isPro: Boolean,
    permissionState: TriggerPermissionState,
    onAddTrigger: () -> Unit,
    onToggleTrigger: (ContextTrigger, Boolean) -> Unit,
    onDeleteTrigger: (ContextTrigger) -> Unit,
    onRequestPermissions: (TriggerType) -> Unit,
    onProLocked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.settings_triggers_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
        if (!isPro) {
            SettingsAction(
                title = stringResource(R.string.settings_triggers_pro_locked),
                subtitle = stringResource(R.string.settings_pro_feature_triggers),
                onClick = onProLocked,
            )
        }
        SettingsAction(
            title = stringResource(R.string.settings_trigger_add),
            subtitle = stringResource(R.string.settings_trigger_add_subtitle),
            onClick = if (isPro) onAddTrigger else onProLocked,
        )
        if (triggers.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_trigger_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )
        }
        triggers.forEach { trigger ->
            val profile = profiles.firstOrNull { it.id == trigger.profileId.toInt() }
            val missingPermission = trigger.triggerType.needsPermission(permissionState)
            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = triggerTypeLabel(trigger.triggerType),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = trigger.triggerValue,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(
                                    R.string.settings_trigger_target_profile,
                                    profile?.name ?: "—",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (missingPermission) {
                                TextButton(
                                    onClick = { onRequestPermissions(trigger.triggerType) },
                                ) {
                                    Text(stringResource(R.string.settings_trigger_permission_missing))
                                }
                            }
                        }
                        Switch(
                            checked = trigger.isEnabled,
                            onCheckedChange = { enabled ->
                                if (!isPro) onProLocked() else onToggleTrigger(trigger, enabled)
                            },
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        TextButton(onClick = { onDeleteTrigger(trigger) }) {
                            Text(stringResource(R.string.settings_profile_delete))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun triggerTypeLabel(type: TriggerType): String = when (type) {
    TriggerType.SCHEDULE -> stringResource(R.string.settings_trigger_type_schedule)
    TriggerType.WIFI_SSID -> stringResource(R.string.settings_trigger_type_wifi)
    TriggerType.BLUETOOTH -> stringResource(R.string.settings_trigger_type_bluetooth)
}

@Composable
internal fun ContextTriggerEditDialog(
    profiles: List<FocusProfileEntity>,
    onDismiss: () -> Unit,
    onSave: (TriggerType, String, Int) -> Unit,
) {
    var type by remember { mutableStateOf(TriggerType.SCHEDULE) }
    var value by remember { mutableStateOf("") }
    var selectedProfileId by remember(profiles) {
        mutableStateOf(profiles.firstOrNull()?.id ?: 0)
    }
    var profileMenuOpen by remember { mutableStateOf(false) }
    val normalized = remember(type, value) {
        when (type) {
            TriggerType.SCHEDULE -> ContextTriggerEvaluator.parseSchedule(value)?.toString()
            TriggerType.WIFI_SSID -> ContextTriggerEvaluator.normalizeSsid(value)
            TriggerType.BLUETOOTH -> ContextTriggerEvaluator.normalizeBluetoothKey(value)
        }
    }
    val canSave = normalized != null && profiles.any { it.id == selectedProfileId }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_trigger_add)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TriggerType.entries.forEach { candidate ->
                        val selected = candidate == type
                        Surface(
                            onClick = { type = candidate },
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            },
                            contentColor = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        ) {
                            Text(
                                text = when (candidate) {
                                    TriggerType.SCHEDULE -> stringResource(R.string.settings_trigger_type_schedule)
                                    TriggerType.WIFI_SSID -> stringResource(R.string.settings_trigger_type_wifi)
                                    TriggerType.BLUETOOTH -> stringResource(R.string.settings_trigger_type_bluetooth)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = {
                        Text(
                            when (type) {
                                TriggerType.SCHEDULE -> stringResource(R.string.settings_trigger_value_schedule)
                                TriggerType.WIFI_SSID -> stringResource(R.string.settings_trigger_value_wifi)
                                TriggerType.BLUETOOTH -> stringResource(R.string.settings_trigger_value_bluetooth)
                            }
                        )
                    },
                    isError = value.isNotBlank() && normalized == null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Column {
                    Text(
                        text = stringResource(R.string.settings_trigger_target_profile_label),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    TextButton(onClick = { profileMenuOpen = true }) {
                        Text(
                            profiles.firstOrNull { it.id == selectedProfileId }?.name
                                ?: stringResource(R.string.settings_trigger_no_profile),
                        )
                    }
                    DropdownMenu(
                        expanded = profileMenuOpen,
                        onDismissRequest = { profileMenuOpen = false },
                    ) {
                        profiles.forEach { profile ->
                            DropdownMenuItem(
                                text = { Text(profile.name) },
                                onClick = {
                                    selectedProfileId = profile.id
                                    profileMenuOpen = false
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val valid = normalized ?: return@TextButton
                    onSave(type, valid, selectedProfileId)
                },
                enabled = canSave,
            ) {
                Text(stringResource(R.string.settings_profile_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_cancel))
            }
        },
    )
}
