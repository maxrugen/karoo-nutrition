package com.maxrugen.nutritiontimer.ui

import android.content.Context
import android.graphics.Color
import android.widget.RemoteViews
import com.maxrugen.nutritiontimer.R
import com.maxrugen.nutritiontimer.data.models.CountdownState
import com.maxrugen.nutritiontimer.data.models.UrgencyLevel
import com.maxrugen.nutritiontimer.utils.TimeFormatter

object NutritionDataFieldView {

    fun create(context: Context, state: CountdownState): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.data_field_nutrition)

        views.setTextViewText(R.id.countdown_time, TimeFormatter.formatCountdown(state.secondsRemaining))
        views.setTextViewText(R.id.item_name, state.itemName)

        val textColor = when (state.urgencyLevel) {
            UrgencyLevel.HIGH -> Color.parseColor("#FF5252")
            UrgencyLevel.MEDIUM -> Color.parseColor("#FFEB3B")
            UrgencyLevel.LOW -> Color.parseColor("#FFFFFF")
        }
        views.setTextColor(R.id.countdown_time, textColor)

        return views
    }
}
