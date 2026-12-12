package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GoldDao {

    @Query("SELECT * FROM current_gold_prices")
    fun observeCurrentPrices(): Flow<List<CurrentGoldPriceEntity>>

    @Query("SELECT * FROM current_gold_prices")
    suspend fun getCurrentPricesOnce(): List<CurrentGoldPriceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCurrentPrices(prices: List<CurrentGoldPriceEntity>)

    @Query("SELECT * FROM price_history WHERE categoryId = :categoryId ORDER BY recordedAtMillis ASC")
    fun observeHistoryForCategory(categoryId: String): Flow<List<PriceHistoryEntity>>

    @Query("SELECT * FROM price_history WHERE categoryId = :categoryId ORDER BY recordedAtMillis DESC LIMIT 1")
    suspend fun getLatestHistoryForCategory(categoryId: String): PriceHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPriceHistory(entry: PriceHistoryEntity)

    @Query("SELECT * FROM target_alerts ORDER BY isEnabled DESC, createdAtMillis DESC")
    fun observeTargetAlerts(): Flow<List<TargetAlertEntity>>

    @Query("SELECT * FROM target_alerts WHERE isEnabled = 1")
    suspend fun getEnabledTargetAlertsOnce(): List<TargetAlertEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTargetAlert(alert: TargetAlertEntity): Long

    @Update
    suspend fun updateTargetAlert(alert: TargetAlertEntity)

    @Query("DELETE FROM target_alerts WHERE id = :id")
    suspend fun deleteTargetAlertById(id: Long)

    @Query("SELECT * FROM target_alerts WHERE id = :id")
    suspend fun getTargetAlertById(id: Long): TargetAlertEntity?

    @Query("SELECT * FROM alert_events ORDER BY createdAtMillis DESC LIMIT 50")
    fun observeAlertEvents(): Flow<List<AlertEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlertEvent(event: AlertEventEntity)

    @Query("DELETE FROM alert_events")
    suspend fun clearAlertEvents()

    @Query("UPDATE alert_events SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllEventsRead()
}
