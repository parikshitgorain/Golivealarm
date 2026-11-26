package com.golivealarm.app.logic

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Next daily trigger for a time alarm. A time still ahead today rings
 * today; a time already passed today rings tomorrow, never in the past.
 * Pure logic, so it is unit tested without Android.
 */
object AlarmTime {

    fun nextTriggerMillis(hour: Int, minute: Int, nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val now = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zone)
        var target = now.toLocalDate().atTime(hour, minute).atZone(zone)
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        return target.toInstant().toEpochMilli()
    }

    fun describe(hour: Int, minute: Int): String {
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val amPm = if (hour < 12) "AM" else "PM"
        return "%d:%02d %s".format(h12, minute, amPm)
    }
}
