package com.example.lemon.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** An app Lemon watches, with its own daily limit and its own cooling-off state. */
@Entity(tableName = "monitored_apps")
data class MonitoredAppEntity(
    @PrimaryKey
    val packageName: String,
    val label: String,
    val dailyLimitSeconds: Int = 1800,          // 30 min default, adjustable per app
    val pendingLimitSeconds: Int? = null,       // a raise waiting out the cooling-off
    val coolingOffEndTime: Long = 0L,           // epoch ms; 0 = none
    val addedAt: Long = System.currentTimeMillis()
)
