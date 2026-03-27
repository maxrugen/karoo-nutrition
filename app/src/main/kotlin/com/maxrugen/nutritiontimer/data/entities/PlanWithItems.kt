package com.maxrugen.nutritiontimer.data.entities

import androidx.room.Embedded
import androidx.room.Relation

data class PlanWithItems(
    @Embedded val plan: NutritionPlan,
    @Relation(
        parentColumn = "id",
        entityColumn = "planId"
    )
    val items: List<NutritionItem>
)
