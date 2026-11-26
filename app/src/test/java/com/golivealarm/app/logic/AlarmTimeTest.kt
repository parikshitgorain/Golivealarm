package com.golivealarm.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmTimeTest {

    private val zone = ZoneId.of("Asia/Kolkata")

    @Test
    fun futureTimeTodayRingsToday() {
        val now = ZonedDateTime.of(2026, 11, 26, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val trigger = AlarmTime.nextTriggerMillis(11, 30, now, zone)
        val at = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(trigger), zone)
        assertEquals(26, at.dayOfMonth)
        assertEquals(11, at.hour)
        assertEquals(30, at.minute)
        assertTrue(trigger > now)
    }

    @Test
    fun pastTimeTodayRingsTomorrow() {
        val now = ZonedDateTime.of(2026, 11, 26, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val trigger = AlarmTime.nextTriggerMillis(8, 0, now, zone)
        val at = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(trigger), zone)
        assertEquals(27, at.dayOfMonth)
        assertEquals(8, at.hour)
        assertEquals(0, at.minute)
        assertTrue(trigger > now)
    }

    @Test
    fun exactlyNowRingsTomorrowNotInThePast() {
        val now = ZonedDateTime.of(2026, 11, 26, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
        val trigger = AlarmTime.nextTriggerMillis(10, 0, now, zone)
        val at = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(trigger), zone)
        assertEquals(27, at.dayOfMonth)
        assertTrue(trigger > now)
    }

    @Test
    fun oneMinuteAheadRingsToday() {
        val now = ZonedDateTime.of(2026, 11, 26, 23, 59, 0, 0, zone).toInstant().toEpochMilli()
        val trigger = AlarmTime.nextTriggerMillis(23, 59, now, zone)
        // 23:59 is not after 23:59 now, so it must roll to tomorrow.
        val at = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(trigger), zone)
        assertEquals(27, at.dayOfMonth)
    }

    @Test
    fun describeFormatsTwelveHourClock() {
        assertEquals("7:05 AM", AlarmTime.describe(7, 5))
        assertEquals("12:00 PM", AlarmTime.describe(12, 0))
        assertEquals("12:30 AM", AlarmTime.describe(0, 30))
        assertEquals("9:45 PM", AlarmTime.describe(21, 45))
    }
}
