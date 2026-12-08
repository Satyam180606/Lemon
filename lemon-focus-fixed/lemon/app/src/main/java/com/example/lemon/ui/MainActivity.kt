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
import com.example.lemon.ui.theme.LemonTheme
import com.example.lemon.worker.MidnightResetWorker
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var repository: FocusRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = FocusRepository(this)
        MidnightResetWorker.schedule(this)
        FocusMonitoringService.startService(this)

        setContent {
            LemonTheme {
                MainAppScreen(
                    repository = repository,
                    isAccessibilityEnabled = ::isAccessibilityEnabled,
                    isUsageAccessEnabled = ::isUsageAccessGranted,
                    isOverlayEnabled = ::isOverlayGranted,
                    isBatteryOptExempted = ::isBatteryOptExempted
                )
            }
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        val expected = "$packageName/${FocusAccessibilityService::class.java.canonicalName}"
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: ""
        return enabled.contains(expected) || enabled.contains(packageName)
    }

    private fun isUsageAccessGranted(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(), packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(), packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun isOverlayGranted(): Boolean = Settings.canDrawOverlays(this)

    private fun isBatteryOptExempted(): Boolean =
        (getSystemService(Context.POWER_SERVICE) as PowerManager)
            .isIgnoringBatteryOptimizations(packageName)
}

// ─────────────────────────────────────────────────────────────────────────────
// Nav tabs
// ─────────────────────────────────────────────────────────────────────────────

sealed class NavTab(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : NavTab("dashboard", "Home", Icons.Default.Dashboard)
    object Analytics : NavTab("analytics", "Stats", Icons.Default.BarChart)
    object Settings : NavTab("settings", "Settings", Icons.Default.Settings)
    object Permissions : NavTab("permissions", "Perms", Icons.Default.Lock)
}

// ─────────────────────────────────────────────────────────────────────────────
// Root composable
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun MainAppScreen(
    repository: FocusRepository,
    isAccessibilityEnabled: () -> Boolean,
    isUsageAccessEnabled: () -> Boolean,
    isOverlayEnabled: () -> Boolean,
    isBatteryOptExempted: () -> Boolean
) {
    var selectedTab by remember { mutableStateOf<NavTab>(NavTab.Dashboard) }

    val todayUsage by repository.getTodayUsageFlow()
        .collectAsState(initial = DailyUsageEntity(date = FocusRepository.getTodayDateString()))
    val config by repository.getAppConfigFlow()
        .collectAsState(initial = AppConfigEntity())
    val history by repository.get7DayHistoryFlow()
        .collectAsState(initial = emptyList())
    val sessionLogs by repository.get7DaySessionLogsFlow()
        .collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()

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
    ) { inner ->
        Surface(modifier = Modifier.padding(inner)) {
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
                    onRequestLimitChange = { scope.launch { repository.requestDailyLimitChange(it) } },
                    onCancelPendingChange = { scope.launch { repository.cancelPendingConfigChange() } },
                    onUpdateConfig = { scope.launch { repository.updateConfigDirect(it) } }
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
