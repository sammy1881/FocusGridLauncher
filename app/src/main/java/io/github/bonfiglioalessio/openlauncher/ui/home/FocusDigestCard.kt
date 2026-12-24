package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.trellis.notification.DigestSetupState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusDigestCard(
    state: FocusDigestUiState,
    onEnableAccess: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    onOpenFocusProfiles: () -> Unit = {},
    onScanExisting: () -> Unit = {},
) {
    var showSheet by remember { mutableStateOf(false) }
    Card(modifier = modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.focus_digest_title),
                style = MaterialTheme.typography.titleMedium,
                color = accentColor ?: MaterialTheme.colorScheme.onSurface,
            )
            Text(
                stringResource(R.string.focus_digest_today_count, state.todayCount),
                style = MaterialTheme.typography.bodySmall,
            )
            when (state.setupState) {
                DigestSetupState.ACCESS_MISSING -> {
                    Text(
                        stringResource(R.string.focus_digest_setup_access),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Button(onClick = onEnableAccess) { Text(stringResource(R.string.focus_digest_enable_access)) }
                }
                DigestSetupState.FILTERING_OFF -> {
                    Text(
                        stringResource(
                            R.string.focus_digest_setup_filtering_off,
                            state.activeProfileName ?: stringResource(R.string.home_profile_bar_description),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onOpenFocusProfiles) {
                            Text(stringResource(R.string.focus_digest_open_focus_profiles))
                        }
                        TextButton(onClick = { showSheet = true }) {
                            Text(stringResource(R.string.focus_digest_open))
                        }
                    }
                }
                DigestSetupState.WAITING_FOR_ELIGIBLE -> {
                    Text(
                        stringResource(R.string.focus_digest_waiting),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        stringResource(R.string.focus_digest_excluded_categories),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onScanExisting) {
                            Text(stringResource(R.string.focus_digest_scan_existing))
                        }
                        TextButton(onClick = { showSheet = true }) {
                            Text(stringResource(R.string.focus_digest_open))
                        }
                    }
                }
                DigestSetupState.HAS_ENTRIES -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { showSheet = true }) {
                            Text(stringResource(R.string.focus_digest_open))
                        }
                        TextButton(onClick = onScanExisting) {
                            Text(stringResource(R.string.focus_digest_scan_existing))
                        }
                        TextButton(onClick = onClear, enabled = state.entries.isNotEmpty()) {
                            Text(stringResource(R.string.focus_digest_clear))
                        }
                    }
                }
            }
        }
    }
    if (showSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text(stringResource(R.string.focus_digest_title), style = MaterialTheme.typography.titleLarge)
                if (state.entries.isEmpty()) {
                    Text(stringResource(R.string.focus_digest_empty), Modifier.padding(vertical = 20.dp))
                } else {
                    LazyColumn {
                        items(state.entries, key = { it.id }) { entry ->
                            Column(Modifier.padding(vertical = 8.dp)) {
                                Text(entry.appLabel ?: entry.packageName, style = MaterialTheme.typography.labelMedium)
                                entry.title?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                                entry.text?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                    }
                }
            }
        }
    }
}
