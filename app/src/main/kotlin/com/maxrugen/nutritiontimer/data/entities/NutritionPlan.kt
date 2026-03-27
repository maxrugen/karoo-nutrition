package com.maxrugen.nutritiontimer.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "nutrition_plans")
data class NutritionPlan(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val ftpWatts: Int = 200,
    val isActive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
