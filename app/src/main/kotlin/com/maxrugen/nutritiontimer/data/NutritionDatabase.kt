package com.maxrugen.nutritiontimer.data

import android.content.Context
import androidx.room.*
import com.maxrugen.nutritiontimer.data.dao.NutritionDao
import com.maxrugen.nutritiontimer.data.entities.*

@Database(
    entities = [
        NutritionPlan::class,
        NutritionItem::class,
        RideLog::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class NutritionDatabase : RoomDatabase() {

    abstract fun nutritionDao(): NutritionDao

    companion object {
        @Volatile
        private var INSTANCE: NutritionDatabase? = null

        fun getInstance(context: Context): NutritionDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    NutritionDatabase::class.java,
                    "nutrition_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
