package com.example.lemon.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "session_logs")
data class SessionLogEntity(
    @PrimaryKey(autoGenerate = true)
    val sessionId: Long = 0L,
    val packageName: String,
    val startTime: Long,
    val endTime: Long,
    val durationSeconds: Int = ((endTime - startTime) / 1000L).toInt().coerceAtLeast(0),
    val declaredIntent: String,
    val blockedReason: String? = null
)
