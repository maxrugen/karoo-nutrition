package com.maxrugen.nutritiontimer.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ride_logs")
data class RideLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val rideStartTime: Long,
    val planId: Long,
    val consumptionEventsJson: String = "[]",
    val rideEndTime: Long? = null
)
