package com.example.lemon.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.lemon.data.local.entity.SessionLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionLogEntity): Long

    @Update
    suspend fun updateSession(session: SessionLogEntity)

    @Query("SELECT * FROM session_logs WHERE sessionId = :id LIMIT 1")
    suspend fun getSessionById(id: Long): SessionLogEntity?

    @Query("SELECT * FROM session_logs WHERE startTime >= :startTime ORDER BY startTime DESC")
    fun getSessionsSinceFlow(startTime: Long): Flow<List<SessionLogEntity>>

    @Query("SELECT * FROM session_logs ORDER BY startTime DESC LIMIT :limit")
    fun getRecentSessionsFlow(limit: Int = 100): Flow<List<SessionLogEntity>>
}
