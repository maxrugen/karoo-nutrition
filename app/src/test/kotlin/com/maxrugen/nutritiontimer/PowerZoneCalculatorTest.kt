package com.maxrugen.nutritiontimer

import com.maxrugen.nutritiontimer.utils.PowerZoneCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class PowerZoneCalculatorTest {

    @Test
    fun `zone 1 for low power`() {
        assertEquals(1, PowerZoneCalculator.calculateZone(100, 200)) // 50%
    }

    @Test
    fun `zone 2 for endurance power`() {
        assertEquals(2, PowerZoneCalculator.calculateZone(130, 200)) // 65%
    }

    @Test
    fun `zone 3 for tempo power`() {
        assertEquals(3, PowerZoneCalculator.calculateZone(170, 200)) // 85%
    }

    @Test
    fun `zone 4 for threshold power`() {
        assertEquals(4, PowerZoneCalculator.calculateZone(200, 200)) // 100%
    }

    @Test
    fun `zone 5 for vo2max power`() {
        assertEquals(5, PowerZoneCalculator.calculateZone(220, 200)) // 110%
    }

    @Test
    fun `zone 6 for anaerobic power`() {
        assertEquals(6, PowerZoneCalculator.calculateZone(260, 200)) // 130%
    }

    @Test
    fun `zone 7 for neuromuscular power`() {
        assertEquals(7, PowerZoneCalculator.calculateZone(320, 200)) // 160%
    }

    @Test
    fun `zone 1 for zero power`() {
        assertEquals(1, PowerZoneCalculator.calculateZone(0, 200))
    }

    @Test
    fun `zone 1 for zero ftp`() {
        assertEquals(1, PowerZoneCalculator.calculateZone(150, 0))
    }

    @Test
    fun `boundary between zone 1 and 2`() {
        // 55% of 200 = 110 -> still Z1
        assertEquals(1, PowerZoneCalculator.calculateZone(109, 200))
        // 56% of 200 = 112 -> Z2
        assertEquals(2, PowerZoneCalculator.calculateZone(112, 200))
    }

    @Test
    fun `interval adjustment correct for zones`() {
        assertEquals(0, PowerZoneCalculator.getIntervalAdjustment(1))
        assertEquals(0, PowerZoneCalculator.getIntervalAdjustment(2))
        assertEquals(-600, PowerZoneCalculator.getIntervalAdjustment(3))
        assertEquals(-600, PowerZoneCalculator.getIntervalAdjustment(4))
        assertEquals(-900, PowerZoneCalculator.getIntervalAdjustment(5))
        assertEquals(-900, PowerZoneCalculator.getIntervalAdjustment(6))
        assertEquals(-1200, PowerZoneCalculator.getIntervalAdjustment(7))
    }
}
