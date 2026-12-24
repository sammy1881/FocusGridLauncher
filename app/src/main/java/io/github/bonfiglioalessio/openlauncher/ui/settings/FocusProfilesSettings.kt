package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileAppEntity
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileEntity
import io.github.bonfiglioalessio.openlauncher.trellis.model.FocusProfilePolicy
import kotlin.math.roundToInt

private fun profileAccentColor(hex: String): Color {
    val rgb = FocusProfilePolicy.accentRgb(hex) ?: 0x3B82F6
    return Color(0xFF000000.toInt() or rgb)
}

@Composable
internal fun FocusProfilesSettingsContent(
    profiles: List<FocusProfileEntity>,
    activeProfileId: Int?,
    isPro: Boolean,
    onAddProfile: () -> Unit,
    onEditProfile: (FocusProfileEntity) -> Unit,
    onDeleteProfile: (FocusProfileEntity) -> Unit,
    onSetActiveProfile: (Int) -> Unit,
    onEditAppRules: (FocusProfileEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SettingsAction(
            title = stringResource(R.string.settings_add_profile),
            subtitle = if (isPro) {
                stringResource(R.string.settings_profile_add_subtitle_pro)
            } else {
                stringResource(R.string.settings_profile_free_limit)
            },
            onClick = onAddProfile,
        )
        profiles.forEach { profile ->
            val accent = profileAccentColor(profile.accentHex)
            val isActive = profile.id == activeProfileId
            val dimSummary = stringResource(
                R.string.settings_profile_dim_summary,
                (profile.dimAmount.coerceIn(0f, 1f) * 100).roundToInt(),
            )
            val filterSummary = stringResource(R.string.settings_profile_filter_summary)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                border = if (isActive) BorderStroke(1.5.dp, accent) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(accent, CircleShape)
                        )
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isActive) {
                            Text(
                                text = stringResource(R.string.settings_profile_active),
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append(profile.accentHex)
                            append(" · ")
                            append(dimSummary)
                            if (profile.filterNotifications) {
                                append(" · ")
                                append(filterSummary)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 22.dp, top = 2.dp),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        TextButton(onClick = { onEditProfile(profile) }) {
                            Text(stringResource(R.string.settings_profile_edit))
                        }
                        TextButton(onClick = { onEditAppRules(profile) }) {
                            Text(stringResource(R.string.settings_profile_app_rules))
                        }
                        TextButton(
                            onClick = { onSetActiveProfile(profile.id) },
                            enabled = !isActive,
                        ) {
                            Text(
                                stringResource(
                                    if (isActive) R.string.settings_profile_active
                                    else R.string.settings_profile_set_active
                                )
                            )
                        }
                        TextButton(
                            onClick = { onDeleteProfile(profile) },
                            enabled = profiles.size > 1,
                        ) {
                            Text(stringResource(R.string.settings_profile_delete))
                        }
                    }
                }
            }
        }
        if (profiles.size <= 1) {
            Text(
                text = stringResource(R.string.settings_profile_delete_last_blocked),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
internal fun FocusProfileEditDialog(
    profile: FocusProfileEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, accentHex: String, dimAmount: Float, filterNotifications: Boolean, mappedProfileSerial: Long?) -> Unit,
) {
    var name by remember(profile) { mutableStateOf(profile?.name.orEmpty()) }
    var mappedSerialText by remember(profile) { mutableStateOf(profile?.mappedProfileSerial?.toString().orEmpty()) }
    var accent by remember(profile) { mutableStateOf(profile?.accentHex ?: "#3B82F6") }
    var dim by remember(profile) { mutableFloatStateOf(profile?.dimAmount ?: 0.25f) }
    var filter by remember(profile) { mutableStateOf(profile?.filterNotifications ?: false) }
    val sanitizedAccent = FocusProfilePolicy.sanitizeAccentHex(accent)
    val trimmedName = name.trim()
    val canSave = trimmedName.isNotEmpty() && sanitizedAccent != null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (profile == null) R.string.settings_new_profile
                    else R.string.settings_edit_profile
                )
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.settings_profile_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = accent,
                    onValueChange = { accent = it },
                    label = { Text(stringResource(R.string.settings_profile_accent)) },
                    isError = sanitizedAccent == null,
                    supportingText = if (sanitizedAccent == null) {
                        {
                            Text(stringResource(R.string.settings_profile_accent_invalid))
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Column {
                    Text(
                        text = stringResource(
                            R.string.settings_profile_dim_value,
                            (dim.coerceIn(0f, 1f) * 100).roundToInt(),
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Slider(
                        value = dim,
                        onValueChange = { dim = it },
                        valueRange = 0f..1f,
                        steps = 19,
                    )
                }
                OutlinedTextField(
                    value = mappedSerialText,
                    onValueChange = { mappedSerialText = it },
                    label = { Text(stringResource(R.string.settings_profile_mapped_serial)) },
                    supportingText = { Text(stringResource(R.string.settings_profile_mapped_serial_desc)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = stringResource(R.string.settings_profile_filter_notifications),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = stringResource(R.string.settings_profile_filter_notifications_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = filter, onCheckedChange = { filter = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val accentHex = sanitizedAccent ?: return@TextButton
                    onSave(trimmedName, accentHex, dim.coerceIn(0f, 1f), filter, mappedSerialText.trim().toLongOrNull())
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

@Composable
internal fun FocusProfileDeleteDialog(
    profileName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_profile_delete_confirm_title)) },
        text = {
            Text(stringResource(R.string.settings_profile_delete_confirm_message, profileName))
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.settings_profile_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_cancel))
            }
        },
    )
}

@Composable
internal fun ProfileAppRulesDialog(
    profile: FocusProfileEntity,
    apps: List<AppInfo>,
    overrides: List<FocusProfileAppEntity>,
    onOverrideChange: (appKey: String, isPinned: Boolean?, isHidden: Boolean?, swipeUpActionUri: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val byKey = remember(overrides) { overrides.associateBy { it.appKey } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_profile_app_rules_title, profile.name)) },
        text = {
            if (apps.isEmpty()) {
                Text(
                    text = stringResource(R.string.settings_profile_app_rules_empty),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(apps, key = { it.appKey }) { app ->
                        val existing = byKey[app.appKey]
                        val hidden = existing?.isHidden == true
                        val pinned = existing?.isPinned == true
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = app.appLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            RuleChip(
                                label = stringResource(R.string.settings_profile_app_hide),
                                selected = hidden,
                                onClick = {
                                    onOverrideChange(
                                        app.appKey,
                                        existing?.isPinned,
                                        if (hidden) null else true,
                                        existing?.swipeUpActionUri,
                                    )
                                },
                            )
                            RuleChip(
                                label = stringResource(R.string.settings_profile_app_pin),
                                selected = pinned,
                                onClick = {
                                    onOverrideChange(
                                        app.appKey,
                                        if (pinned) null else true,
                                        existing?.isHidden,
                                        existing?.swipeUpActionUri,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_profile_done))
            }
        },
    )
}

@Composable
private fun RuleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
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
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}
