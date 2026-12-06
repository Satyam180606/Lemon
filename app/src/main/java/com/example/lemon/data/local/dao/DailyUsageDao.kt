package com.example.lemon.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.lemon.data.local.entity.DailyUsageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyUsageDao {

    @Query("SELECT * FROM daily_usage WHERE date = :date")
    fun getByDateFlow(date: String): Flow<DailyUsageEntity?>

    @Query("SELECT * FROM daily_usage WHERE date = :date")
    suspend fun getByDate(date: String): DailyUsageEntity?

    @Query("SELECT * FROM daily_usage WHERE date >= :startDate ORDER BY date ASC")
    fun get7DayHistoryFlow(startDate: String): Flow<List<DailyUsageEntity>>

    @Query("SELECT * FROM daily_usage WHERE date >= :startDate ORDER BY date ASC")
    suspend fun get7DayHistory(startDate: String): List<DailyUsageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(dailyUsage: DailyUsageEntity)

    @Transaction
    suspend fun incrementUsageForPackage(date: String, packageName: String, timestamp: Long) {
        val existing = getByDate(date) ?: DailyUsageEntity(date = date)
        val instaInc = if (packageName == "com.instagram.android") 1 else 0
        val snapInc = if (packageName == "com.snapchat.android") 1 else 0
        val ytInc = if (packageName == "com.google.android.youtube") 1 else 0

        val updated = existing.copy(
            totalUsedSeconds = existing.totalUsedSeconds + 1,
            instagramSeconds = existing.instagramSeconds + instaInc,
            snapchatSeconds = existing.snapchatSeconds + snapInc,
            youtubeSeconds = existing.youtubeSeconds + ytInc,
            lastUpdatedTimestamp = timestamp
        )
        upsert(updated)
    }
}
