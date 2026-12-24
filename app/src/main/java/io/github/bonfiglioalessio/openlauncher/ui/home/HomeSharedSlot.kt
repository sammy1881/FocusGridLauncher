package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Card
import androidx.compose.material3.TextButton
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileEntity
import io.github.bonfiglioalessio.openlauncher.trellis.agenda.AgendaHeaderState
import io.github.bonfiglioalessio.openlauncher.trellis.model.FocusProfilePolicy
import io.github.bonfiglioalessio.openlauncher.trellis.model.ProfileIndicatorLayout

/**
 * Shared top slot used by all Home layout modes: header, profile bar and Focus digest.
 * [compact] (HeaderStyle.COMPACT) tightens the vertical spacing so more of the
 * screen goes to apps.
 */
@Composable
fun HomeSharedTopSlot(
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    profileBar: (@Composable () -> Unit)? = null,
    digest: (@Composable () -> Unit)? = null,
    compact: Boolean = false,
) {
    if (header == null && profileBar == null && digest == null) return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
    ) {
        header?.invoke()
        profileBar?.invoke()
        digest?.invoke()
    }
}

/**
 * Compact agenda header for Home: permission-required, empty, or the next
 * event/task. Rendered only when `showAgendaHeader` is on.
 */
@Composable
fun AgendaHeaderCard(
    state: AgendaHeaderState,
    onRequestCalendarAccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            when (state) {
                AgendaHeaderState.Loading -> Unit
                AgendaHeaderState.PermissionRequired -> {
                    Text(
                        stringResource(R.string.agenda_header_permission_required),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onClick = onRequestCalendarAccess) {
                        Text(stringResource(R.string.agenda_header_permission_allow))
                    }
                }
                AgendaHeaderState.Empty -> {
                    Text(
                        stringResource(R.string.agenda_header_empty),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                is AgendaHeaderState.Upcoming -> {
                    Text(
                        stringResource(R.string.agenda_header_title, state.label),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

/** Parses a validated `#RRGGBB` accent to a Compose [Color], falling back to the Work blue. */
internal fun focusAccentColor(hex: String?): Color {
    val rgb = FocusProfilePolicy.accentRgb(hex) ?: DEFAULT_ACCENT_RGB
    return Color(0xFF000000.toInt() or rgb)
}

private const val DEFAULT_ACCENT_RGB = 0x3B82F6

@Composable
fun HomeProfileBar(
    profiles: List<FocusProfileEntity>,
    activeProfileId: Int?,
    onSelectProfile: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (profiles.isEmpty()) return
    val activeId = activeProfileId ?: profiles.first().id
    val description = stringResource(R.string.home_profile_bar_description)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        profiles.forEach { profile ->
            val accent = focusAccentColor(profile.accentHex)
            val selected = profile.id == activeId
            Surface(
                onClick = { onSelectProfile(profile.id) },
                shape = RoundedCornerShape(50),
                color = if (selected) {
                    accent.copy(alpha = 0.38f)
                } else {
                    Color.Black.copy(alpha = 0.24f)
                },
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) accent else Color.White.copy(alpha = 0.22f),
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(accent, CircleShape)
                    )
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileIndicators(
    profiles: List<FocusProfileEntity>,
    activeProfileId: Int?,
    onSelectProfile: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (profiles.isEmpty()) return
    var showSelector by remember { mutableStateOf(false) }
    val activeId = activeProfileId ?: profiles.first().id
    val visible = profiles.take(ProfileIndicatorLayout.MAX_INLINE)
    val barDescription = stringResource(R.string.home_profile_bar_description)
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = barDescription
        },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        visible.forEach { profile ->
            val accent = focusAccentColor(profile.accentHex)
            val selected = profile.id == activeId
            Surface(
                onClick = { onSelectProfile(profile.id) },
                shape = CircleShape,
                color = if (selected) accent.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.24f),
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.22f)),
                modifier = Modifier.size(ProfileIndicatorLayout.MIN_TOUCH_DP.dp).semantics {
                    contentDescription = ProfileIndicatorLayout.accessibilityName(profile.name, selected)
                },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(Modifier.size(10.dp).background(accent, CircleShape))
                }
            }
        }
        if (ProfileIndicatorLayout.showsOverflow(profiles.size, 9999)) {
            TextButton(onClick = { showSelector = true }) {
                Text("+${profiles.size - visible.size}")
            }
        }
    }
    if (showSelector) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showSelector = false },
            title = { Text(stringResource(R.string.home_profile_bar_description)) },
            text = {
                Column {
                    profiles.forEach { profile ->
                        TextButton(
                            onClick = { onSelectProfile(profile.id); showSelector = false },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(profile.name) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSelector = false }) { Text(stringResource(R.string.settings_cancel)) } },
        )
    }
}
