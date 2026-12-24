package io.github.bonfiglioalessio.openlauncher.data.model

import androidx.compose.runtime.Immutable

const val MAX_HOME_WIDGETS = 8
const val WIDGET_CORNER_RADIUS_AUTO = -1
const val DEFAULT_WIDGET_CORNER_RADIUS_DP = 24
const val MIN_WIDGET_CORNER_RADIUS_DP = 0
const val MAX_WIDGET_CORNER_RADIUS_DP = 32

fun clampWidgetCornerRadiusDp(raw: Int): Int =
    if (raw < 0) WIDGET_CORNER_RADIUS_AUTO else raw.coerceIn(MIN_WIDGET_CORNER_RADIUS_DP, MAX_WIDGET_CORNER_RADIUS_DP)

enum class WidgetCarouselHeight(val id: String, val heightDp: Int) {
    COMPACT("compact", 128),
    MEDIUM("medium", 184),
    LARGE("large", 252);

    companion object {
        fun fromId(id: String?): WidgetCarouselHeight =
            entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

@Immutable
data class StoredHomeWidget(
    val appWidgetId: Int,
    val packageName: String,
    val userSerialNumber: Long,
)

fun parseStoredHomeWidgets(raw: String?): List<StoredHomeWidget> {
    if (raw.isNullOrBlank()) return emptyList()
    val seenIds = HashSet<Int>()
    val result = ArrayList<StoredHomeWidget>()
    for (token in raw.split('\n', ',')) {
        val trimmed = token.trim()
        if (trimmed.isEmpty()) continue
        val parts = trimmed.split('|')
        if (parts.size != 3) continue
        val widgetId = parts[0].trim().toIntOrNull() ?: continue
        val pkg = parts[1].trim()
        val userSerial = parts[2].trim().toLongOrNull() ?: continue
        if (widgetId <= 0 || pkg.isEmpty() || userSerial < 0L) continue
        if (!seenIds.add(widgetId)) continue
        result.add(
            StoredHomeWidget(
                appWidgetId = widgetId,
                packageName = pkg,
                userSerialNumber = userSerial,
            )
        )
        if (result.size >= MAX_HOME_WIDGETS) break
    }
    return result
}

fun serializeStoredHomeWidgets(widgets: List<StoredHomeWidget>): String {
    val seenIds = HashSet<Int>()
    return widgets.asSequence()
        .filter { it.appWidgetId > 0 && it.packageName.isNotBlank() && it.userSerialNumber >= 0L }
        .filter { seenIds.add(it.appWidgetId) }
        .take(MAX_HOME_WIDGETS)
        .joinToString("\n") { "${it.appWidgetId}|${it.packageName}|${it.userSerialNumber}" }
}

data class WidgetReconcileResult(
    val keptStored: List<StoredHomeWidget>,
    val activeWidgets: List<StoredHomeWidget>,
    val prunedIds: List<Int>,
)

/**
 * Reconciles persisted widget bindings against current profile states and system bindings.
 * Paused/locked Work Profile widgets stay in [WidgetReconcileResult.keptStored] and are only
 * hidden from [WidgetReconcileResult.activeWidgets] until the profile is unlocked.
 */
fun reconcileStoredWidgets(
    stored: List<StoredHomeWidget>,
    pausedProfileSerials: Set<Long>,
    privateProfileSerials: Set<Long>,
    isBound: (Int) -> Boolean,
): WidgetReconcileResult {
    val kept = ArrayList<StoredHomeWidget>(stored.size)
    val active = ArrayList<StoredHomeWidget>(stored.size)
    val pruned = ArrayList<Int>()
    for (entry in stored) {
        val id = entry.appWidgetId
        if (entry.userSerialNumber in privateProfileSerials) {
            pruned.add(id)
            continue
        }
        if (entry.userSerialNumber in pausedProfileSerials) {
            kept.add(entry)
            continue
        }
        if (isBound(id)) {
            kept.add(entry)
            active.add(entry)
        } else {
            pruned.add(id)
        }
    }
    return WidgetReconcileResult(
        keptStored = kept,
        activeWidgets = active,
        prunedIds = pruned,
    )
}

@Immutable
sealed interface CarouselSlot {
    @Immutable
    data object Glance : CarouselSlot

    @Immutable
    data class Widget(val appWidgetId: Int) : CarouselSlot
}

fun buildCarouselSlots(
    hasGlanceContent: Boolean,
    activeWidgetIds: List<Int>,
): List<CarouselSlot> {
    if (activeWidgetIds.isEmpty()) return emptyList()
    return buildList(activeWidgetIds.size + if (hasGlanceContent) 1 else 0) {
        if (hasGlanceContent) add(CarouselSlot.Glance)
        activeWidgetIds.forEach { add(CarouselSlot.Widget(it)) }
    }
}

@Immutable
data class WidgetPlacement(
    val appWidgetId: Int,
    val packageName: String,
    val userSerialNumber: Long,
    val row: Int = 0,
    val columnSpan: Int = 2,
    val heightDp: Int = 184,
) {
    fun toStored(): StoredHomeWidget = StoredHomeWidget(appWidgetId, packageName, userSerialNumber)
    companion object {
        const val FORMAT_VERSION = 2
        fun fromStored(stored: StoredHomeWidget, index: Int): WidgetPlacement = WidgetPlacement(
            stored.appWidgetId, stored.packageName, stored.userSerialNumber,
            row = index, columnSpan = 2, heightDp = WidgetCarouselHeight.MEDIUM.heightDp,
        )
    }
}

fun parseWidgetPlacements(raw: String?): List<WidgetPlacement> {
    if (raw.isNullOrBlank()) return emptyList()
    val seen = HashSet<Int>()
    return raw.lineSequence().mapNotNull { token ->
        val parts = token.trim().split('|')
        if (parts.size != 7 || parts[0] != "v${WidgetPlacement.FORMAT_VERSION}") return@mapNotNull null
        val id = parts[1].toIntOrNull() ?: return@mapNotNull null
        val pkg = parts[2].trim()
        val serial = parts[3].toLongOrNull() ?: return@mapNotNull null
        val row = parts[4].toIntOrNull() ?: return@mapNotNull null
        val span = parts[5].toIntOrNull() ?: return@mapNotNull null
        val height = parts[6].toIntOrNull() ?: return@mapNotNull null
        if (id <= 0 || pkg.isEmpty() || serial < 0 || row < 0 || span !in 1..2 || height <= 0) return@mapNotNull null
        if (!seen.add(id)) return@mapNotNull null
        WidgetPlacement(id, pkg, serial, row, span, height)
    }.take(MAX_HOME_WIDGETS).toList()
}

fun serializeWidgetPlacements(placements: List<WidgetPlacement>): String =
    placements.asSequence()
        .filter { it.appWidgetId > 0 && it.packageName.isNotBlank() && it.userSerialNumber >= 0L }
        .distinctBy { it.appWidgetId }.take(MAX_HOME_WIDGETS)
        .joinToString("\n") { "v${WidgetPlacement.FORMAT_VERSION}|${it.appWidgetId}|${it.packageName}|${it.userSerialNumber}|${it.row}|${it.columnSpan}|${it.heightDp}" }

fun migrateLegacyWidgets(stored: List<StoredHomeWidget>): List<WidgetPlacement> =
    stored.take(MAX_HOME_WIDGETS).mapIndexed { index, s -> WidgetPlacement.fromStored(s, index) }

/** Row layout: two columnSpan=1 widgets share a row when both fit; span=2 takes full width. */
fun layoutWidgetRows(placements: List<WidgetPlacement>, columns: Int = 2): List<List<WidgetPlacement>> {
    val rows = mutableListOf<MutableList<WidgetPlacement>>()
    for (p in placements.sortedBy { it.row }) {
        val span = p.columnSpan.coerceIn(1, columns)
        val last = rows.lastOrNull()
        if (last != null && span == 1 && last.sumOf { it.columnSpan.coerceIn(1, columns) } < columns) {
            last.add(p)
        } else {
            rows.add(mutableListOf(p))
        }
    }
    return rows
}

fun WidgetPlacement.clampedHeight(minHeightDp: Int, maxHeightDp: Int = 372): WidgetPlacement =
    copy(heightDp = heightDp.coerceIn(minHeightDp.coerceAtLeast(1), maxHeightDp.coerceAtLeast(minHeightDp.coerceAtLeast(1))))
