package com.example.lemon.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey
    val configId: Int = 1,
    val pauseGateDurationSeconds: Int = 5,         // the "why are you opening this?" screen
    val freezeGateDurationSeconds: Int = 15,       // how long before "Go Home" is tappable on the freeze screen
    val coolingOffMinutes: Int = 15,
    val windDownEnabled: Boolean = true,
    val windDownStartTime: String = "22:30",
    val windDownEndTime: String = "07:00",
    val subFeatureBlockingEnabled: Boolean = true
)
