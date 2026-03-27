package com.maxrugen.nutritiontimer

import com.maxrugen.nutritiontimer.utils.TimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatterTest {

    @Test
    fun `format countdown zero`() {
        assertEquals("00:00", TimeFormatter.formatCountdown(0))
    }

    @Test
    fun `format countdown seconds only`() {
        assertEquals("00:45", TimeFormatter.formatCountdown(45))
    }

    @Test
    fun `format countdown minutes and seconds`() {
        assertEquals("12:30", TimeFormatter.formatCountdown(750))
    }

    @Test
    fun `format countdown large value`() {
        assertEquals("99:59", TimeFormatter.formatCountdown(5999))
    }

    @Test
    fun `format duration minutes only`() {
        assertEquals("5m", TimeFormatter.formatDuration(300))
    }

    @Test
    fun `format duration hours and minutes`() {
        assertEquals("1h 30m", TimeFormatter.formatDuration(5400))
    }

    @Test
    fun `format duration zero`() {
        assertEquals("0m", TimeFormatter.formatDuration(0))
    }
}
