package com.maxrugen.nutritiontimer.data.models

enum class UrgencyLevel {
    LOW, MEDIUM, HIGH
}

data class CountdownState(
    val secondsRemaining: Int = 0,
    val itemName: String = "No plan",
    val urgencyLevel: UrgencyLevel = UrgencyLevel.LOW
)
