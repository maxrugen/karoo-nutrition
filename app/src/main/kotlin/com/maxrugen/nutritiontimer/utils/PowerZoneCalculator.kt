package com.maxrugen.nutritiontimer.utils

object PowerZoneCalculator {

    /**
     * Calculate power zone (1-7) based on current watts and FTP.
     *
     * Coggan's power zones:
     * Z1: < 55% FTP (Active Recovery)
     * Z2: 56-75% FTP (Endurance)
     * Z3: 76-90% FTP (Tempo)
     * Z4: 91-105% FTP (Threshold)
     * Z5: 106-120% FTP (VO2 Max)
     * Z6: 121-150% FTP (Anaerobic)
     * Z7: > 150% FTP (Neuromuscular)
     */
    fun calculateZone(powerWatts: Int, ftpWatts: Int): Int {
        if (ftpWatts <= 0 || powerWatts <= 0) return 1

        val percentage = (powerWatts.toDouble() / ftpWatts) * 100

        return when {
            percentage < 55 -> 1
            percentage < 76 -> 2
            percentage < 91 -> 3
            percentage < 106 -> 4
            percentage < 121 -> 5
            percentage < 151 -> 6
            else -> 7
        }
    }

    /**
     * Get nutrition interval adjustment (in seconds) for power zone.
     * Higher zones = shorter intervals (more frequent fueling).
     */
    fun getIntervalAdjustment(powerZone: Int): Int {
        return when (powerZone) {
            1, 2 -> 0
            3, 4 -> -600    // -10 minutes
            5, 6 -> -900    // -15 minutes
            7 -> -1200      // -20 minutes
            else -> 0
        }
    }
}
