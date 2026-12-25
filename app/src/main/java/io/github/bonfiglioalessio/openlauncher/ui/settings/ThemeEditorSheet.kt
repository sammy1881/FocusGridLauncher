package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.trellis.theme.BuiltInWallpaperCatalog
import io.github.bonfiglioalessio.openlauncher.trellis.theme.IconAccentMode
import io.github.bonfiglioalessio.openlauncher.trellis.theme.IconStyle
import io.github.bonfiglioalessio.openlauncher.trellis.theme.ThemeDraft

/** Theme editor: edit a [ThemeDraft], preview it live, then Apply (single write) or Cancel. */
@Composable
fun ThemeEditorSheet(
    homePrefs: HomePrefs,
    onApply: (ThemeDraft) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(homePrefs.iconStyle, homePrefs.iconAccentMode, homePrefs.selectedWallpaperId) {
        mutableStateOf(
            ThemeDraft(
                wallpaperId = homePrefs.selectedWallpaperId,
                iconStyle = IconStyle.entries.firstOrNull { it.name == homePrefs.iconStyle } ?: IconStyle.ORIGINAL,
                accentMode = IconAccentMode.entries.firstOrNull { it.id == homePrefs.iconAccentMode } ?: IconAccentMode.WALLPAPER,
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_theme_editor_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(12.dp))

        // Live preview: clock + icon style + accent, reflecting the draft, not the applied prefs.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF1B1B2F))
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                .padding(20.dp),
        ) {
            Column {
                Text(
                    text = "12:34",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Text(
                    text = stringResource(R.string.settings_theme_editor_preview, draft.iconStyle.label, draft.accentMode.id),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.7f),
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        Text(text = stringResource(R.string.settings_wallpaper_gallery), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        BuiltInWallpaperCatalog.entries.forEach { wallpaper ->
            val selected = draft.wallpaperId == wallpaper.id
            Surface(
                onClick = { draft = draft.copy(wallpaperId = wallpaper.id) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            ) {
                Box(Modifier.padding(12.dp), contentAlignment = Alignment.CenterStart) {
                    Text(text = wallpaper.id.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        Text(text = stringResource(R.string.settings_icon_style), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconStyle.entries.forEach { style ->
                val selected = draft.iconStyle == style
                Surface(
                    onClick = { draft = draft.copy(iconStyle = style) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                        Text(text = style.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        Text(text = stringResource(R.string.settings_icon_accent), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconAccentMode.entries.forEach { mode ->
                val selected = draft.accentMode == mode
                Surface(
                    onClick = { draft = draft.copy(accentMode = mode) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                        Text(text = mode.id.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
            TextButton(onClick = { onApply(draft) }) { Text(stringResource(R.string.action_apply)) }
        }
    }
}
