package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.model.HomeLayoutMode
import io.github.bonfiglioalessio.openlauncher.data.model.aggregateFolderNotifications
import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview
import io.github.bonfiglioalessio.openlauncher.data.notification.formatNotificationBadge
import io.github.bonfiglioalessio.openlauncher.data.repository.HomePrefs
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.FolderPreviewIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.NotificationCountBadge
import io.github.bonfiglioalessio.openlauncher.ui.components.ShortcutIcon
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText

/** Home presentation modes share one gesture/navigation shell; only this content slot changes. */

@Composable
fun HomeEntryGrid(
    entries: List<HomeEntry>,
    columns: Int,
    homePrefs: HomePrefs,
    notificationPreviews: Map<String, AppNotificationPreview>,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onFolderClick: (HomeEntry.Folder) -> Unit,
    onFolderLongClick: (HomeEntry.Folder) -> Unit,
    onShortcutClick: (HomeEntry.Shortcut) -> Unit,
    onShortcutLongClick: (HomeEntry.Shortcut) -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeColumns = HomeLayoutMode.clampGridColumns(columns)
    val rows = remember(entries, safeColumns) { entries.chunked(safeColumns) }
    val iconSize: Dp = when (safeColumns) {
        3 -> 60.dp
        4 -> 52.dp
        else -> 44.dp
    }
    val labelSize: TextUnit = when (safeColumns) {
        3 -> 13.sp
        4 -> 12.sp
        else -> 11.sp
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { entry ->
                    key(entry.stableKey) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            when (entry) {
                                is HomeEntry.App -> HomeAppTile(
                                    app = entry.appInfo,
                                    notificationCount = if (homePrefs.showNotificationPreviews) {
                                        notificationPreviews[entry.appInfo.appKey]?.count ?: 0
                                    } else {
                                        0
                                    },
                                    showIcon = homePrefs.showFavoriteIcons,
                                    showLabel = homePrefs.showFavoriteLabels,
                                    iconSize = iconSize,
                                    labelSize = labelSize,
                                    onClick = { onAppClick(entry.appInfo) },
                                    onLongClick = { onAppLongClick(entry.appInfo) },
                                )

                                is HomeEntry.Folder -> HomeFolderTile(
                                    folder = entry,
                                    notificationCount = aggregateFolderNotifications(
                                        folderApps = entry.apps,
                                        previews = notificationPreviews,
                                        showPreviews = homePrefs.showNotificationPreviews,
                                    ),
                                    showIcon = homePrefs.showFavoriteIcons,
                                    showLabel = homePrefs.showFavoriteLabels,
                                    iconSize = iconSize,
                                    labelSize = labelSize,
                                    folderIconStyle = homePrefs.resolvedFolderIconStyle,
                                    onClick = { onFolderClick(entry) },
                                    onLongClick = { onFolderLongClick(entry) },
                                )

                                is HomeEntry.Shortcut -> HomeShortcutTile(
                                    entry = entry,
                                    showIcon = homePrefs.showFavoriteIcons,
                                    showLabel = homePrefs.showFavoriteLabels,
                                    iconSize = iconSize,
                                    labelSize = labelSize,
                                    onClick = { onShortcutClick(entry) },
                                    onLongClick = { onShortcutLongClick(entry) },
                                )
                            }
                        }
                    }
                }
                repeat(safeColumns - row.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** Folders-first layout: large folder cards, then any remaining apps/shortcuts in a grid. */
@Composable
fun HomeFoldersLayout(
    entries: List<HomeEntry>,
    homePrefs: HomePrefs,
    notificationPreviews: Map<String, AppNotificationPreview>,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onFolderClick: (HomeEntry.Folder) -> Unit,
    onFolderLongClick: (HomeEntry.Folder) -> Unit,
    onShortcutClick: (HomeEntry.Shortcut) -> Unit,
    onShortcutLongClick: (HomeEntry.Shortcut) -> Unit,
    modifier: Modifier = Modifier,
) {
    val folders = remember(entries) { entries.filterIsInstance<HomeEntry.Folder>() }
    val otherEntries = remember(entries) { entries.filterNot { it is HomeEntry.Folder } }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (folders.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                folders.chunked(2).forEach { rowFolders ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowFolders.forEach { folder ->
                            key(folder.stableKey) {
                                HomeFolderCard(
                                    folder = folder,
                                    notificationCount = aggregateFolderNotifications(
                                        folderApps = folder.apps,
                                        previews = notificationPreviews,
                                        showPreviews = homePrefs.showNotificationPreviews,
                                    ),
                                    folderIconStyle = homePrefs.resolvedFolderIconStyle,
                                    onClick = { onFolderClick(folder) },
                                    onLongClick = { onFolderLongClick(folder) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        if (rowFolders.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        if (otherEntries.isNotEmpty()) {
            HomeEntryGrid(
                entries = otherEntries,
                columns = homePrefs.gridColumns,
                homePrefs = homePrefs,
                notificationPreviews = notificationPreviews,
                onAppClick = onAppClick,
                onAppLongClick = onAppLongClick,
                onFolderClick = onFolderClick,
                onFolderLongClick = onFolderLongClick,
                onShortcutClick = onShortcutClick,
                onShortcutLongClick = onShortcutLongClick,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeAppTile(
    app: AppInfo,
    notificationCount: Int,
    showIcon: Boolean,
    showLabel: Boolean,
    iconSize: Dp,
    labelSize: TextUnit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val badgeLabel = formatNotificationBadge(notificationCount)
    val badgeStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 10.sp,
        lineHeight = 10.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
    )
    HomeGridTile(
        label = app.appLabel,
        showIcon = showIcon,
        showLabel = showLabel,
        labelSize = labelSize,
        onClick = onClick,
        onLongClick = onLongClick,
    ) {
        Box(contentAlignment = Alignment.Center) {
            AppIcon(app = app, size = iconSize)
            if (badgeLabel != null) {
                NotificationCountBadge(
                    badgeLabel = badgeLabel,
                    badgeStyle = badgeStyle,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = (-4).dp, end = (-6).dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeFolderTile(
    folder: HomeEntry.Folder,
    notificationCount: Int,
    showIcon: Boolean,
    showLabel: Boolean,
    iconSize: Dp,
    labelSize: TextUnit,
    folderIconStyle: io.github.bonfiglioalessio.openlauncher.data.model.FolderIconStyle,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val badgeLabel = formatNotificationBadge(notificationCount)
    val badgeStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 10.sp,
        lineHeight = 10.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
    )
    HomeGridTile(
        label = folder.name,
        showIcon = showIcon,
        showLabel = showLabel,
        labelSize = labelSize,
        onClick = onClick,
        onLongClick = onLongClick,
    ) {
        Box(contentAlignment = Alignment.Center) {
            FolderPreviewIcon(
                apps = folder.apps,
                boxSize = iconSize,
                iconSize = iconSize * 0.34f,
                cornerRadius = iconSize * 0.24f,
                customIcon = folder.customIcon,
                iconStyle = folderIconStyle,
            )
            if (badgeLabel != null) {
                NotificationCountBadge(
                    badgeLabel = badgeLabel,
                    badgeStyle = badgeStyle,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = (-4).dp, end = (-6).dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeShortcutTile(
    entry: HomeEntry.Shortcut,
    showIcon: Boolean,
    showLabel: Boolean,
    iconSize: Dp,
    labelSize: TextUnit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    HomeGridTile(
        label = entry.label,
        showIcon = showIcon,
        showLabel = showLabel,
        labelSize = labelSize,
        dimmed = !entry.isEnabled,
        onClick = onClick,
        onLongClick = onLongClick,
    ) {
        ShortcutIcon(
            app = entry.app,
            shortcutId = entry.shortcut.shortcutId,
            size = iconSize,
            showAppBadge = true,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeGridTile(
    label: String,
    showIcon: Boolean,
    showLabel: Boolean,
    labelSize: TextUnit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    dimmed: Boolean = false,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val overlayText = LocalOverlayText.current
    val rippleIndication = remember(overlayText) {
        ripple(color = overlayText.text.copy(alpha = 0.2f))
    }
    val effectiveShowLabel = showLabel || !showIcon
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = rippleIndication,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .graphicsLayer { alpha = if (dimmed) 0.5f else 1f }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showIcon) {
            content()
        }
        if (effectiveShowLabel) {
            if (showIcon) {
                Spacer(modifier = Modifier.height(7.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = labelSize,
                    lineHeight = (labelSize.value * 1.25f).sp,
                    shadow = overlayText.shadow,
                ),
                color = overlayText.text,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeFolderCard(
    folder: HomeEntry.Folder,
    notificationCount: Int,
    folderIconStyle: io.github.bonfiglioalessio.openlauncher.data.model.FolderIconStyle,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val overlayText = LocalOverlayText.current
    val rippleIndication = remember(overlayText) {
        ripple(color = overlayText.text.copy(alpha = 0.2f))
    }
    val shape = RoundedCornerShape(22.dp)
    val badgeLabel = formatNotificationBadge(notificationCount)
    val badgeStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 10.sp,
        lineHeight = 10.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
    )
    Column(
        modifier = modifier
            .clip(shape)
            .background(overlayText.text.copy(alpha = 0.08f))
            .border(width = 1.dp, color = overlayText.text.copy(alpha = 0.16f), shape = shape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = rippleIndication,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(vertical = 18.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            FolderPreviewIcon(
                apps = folder.apps,
                boxSize = 64.dp,
                iconSize = 26.dp,
                cornerRadius = 18.dp,
                customIcon = folder.customIcon,
                iconStyle = folderIconStyle,
            )
            if (badgeLabel != null) {
                NotificationCountBadge(
                    badgeLabel = badgeLabel,
                    badgeStyle = badgeStyle,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = (-5).dp, end = (-7).dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = folder.name,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
                shadow = overlayText.shadow,
            ),
            color = overlayText.text,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
