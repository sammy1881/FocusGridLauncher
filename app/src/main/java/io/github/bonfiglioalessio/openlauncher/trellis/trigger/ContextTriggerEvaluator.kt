package io.github.bonfiglioalessio.openlauncher.trellis.trigger

import io.github.bonfiglioalessio.openlauncher.trellis.model.ContextTrigger
import io.github.bonfiglioalessio.openlauncher.trellis.model.TriggerType
import java.time.LocalTime
import java.time.ZonedDateTime

/** Snapshot of the environment evaluated against context triggers. */
data class TriggerEnvironment(
    val now: ZonedDateTime,
    val currentSsid: String?,
    val bluetoothKeys: Set<String>,
)

/**
 * Pure trigger evaluation logic (unit tested on the JVM).
 *
 * - SCHEDULE: triggerValue is 24-hour "HH:mm". With a window of 0 it matches the exact minute;
 *   with a window > 0 it matches when the scheduled minute fell within the last [window] minutes
 *   (used by the periodic WorkManager fallback).
 * - WIFI_SSID: case-insensitive SSID match (quotes and `<unknown ssid>` are normalised).
 * - BLUETOOTH: matches a connected device name or MAC address (case-insensitive).
 *
 * Automated triggers are a Pro feature, so [findMatchingTrigger] returns null when [isPro] is false.
 */
object ContextTriggerEvaluator {

    fun parseSchedule(value: String): LocalTime? {
        val parts = value.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].trim().toIntOrNull() ?: return null
        val minute = parts[1].trim().toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return LocalTime.of(hour, minute)
    }

    fun normalizeSsid(raw: String?): String? {
        val cleaned = raw?.trim()?.trim('"')?.trim().orEmpty()
        if (cleaned.isEmpty()) return null
        val lower = cleaned.lowercase()
        if (lower == "<unknown ssid>" || lower == "<none>" || lower == "0x") return null
        return cleaned
    }

    fun normalizeBluetoothKey(raw: String?): String? =
        raw?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }

    fun isScheduleDue(value: String, now: ZonedDateTime, windowMinutes: Int = 0): Boolean {
        val time = parseSchedule(value) ?: return false
        val nowMinuteOfDay = now.hour * 60 + now.minute
        val targetMinuteOfDay = time.hour * 60 + time.minute
        if (windowMinutes <= 0) return nowMinuteOfDay == targetMinuteOfDay
        val diff = Math.floorMod(nowMinuteOfDay - targetMinuteOfDay, MINUTES_PER_DAY)
        return diff <= windowMinutes.coerceAtMost(MINUTES_PER_DAY - 1)
    }

    fun matches(
        trigger: ContextTrigger,
        environment: TriggerEnvironment,
        scheduleWindowMinutes: Int = 0,
        includeSchedule: Boolean = true,
    ): Boolean {
        if (!trigger.isEnabled) return false
        return when (trigger.triggerType) {
            TriggerType.SCHEDULE -> includeSchedule &&
                isScheduleDue(trigger.triggerValue, environment.now, scheduleWindowMinutes)

            TriggerType.WIFI_SSID -> {
                val expected = normalizeSsid(trigger.triggerValue)
                val actual = normalizeSsid(environment.currentSsid)
                expected != null && actual != null && expected.equals(actual, ignoreCase = true)
            }

            TriggerType.BLUETOOTH -> {
                val expected = normalizeBluetoothKey(trigger.triggerValue) ?: return false
                environment.bluetoothKeys.any { normalizeBluetoothKey(it) == expected }
            }
        }
    }

    fun findMatchingTrigger(
        triggers: List<ContextTrigger>,
        isPro: Boolean,
        environment: TriggerEnvironment,
        scheduleWindowMinutes: Int = 0,
        includeSchedule: Boolean = true,
    ): ContextTrigger? {
        if (!isPro) return null
        return triggers
            .asSequence()
            .filter { it.isEnabled }
            .sortedBy { it.id }
            .firstOrNull { matches(it, environment, scheduleWindowMinutes, includeSchedule) }
    }

    private const val MINUTES_PER_DAY = 24 * 60
}
