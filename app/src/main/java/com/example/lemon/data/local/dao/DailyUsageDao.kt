package com.example.lemon.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(dailyUsage: DailyUsageEntity)

    /** Creates today's row if it doesn't exist yet; never overwrites an existing row. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun ensureRow(row: DailyUsageEntity)

    /** Atomic increment — no read-modify-write race. */
    @Query(
        "UPDATE daily_usage SET " +
            "totalUsedSeconds = totalUsedSeconds + :total, " +
            "instagramSeconds = instagramSeconds + :instagram, " +
            "snapchatSeconds = snapchatSeconds + :snapchat, " +
            "youtubeSeconds = youtubeSeconds + :youtube, " +
            "lastUpdatedTimestamp = :timestamp " +
            "WHERE date = :date"
    )
    suspend fun addSeconds(
        date: String,
        total: Int,
        instagram: Int,
        snapchat: Int,
        youtube: Int,
        timestamp: Long
    )
}
