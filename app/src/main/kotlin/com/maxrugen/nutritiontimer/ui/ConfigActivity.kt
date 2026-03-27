package com.maxrugen.nutritiontimer.ui

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.maxrugen.nutritiontimer.R
import com.maxrugen.nutritiontimer.data.NutritionDatabase
import com.maxrugen.nutritiontimer.data.entities.NutritionItem
import com.maxrugen.nutritiontimer.data.entities.NutritionPlan
import com.maxrugen.nutritiontimer.data.entities.PlanWithItems
import kotlinx.coroutines.launch

class ConfigActivity : AppCompatActivity() {

    private lateinit var db: NutritionDatabase
    private lateinit var plansRecycler: RecyclerView
    private lateinit var itemsRecycler: RecyclerView
    private lateinit var emptyText: TextView
    private lateinit var editorPanel: View
    private lateinit var editPlanName: EditText
    private lateinit var editFtp: EditText

    private var plans = mutableListOf<PlanWithItems>()
    private val editingItems = mutableListOf<NutritionItem>()
    private var editingPlanId: Long = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_config)

        db = NutritionDatabase.getInstance(this)

        plansRecycler = findViewById(R.id.plans_recycler)
        itemsRecycler = findViewById(R.id.items_recycler)
        emptyText = findViewById(R.id.empty_text)
        editorPanel = findViewById(R.id.editor_panel)
        editPlanName = findViewById(R.id.edit_plan_name)
        editFtp = findViewById(R.id.edit_ftp)

        plansRecycler.layoutManager = LinearLayoutManager(this)
        itemsRecycler.layoutManager = LinearLayoutManager(this)

        findViewById<Button>(R.id.btn_create_plan).setOnClickListener {
            showEditor(null)
        }

        findViewById<Button>(R.id.btn_add_item).setOnClickListener {
            showAddItemDialog()
        }

        findViewById<Button>(R.id.btn_save_plan).setOnClickListener {
            savePlan()
        }

        loadPlans()
    }

    private fun loadPlans() {
        lifecycleScope.launch {
            plans.clear()
            plans.addAll(db.nutritionDao().getAllPlansWithItems())
            updatePlansList()
        }
    }

    private fun updatePlansList() {
        if (plans.isEmpty()) {
            emptyText.visibility = View.VISIBLE
            plansRecycler.visibility = View.GONE
        } else {
            emptyText.visibility = View.GONE
            plansRecycler.visibility = View.VISIBLE
            plansRecycler.adapter = PlansAdapter(plans,
                onActivate = { plan -> activatePlan(plan) },
                onEdit = { plan -> showEditor(plan) },
                onDelete = { plan -> deletePlan(plan) },
                onViewSummary = { startActivity(Intent(this, SummaryActivity::class.java)) }
            )
        }
    }

    private fun showEditor(planWithItems: PlanWithItems?) {
        editorPanel.visibility = View.VISIBLE
        editingItems.clear()

        if (planWithItems != null) {
            editPlanName.setText(planWithItems.plan.name)
            editFtp.setText(planWithItems.plan.ftpWatts.toString())
            editingPlanId = planWithItems.plan.id
            editingItems.addAll(planWithItems.items)
        } else {
            editPlanName.text.clear()
            editFtp.setText("200")
            editingPlanId = 0
        }

        updateItemsList()
    }

    private fun updateItemsList() {
        itemsRecycler.adapter = ItemsAdapter(editingItems)
    }

    private fun showAddItemDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_item, null)
        val editName = dialogView.findViewById<EditText>(R.id.edit_item_name)
        val editInterval = dialogView.findViewById<EditText>(R.id.edit_interval)
        val spinnerCategory = dialogView.findViewById<Spinner>(R.id.spinner_category)

        val categories = arrayOf("gel", "drink", "bar", "custom")
        val displayNames = arrayOf(
            getString(R.string.category_gel),
            getString(R.string.category_drink),
            getString(R.string.category_bar),
            getString(R.string.category_custom)
        )
        spinnerCategory.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, displayNames)

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.add_item))
            .setView(dialogView)
            .setPositiveButton(getString(R.string.add)) { _, _ ->
                val name = editName.text.toString().trim()
                val interval = editInterval.text.toString().toIntOrNull() ?: 30
                val category = categories[spinnerCategory.selectedItemPosition]

                if (name.isNotBlank()) {
                    editingItems.add(
                        NutritionItem(
                            name = name,
                            intervalMinutes = interval,
                            category = category,
                            planId = editingPlanId
                        )
                    )
                    updateItemsList()
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun savePlan() {
        val name = editPlanName.text.toString().trim()
        val ftp = editFtp.text.toString().toIntOrNull() ?: 200

        if (name.isBlank()) {
            editPlanName.error = "Name required"
            return
        }

        lifecycleScope.launch {
            val plan = NutritionPlan(
                id = editingPlanId,
                name = name,
                ftpWatts = ftp,
                isActive = editingPlanId != 0L && plans.any { it.plan.id == editingPlanId && it.plan.isActive }
            )
            val planId = db.nutritionDao().insertPlan(plan)
            db.nutritionDao().deleteItemsForPlan(planId)
            val items = editingItems.map { it.copy(id = 0, planId = planId) }
            db.nutritionDao().insertItems(items)

            editorPanel.visibility = View.GONE
            loadPlans()
        }
    }

    private fun activatePlan(planWithItems: PlanWithItems) {
        lifecycleScope.launch {
            db.nutritionDao().deactivateAllPlans()
            db.nutritionDao().activatePlan(planWithItems.plan.id)
            loadPlans()
        }
    }

    private fun deletePlan(planWithItems: PlanWithItems) {
        lifecycleScope.launch {
            db.nutritionDao().deletePlan(planWithItems.plan)
            loadPlans()
        }
    }

    // RecyclerView Adapters

    private class PlansAdapter(
        private val plans: List<PlanWithItems>,
        private val onActivate: (PlanWithItems) -> Unit,
        private val onEdit: (PlanWithItems) -> Unit,
        private val onDelete: (PlanWithItems) -> Unit,
        private val onViewSummary: () -> Unit
    ) : RecyclerView.Adapter<PlansAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val planName: TextView = view.findViewById(R.id.plan_name)
            val planInfo: TextView = view.findViewById(R.id.plan_info)
            val activeBadge: TextView = view.findViewById(R.id.active_badge)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_plan, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val plan = plans[position]
            holder.planName.text = plan.plan.name
            holder.planInfo.text = "${plan.items.size} items | FTP: ${plan.plan.ftpWatts}W"
            holder.activeBadge.visibility = if (plan.plan.isActive) View.VISIBLE else View.GONE

            holder.itemView.setOnClickListener { onEdit(plan) }
            holder.itemView.setOnLongClickListener {
                val context = holder.itemView.context
                AlertDialog.Builder(context)
                    .setItems(arrayOf("Activate", "Delete", "Ride History")) { _, which ->
                        when (which) {
                            0 -> onActivate(plan)
                            1 -> onDelete(plan)
                            2 -> onViewSummary()
                        }
                    }
                    .show()
                true
            }
        }

        override fun getItemCount() = plans.size
    }

    private class ItemsAdapter(
        private val items: List<NutritionItem>
    ) : RecyclerView.Adapter<ItemsAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val itemName: TextView = view.findViewById(R.id.item_name)
            val itemInterval: TextView = view.findViewById(R.id.item_interval)
            val itemCategory: TextView = view.findViewById(R.id.item_category)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_nutrition, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.itemName.text = item.name
            holder.itemInterval.text = "${item.intervalMinutes}min"
            holder.itemCategory.text = item.category
        }

        override fun getItemCount() = items.size
    }
}
