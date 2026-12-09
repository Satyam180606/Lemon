package com.example.lemon.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.lemon.data.local.entity.AppUsageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppUsageDao {

    @Query("SELECT * FROM app_usage WHERE date = :date")
    fun getForDateFlow(date: String): Flow<List<AppUsageEntity>>

    @Query("SELECT usedSeconds FROM app_usage WHERE date = :date AND packageName = :pkg")
    suspend fun getUsed(date: String, pkg: String): Int?

    @Query("SELECT * FROM app_usage WHERE date >= :startDate ORDER BY date ASC")
    fun getSinceFlow(startDate: String): Flow<List<AppUsageEntity>>

    /** Creates the (date, app) row if missing; never overwrites an existing one. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun ensureRow(row: AppUsageEntity)

    /** Atomic increment — no read-modify-write race. */
    @Query(
        "UPDATE app_usage SET usedSeconds = usedSeconds + :seconds, lastUpdatedTimestamp = :timestamp " +
            "WHERE date = :date AND packageName = :pkg"
    )
    suspend fun addSeconds(date: String, pkg: String, seconds: Int, timestamp: Long)
}
