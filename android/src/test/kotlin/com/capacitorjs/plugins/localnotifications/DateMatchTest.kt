package com.capacitorjs.plugins.localnotifications

import java.time.Instant
import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DateMatchTest {

    private lateinit var deviceZone: TimeZone

    @Before
    fun setUp() {
        deviceZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/London"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(deviceZone)
    }

    private fun thursdayEvening(zone: String?) = DateMatch().apply {
        weekday = Calendar.THURSDAY
        hour = 18
        minute = 30
        second = 0
        timeZone = zone
    }

    private fun DateMatch.nextAfter(instant: String): String =
        Instant.ofEpochMilli(nextTrigger(Date.from(Instant.parse(instant)))).toString()

    @Test
    fun usesTheDeviceZoneByDefault() {
        assertEquals("2026-12-31T18:30:00Z", thursdayEvening(null).nextAfter("2026-12-28T12:00:00Z"))
    }

    @Test
    fun usesTheGivenZone() {
        assertEquals("2026-12-31T23:30:00Z", thursdayEvening("America/New_York").nextAfter("2026-12-28T12:00:00Z"))
    }

    @Test
    fun keepsTheWallClockAcrossDaylightSaving() {
        // New York moves its clocks on March 14, 2027; London not until March 28.
        val match = thursdayEvening("America/New_York")
        assertEquals("2027-03-11T23:30:00Z", match.nextAfter("2027-03-08T12:00:00Z"))
        assertEquals("2027-03-18T22:30:00Z", match.nextAfter("2027-03-11T23:30:00Z"))
    }

    @Test
    fun keepsTheZoneInTheMatchString() {
        val match = thursdayEvening("America/New_York")
        // The first call sets `unit`, as scheduling does before the string is stored.
        match.nextAfter("2026-12-28T12:00:00Z")
        val restored = DateMatch.fromMatchString(match.toMatchString())
        assertEquals("America/New_York", restored.timeZone)
        assertEquals("2027-01-07T23:30:00Z", restored.nextAfter("2026-12-31T23:30:00Z"))
    }

    @Test
    fun keepsNoZoneInTheMatchString() {
        assertNull(DateMatch.fromMatchString(thursdayEvening(null).toMatchString()).timeZone)
    }

    @Test
    fun readsMatchStringsFromEarlierVersions() {
        val unit = Calendar.DAY_OF_WEEK
        val seven = DateMatch.fromMatchString("* * * 5 18 30 $unit")
        assertEquals(listOf(5, 18, 30, null, unit, null), seven.run { listOf(weekday, hour, minute, second, this.unit, timeZone) })
        val eight = DateMatch.fromMatchString("* * * 5 18 30 0 $unit")
        assertEquals(listOf(5, 18, 30, 0, unit, null), eight.run { listOf(weekday, hour, minute, second, this.unit, timeZone) })
        assertEquals("2026-12-31T18:30:00Z", eight.nextAfter("2026-12-28T12:00:00Z"))
    }

    @Test
    fun validatesZoneNames() {
        assertTrue(DateMatch.isValidTimeZone("America/New_York"))
        assertTrue(DateMatch.isValidTimeZone("Asia/Calcutta"))
        assertFalse(DateMatch.isValidTimeZone("Not/AZone"))
        assertFalse(DateMatch.isValidTimeZone(""))
    }
}
