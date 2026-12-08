package com.example.lemon.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey
    val configId: Int = 1,
    val dailyLimitSeconds: Int = 1800,             // 30-minute shared pool
    val pauseGateDurationSeconds: Int = 10,        // reflection timer before launch
    val freezeGateDurationSeconds: Int = 30,       // how long the freeze overlay holds (adjustable)
    val coolingOffMinutes: Int = 15,
    val windDownStartTime: String = "22:30",
    val windDownEndTime: String = "07:00",
    val subFeatureBlockingEnabled: Boolean = true,
    val pendingDailyLimitSeconds: Int? = null,
    val coolingOffEndTime: Long = 0L
)
