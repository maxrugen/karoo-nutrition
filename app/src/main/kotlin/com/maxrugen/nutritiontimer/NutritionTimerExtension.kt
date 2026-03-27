package com.maxrugen.nutritiontimer

import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.extension.KarooExtension
import io.hammerhead.karooext.models.RideState

class NutritionTimerExtension : KarooExtension("nutrition-timer", "1") {

    lateinit var karooSystem: KarooSystemService
        private set
    lateinit var timerManager: TimerManager
        private set

    private var rideStateConsumerId: String? = null

    override val types by lazy {
        listOf(
            NutritionCountdownDataType(karooSystem, extension, timerManager)
        )
    }

    override fun onCreate() {
        super.onCreate()
        karooSystem = KarooSystemService(this)
        timerManager = TimerManager(this, karooSystem)

        karooSystem.connect { connected ->
            if (connected) {
                rideStateConsumerId = karooSystem.addConsumer<RideState>(
                    onError = { },
                    onComplete = { }
                ) { rideState ->
                    when (rideState) {
                        is RideState.Recording -> timerManager.onRideStart()
                        is RideState.Paused -> timerManager.onRidePause()
                        is RideState.Idle -> timerManager.onRideStop()
                        else -> {}
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        rideStateConsumerId?.let { karooSystem.removeConsumer(it) }
        timerManager.cleanup()
        karooSystem.disconnect()
        super.onDestroy()
    }
}
