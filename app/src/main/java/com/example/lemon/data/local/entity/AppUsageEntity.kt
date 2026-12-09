package com.example.lemon.data.local.entity

import androidx.room.Entity

/** Seconds used today for ONE monitored app. One row per (date, app). */
@Entity(tableName = "app_usage", primaryKeys = ["date", "packageName"])
data class AppUsageEntity(
    val date: String,                 // YYYY-MM-DD
    val packageName: String,
    val usedSeconds: Int = 0,
    val lastUpdatedTimestamp: Long = System.currentTimeMillis()
)
