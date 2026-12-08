package com.example.lemon.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey
    val configId: Int = 1,
    val dailyLimitSeconds: Int = 1800, // 30 minutes
    val pauseGateDurationSeconds: Int = 10,
    val freezeGateDurationSeconds: Int = 10,
    val coolingOffMinutes: Int = 15,
    val windDownStartTime: String = "22:30",
    val windDownEndTime: String = "07:00",
    val subFeatureBlockingEnabled: Boolean = true,
    val monitorInstagram: Boolean = true,
    val monitorSnapchat: Boolean = true,
    val monitorYoutube: Boolean = true,
    val pendingDailyLimitSeconds: Int? = null,
    val coolingOffEndTime: Long = 0L
)
