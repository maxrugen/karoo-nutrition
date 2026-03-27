package com.maxrugen.nutritiontimer.data.models

import kotlinx.serialization.Serializable

@Serializable
data class ConsumptionEvent(
    val itemName: String,
    val timestampSeconds: Long,
    val powerZone: Int
)
