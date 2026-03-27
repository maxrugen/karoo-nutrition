package com.maxrugen.nutritiontimer.data

import androidx.room.TypeConverter
import com.maxrugen.nutritiontimer.data.models.ConsumptionEvent
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Converters {

    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromConsumptionEventList(value: List<ConsumptionEvent>): String {
        return json.encodeToString(value)
    }

    @TypeConverter
    fun toConsumptionEventList(value: String): List<ConsumptionEvent> {
        return json.decodeFromString(value)
    }
}
