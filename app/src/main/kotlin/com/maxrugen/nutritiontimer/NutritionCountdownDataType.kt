package com.maxrugen.nutritiontimer

import android.content.Context
import com.maxrugen.nutritiontimer.ui.NutritionDataFieldView
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.extension.DataTypeImpl
import io.hammerhead.karooext.internal.Emitter
import io.hammerhead.karooext.internal.ViewEmitter
import io.hammerhead.karooext.models.DataPoint
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.OnStreamState
import io.hammerhead.karooext.models.StreamState
import io.hammerhead.karooext.models.UpdateGraphicConfig
import io.hammerhead.karooext.models.ViewConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class NutritionCountdownDataType(
    private val karooSystem: KarooSystemService,
    extension: String,
    private val timerManager: TimerManager
) : DataTypeImpl(extension, "nutrition-countdown") {

    override fun startStream(emitter: Emitter<StreamState>) {
        val consumerIds = mutableListOf<String>()

        // Consume elapsed time data
        val elapsedTimeId = karooSystem.addConsumer<OnStreamState>(
            OnStreamState.StartStreaming(DataType.Type.ELAPSED_TIME),
            onError = { },
            onComplete = { }
        ) { event ->
            val value = (event.state as? StreamState.Streaming)?.dataPoint?.singleValue
            if (value != null) {
                timerManager.updateElapsedTime(value / 1000.0)
            }
        }
        consumerIds.add(elapsedTimeId)

        // Consume power data
        val powerId = karooSystem.addConsumer<OnStreamState>(
            OnStreamState.StartStreaming(DataType.Type.POWER),
            onError = { },
            onComplete = { }
        ) { event ->
            val value = (event.state as? StreamState.Streaming)?.dataPoint?.singleValue
            if (value != null) {
                timerManager.updatePower(value.toInt())
            }
        }
        consumerIds.add(powerId)

        // Emit our countdown state as stream data
        val job = CoroutineScope(Dispatchers.IO).launch {
            timerManager.countdownState.collect { state ->
                emitter.onNext(
                    StreamState.Streaming(
                        DataPoint(
                            dataTypeId = dataTypeId,
                            values = mapOf(
                                DataType.Field.SINGLE to state.secondsRemaining.toDouble()
                            )
                        )
                    )
                )
            }
        }

        emitter.setCancellable {
            consumerIds.forEach { karooSystem.removeConsumer(it) }
            job.cancel()
        }
    }

    override fun startView(context: Context, config: ViewConfig, emitter: ViewEmitter) {
        emitter.onNext(UpdateGraphicConfig(showHeader = false))

        val viewJob = CoroutineScope(Dispatchers.IO).launch {
            timerManager.countdownState.collect { state ->
                val remoteViews = NutritionDataFieldView.create(context, state)
                emitter.updateView(remoteViews)
            }
        }

        emitter.setCancellable {
            viewJob.cancel()
        }
    }
}
