package com.maxrugen.nutritiontimer.ui

import android.os.Bundle
import android.os.Environment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.maxrugen.nutritiontimer.R
import com.maxrugen.nutritiontimer.data.NutritionDatabase
import com.maxrugen.nutritiontimer.data.entities.RideLog
import com.maxrugen.nutritiontimer.data.models.ConsumptionEvent
import com.maxrugen.nutritiontimer.utils.TimeFormatter
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class SummaryActivity : AppCompatActivity() {

    private lateinit var db: NutritionDatabase
    private lateinit var ridesRecycler: RecyclerView
    private lateinit var emptyText: TextView
    private var rideLogs = listOf<RideLog>()
    private val json = Json { ignoreUnknownKeys = true }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_summary)

        db = NutritionDatabase.getInstance(this)
        ridesRecycler = findViewById(R.id.rides_recycler)
        emptyText = findViewById(R.id.empty_text)

        ridesRecycler.layoutManager = LinearLayoutManager(this)

        findViewById<View>(R.id.btn_export).setOnClickListener {
            exportCsv()
        }

        loadRides()
    }

    private fun loadRides() {
        lifecycleScope.launch {
            rideLogs = db.nutritionDao().getAllRideLogs()
            if (rideLogs.isEmpty()) {
                emptyText.visibility = View.VISIBLE
                ridesRecycler.visibility = View.GONE
            } else {
                emptyText.visibility = View.GONE
                ridesRecycler.visibility = View.VISIBLE
                ridesRecycler.adapter = RideLogsAdapter(rideLogs, json)
            }
        }
    }

    private fun exportCsv() {
        if (rideLogs.isEmpty()) {
            Toast.makeText(this, "No rides to export", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            val sb = StringBuilder()
            sb.appendLine("ride_date,ride_duration_seconds,item_name,consumed_at_seconds,power_zone")

            for (log in rideLogs) {
                val events: List<ConsumptionEvent> = try {
                    json.decodeFromString(log.consumptionEventsJson)
                } catch (_: Exception) {
                    emptyList()
                }
                val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(log.rideStartTime))
                val duration = ((log.rideEndTime ?: log.rideStartTime) - log.rideStartTime) / 1000

                for (event in events) {
                    sb.appendLine("$dateStr,$duration,${event.itemName},${event.timestampSeconds},${event.powerZone}")
                }

                if (events.isEmpty()) {
                    sb.appendLine("$dateStr,$duration,,,")
                }
            }

            val dir = getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            val file = File(dir, "nutrition_log_${System.currentTimeMillis()}.csv")
            file.writeText(sb.toString())

            runOnUiThread {
                Toast.makeText(this@SummaryActivity, "Exported to ${file.name}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private class RideLogsAdapter(
        private val logs: List<RideLog>,
        private val json: Json
    ) : RecyclerView.Adapter<RideLogsAdapter.ViewHolder>() {

        private val dateFormat = SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault())

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val rideDate: TextView = view.findViewById(R.id.ride_date)
            val rideDuration: TextView = view.findViewById(R.id.ride_duration)
            val rideItems: TextView = view.findViewById(R.id.ride_items)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_ride_log, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val log = logs[position]
            holder.rideDate.text = dateFormat.format(Date(log.rideStartTime))

            val durationSec = ((log.rideEndTime ?: log.rideStartTime) - log.rideStartTime) / 1000
            holder.rideDuration.text = TimeFormatter.formatDuration(durationSec)

            val events: List<ConsumptionEvent> = try {
                json.decodeFromString(log.consumptionEventsJson)
            } catch (_: Exception) {
                emptyList()
            }
            holder.rideItems.text = "${events.size} items consumed"
        }

        override fun getItemCount() = logs.size
    }
}
