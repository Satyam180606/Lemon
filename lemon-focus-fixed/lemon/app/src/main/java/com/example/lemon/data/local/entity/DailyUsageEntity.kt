package com.example.lemon.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_usage")
data class DailyUsageEntity(
    @PrimaryKey
    val date: String,                          // YYYY-MM-DD
    val totalUsedSeconds: Int = 0,
    val instagramSeconds: Int = 0,
    val snapchatSeconds: Int = 0,
    val youtubeSeconds: Int = 0,
    val lastUpdatedTimestamp: Long = System.currentTimeMillis()
)
