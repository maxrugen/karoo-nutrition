package com.maxrugen.nutritiontimer.data.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "nutrition_items",
    foreignKeys = [ForeignKey(
        entity = NutritionPlan::class,
        parentColumns = ["id"],
        childColumns = ["planId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("planId")]
)
data class NutritionItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val intervalMinutes: Int,
    val category: String,
    val planId: Long
)
