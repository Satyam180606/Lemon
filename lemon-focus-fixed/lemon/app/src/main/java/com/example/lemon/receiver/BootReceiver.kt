package com.example.lemon.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.lemon.service.FocusMonitoringService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        context ?: return
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            FocusMonitoringService.startService(context)
        }
    }
}
