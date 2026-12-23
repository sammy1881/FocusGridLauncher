package io.github.bonfiglioalessio.openlauncher.trellis.schedule

import java.time.LocalTime

/** Pure time-window logic for scheduled Focus Mode / Wind Down. */
object ScheduleLogic {

    /** Parse "HH:mm" (24-hour). Returns null for anything else. */
    fun parseTime(raw: String?): LocalTime? = runCatching {
        val parts = raw?.trim()?.split(":")
        if (parts?.size != 2) return@runCatching null
        val h = parts[0].toInt()
        val m = parts[1].toInt()
        if (h !in 0..23 || m !in 0..59) return@runCatching null
        LocalTime.of(h, m)
    }.getOrNull()

    /** True when [now] falls inside [start, end). Handles overnight windows (e.g. 22:00–06:00). */
    fun isWithin(start: LocalTime, end: LocalTime, now: LocalTime): Boolean {
        return if (start <= end) {
            now >= start && now < end
        } else {
            now >= start || now < end
        }
    }

    /** True when [now] is at/after [time] and the schedule has not already run today. */
    fun isDue(time: LocalTime, now: LocalTime, lastRunDate: String?, today: String): Boolean {
        return now >= time && lastRunDate != today
    }
}
