package com.maxrugen.nutritiontimer.data.dao

import androidx.room.*
import com.maxrugen.nutritiontimer.data.entities.*

@Dao
interface NutritionDao {

    @Transaction
    @Query("SELECT * FROM nutrition_plans WHERE isActive = 1 LIMIT 1")
    suspend fun getActivePlanWithItems(): PlanWithItems?

    @Query("SELECT * FROM nutrition_plans ORDER BY createdAt DESC")
    suspend fun getAllPlans(): List<NutritionPlan>

    @Transaction
    @Query("SELECT * FROM nutrition_plans ORDER BY createdAt DESC")
    suspend fun getAllPlansWithItems(): List<PlanWithItems>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: NutritionPlan): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<NutritionItem>)

    @Query("UPDATE nutrition_plans SET isActive = 0")
    suspend fun deactivateAllPlans()

    @Query("UPDATE nutrition_plans SET isActive = 1 WHERE id = :planId")
    suspend fun activatePlan(planId: Long)

    @Delete
    suspend fun deletePlan(plan: NutritionPlan)

    @Query("DELETE FROM nutrition_items WHERE planId = :planId")
    suspend fun deleteItemsForPlan(planId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRideLog(rideLog: RideLog): Long

    @Query("SELECT * FROM ride_logs ORDER BY rideStartTime DESC")
    suspend fun getAllRideLogs(): List<RideLog>

    @Query("SELECT * FROM ride_logs WHERE id = :id")
    suspend fun getRideLog(id: Long): RideLog?
}
