package com.example.lemon.ui

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.lemon.data.local.entity.AppConfigEntity
import com.example.lemon.data.local.entity.DailyUsageEntity
import com.example.lemon.data.repository.FocusRepository
import com.example.lemon.service.FocusAccessibilityService
import com.example.lemon.service.FocusMonitoringService
import com.example.lemon.ui.analytics.AnalyticsScreen
import com.example.lemon.ui.dashboard.DashboardScreen
import com.example.lemon.ui.permissions.PermissionsScreen
import com.example.lemon.ui.settings.SettingsScreen
import com.example.lemon.worker.MidnightResetWorker
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var repository: FocusRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = FocusRepository(this)

        // Schedule Midnight Reset Worker & Start Monitoring Service
        MidnightResetWorker.schedule(this)
        FocusMonitoringService.startService(this)

        setContent {
            MaterialTheme {
                MainAppScreen(
                    repository = repository,
                    isAccessibilityEnabled = ::isAccessibilityServiceEnabled,
                    isUsageAccessEnabled = ::isUsageAccessGranted,
                    isOverlayEnabled = ::isOverlayPermissionGranted,
                    isBatteryOptExempted = ::isBatteryOptimizationExempted
                )
            }
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedService = "$packageName/${FocusAccessibilityService::class.java.canonicalName}"
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: ""
        return enabledServices.contains(expectedService) || enabledServices.contains(packageName)
    }

    private fun isUsageAccessGranted(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun isOverlayPermissionGranted(): Boolean {
        return Settings.canDrawOverlays(this)
    }

    private fun isBatteryOptimizationExempted(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(packageName)
    }
}

sealed class NavTab(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : NavTab("dashboard", "Dashboard", Icons.Default.Dashboard)
    object Analytics : NavTab("analytics", "Analytics", Icons.Default.BarChart)
    object Settings : NavTab("settings", "Settings", Icons.Default.Settings)
    object Permissions : NavTab("permissions", "Permissions", Icons.Default.Lock)
}

@Composable
fun MainAppScreen(
    repository: FocusRepository,
    isAccessibilityEnabled: () -> Boolean,
    isUsageAccessEnabled: () -> Boolean,
    isOverlayEnabled: () -> Boolean,
    isBatteryOptExempted: () -> Boolean
) {
    var selectedTab by remember { mutableStateOf<NavTab>(NavTab.Dashboard) }

    val todayUsage by repository.getTodayUsageFlow().collectAsState(initial = DailyUsageEntity(date = FocusRepository.getTodayDateString()))
    val config by repository.getAppConfigFlow().collectAsState(initial = AppConfigEntity())
    val history by repository.get7DayHistoryFlow().collectAsState(initial = emptyList())
    val sessionLogs by repository.get7DaySessionLogsFlow().collectAsState(initial = emptyList())

    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        bottomBar = {
            NavigationBar {
                val tabs = listOf(NavTab.Dashboard, NavTab.Analytics, NavTab.Settings, NavTab.Permissions)
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier.padding(innerPadding)
        ) {
            when (selectedTab) {
                NavTab.Dashboard -> DashboardScreen(
                    dailyUsage = todayUsage,
                    config = config,
                    isAccessibilityEnabled = isAccessibilityEnabled(),
                    onNavigateToPermissions = { selectedTab = NavTab.Permissions }
                )
                NavTab.Analytics -> AnalyticsScreen(
                    history = history,
                    sessionLogs = sessionLogs
                )
                NavTab.Settings -> SettingsScreen(
                    config = config,
                    onRequestLimitChange = { newLimit ->
                        coroutineScope.launch {
                            repository.requestDailyLimitChange(newLimit)
                        }
                    },
                    onCancelPendingChange = {
                        coroutineScope.launch {
                            repository.cancelPendingConfigChange()
                        }
                    },
                    onUpdateConfig = { updated ->
                        coroutineScope.launch {
                            repository.updateConfigDirect(updated)
                        }
                    }
                )
                NavTab.Permissions -> PermissionsScreen(
                    isAccessibilityEnabled = isAccessibilityEnabled(),
                    isUsageAccessEnabled = isUsageAccessEnabled(),
                    isOverlayEnabled = isOverlayEnabled(),
                    isBatteryOptExempted = isBatteryOptExempted()
                )
            }
        }
    }
}
