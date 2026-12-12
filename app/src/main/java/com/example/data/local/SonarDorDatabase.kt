package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CurrentGoldPriceEntity::class,
        PriceHistoryEntity::class,
        TargetAlertEntity::class,
        AlertEventEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SonarDorDatabase : RoomDatabase() {
    abstract fun goldDao(): GoldDao

    companion object {
        @Volatile
        private var instance: SonarDorDatabase? = null

        fun getInstance(context: Context): SonarDorDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SonarDorDatabase::class.java,
                    "sonardor_gold.db"
                ).build().also { instance = it }
            }
        }
    }
}
