package com.maxrugen.nutritiontimer

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import com.maxrugen.nutritiontimer.data.NutritionDatabase
import com.maxrugen.nutritiontimer.data.entities.NutritionItem
import com.maxrugen.nutritiontimer.data.entities.PlanWithItems
import com.maxrugen.nutritiontimer.data.entities.RideLog
import com.maxrugen.nutritiontimer.data.models.ConsumptionEvent
import com.maxrugen.nutritiontimer.data.models.CountdownState
import com.maxrugen.nutritiontimer.data.models.UrgencyLevel
import com.maxrugen.nutritiontimer.utils.Constants
import com.maxrugen.nutritiontimer.utils.PowerZoneCalculator
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.InRideAlert
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class TimerManager(
    private val context: Context,
    private val karooSystem: KarooSystemService
) {
    private val db = NutritionDatabase.getInstance(context)
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // Observable countdown state
    private val _countdownState = MutableStateFlow(CountdownState())
    val countdownState: StateFlow<CountdownState> = _countdownState.asStateFlow()

    // Internal state
    private var currentPlan: PlanWithItems? = null
    private var rideStartTime: Long = 0
    private var rideElapsedSeconds: Long = 0
    private var currentPowerWatts: Int = 0
    private var currentPowerZone: Int = 1
    private var isRiding: Boolean = false
    private var isPaused: Boolean = false
    private val nutritionQueue = mutableListOf<NutritionItem>()
    private val consumptionLog = mutableListOf<ConsumptionEvent>()
    private var nextItemTriggerTime: Long = 0
    private var countdownJob: Job? = null

    init {
        loadActivePlan()
    }

    fun onRideStart() {
        rideStartTime = System.currentTimeMillis()
        rideElapsedSeconds = 0
        isRiding = true
        isPaused = false
        consumptionLog.clear()

        currentPlan?.let { plan ->
            nutritionQueue.clear()
            nutritionQueue.addAll(plan.items)
            scheduleNextItem()
        }

        startCountdownLoop()
    }

    fun onRidePause() {
        isPaused = true
    }

    fun onRideResume() {
        isPaused = false
    }

    fun onRideStop() {
        isRiding = false
        countdownJob?.cancel()

        scope.launch {
            val plan = currentPlan ?: return@launch
            val log = RideLog(
                rideStartTime = rideStartTime,
                planId = plan.plan.id,
                consumptionEventsJson = Json.encodeToString(consumptionLog.toList()),
                rideEndTime = System.currentTimeMillis()
            )
            db.nutritionDao().insertRideLog(log)
        }

        _countdownState.value = CountdownState()
    }

    fun updateElapsedTime(seconds: Double) {
        if (!isRiding || isPaused) return
        rideElapsedSeconds = seconds.toLong()
        checkNutritionTriggers()
        updateCountdownState()
    }

    fun updatePower(watts: Int) {
        currentPowerWatts = watts
        val ftp = currentPlan?.plan?.ftpWatts ?: Constants.DEFAULT_FTP
        currentPowerZone = PowerZoneCalculator.calculateZone(watts, ftp)
    }

    private fun checkNutritionTriggers() {
        if (nutritionQueue.isEmpty()) return
        if (rideElapsedSeconds >= nextItemTriggerTime) {
            val item = nutritionQueue.removeAt(0)
            triggerNutritionAlert(item)
            scheduleNextItem()
        }
    }

    private fun scheduleNextItem() {
        val nextItem = nutritionQueue.firstOrNull() ?: return
        val baseSeconds = nextItem.intervalMinutes * 60L
        val adjustment = PowerZoneCalculator.getIntervalAdjustment(currentPowerZone)
        val adjustedSeconds = (baseSeconds + adjustment).coerceAtLeast(Constants.MIN_INTERVAL_SECONDS)
        nextItemTriggerTime = rideElapsedSeconds + adjustedSeconds
    }

    private fun triggerNutritionAlert(item: NutritionItem) {
        karooSystem.dispatch(
            InRideAlert(
                id = "nutrition-${System.currentTimeMillis()}",
                icon = R.drawable.ic_nutrition,
                title = context.getString(R.string.nutrition_reminder),
                detail = context.getString(R.string.time_to_take, item.name),
                autoDismissMs = 10_000L,
                backgroundColor = androidx.core.content.ContextCompat.getColor(context, R.color.primary),
                textColor = androidx.core.content.ContextCompat.getColor(context, R.color.white)
            )
        )

        // Vibrate
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(500)
        }

        consumptionLog.add(
            ConsumptionEvent(
                itemName = item.name,
                timestampSeconds = rideElapsedSeconds,
                powerZone = currentPowerZone
            )
        )
    }

    private fun updateCountdownState() {
        val nextItem = nutritionQueue.firstOrNull()
        val secondsRemaining = if (nextItem != null) {
            (nextItemTriggerTime - rideElapsedSeconds).coerceAtLeast(0).toInt()
        } else {
            0
        }

        _countdownState.value = CountdownState(
            secondsRemaining = secondsRemaining,
            itemName = nextItem?.name ?: "No items",
            urgencyLevel = when {
                secondsRemaining < Constants.URGENCY_HIGH_THRESHOLD -> UrgencyLevel.HIGH
                secondsRemaining < Constants.URGENCY_MEDIUM_THRESHOLD -> UrgencyLevel.MEDIUM
                else -> UrgencyLevel.LOW
            }
        )
    }

    private fun startCountdownLoop() {
        countdownJob?.cancel()
        countdownJob = scope.launch {
            while (isActive && isRiding) {
                if (!isPaused) {
                    updateCountdownState()
                }
                delay(1000)
            }
        }
    }

    private fun loadActivePlan() {
        scope.launch {
            currentPlan = db.nutritionDao().getActivePlanWithItems()
            if (currentPlan != null) {
                _countdownState.value = CountdownState(
                    itemName = currentPlan?.items?.firstOrNull()?.name ?: "No items"
                )
            }
        }
    }

    fun reloadPlan() {
        loadActivePlan()
    }

    fun cleanup() {
        countdownJob?.cancel()
        scope.cancel()
    }
}
