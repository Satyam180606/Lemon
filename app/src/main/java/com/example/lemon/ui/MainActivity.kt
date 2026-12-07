package com.example.lemon.ui

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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

    private var permissionRefreshTick by mutableIntStateOf(0)

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            permissionRefreshTick++
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = FocusRepository(this)
        MidnightResetWorker.schedule(this)
        FocusMonitoringService.startService(this)

        setContent {
            LemonTheme {
                MainAppScreen(
                    repository = repository,
                    externalRefreshTick = permissionRefreshTick,
                    isAccessibilityEnabled = ::isAccessibilityEnabled,
                    isUsageAccessEnabled = ::isUsageAccessGranted,
                    isOverlayEnabled = ::isOverlayGranted,
                    isBatteryOptExempted = ::isBatteryOptExempted,
                    isNotificationsEnabled = ::isNotificationsGranted,
                    onRequestNotifications = ::requestNotificationPermission
                )
            }
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        val expected = "$packageName/${FocusAccessibilityService::class.java.canonicalName}"
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(':').any { it == expected || it.startsWith("$packageName/") }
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

    private fun isOverlayGranted(): Boolean = Settings.canDrawOverlays(this)

    private fun isBatteryOptExempted(): Boolean =
        (getSystemService(Context.POWER_SERVICE) as PowerManager)
            .isIgnoringBatteryOptimizations(packageName)

    private fun isNotificationsGranted(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

sealed class NavTab(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : NavTab("dashboard", "Home", Icons.Default.Dashboard)
    object Analytics : NavTab("analytics", "Stats", Icons.Default.BarChart)
    object Settings : NavTab("settings", "Settings", Icons.Default.Settings)
    object Permissions : NavTab("permissions", "Perms", Icons.Default.Lock)
}

@Composable
fun MainAppScreen(
    repository: FocusRepository,
    externalRefreshTick: Int,
    isAccessibilityEnabled: () -> Boolean,
    isUsageAccessEnabled: () -> Boolean,
    isOverlayEnabled: () -> Boolean,
    isBatteryOptExempted: () -> Boolean,
    isNotificationsEnabled: () -> Boolean,
    onRequestNotifications: () -> Unit
) {
    var selectedTab by remember { mutableStateOf<NavTab>(NavTab.Dashboard) }
    var resumeTick by remember { mutableIntStateOf(0) }

    // Re-check system permissions whenever the user returns from Android Settings.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val refreshKey = resumeTick + externalRefreshTick
    val accessibilityOk = remember(refreshKey) { isAccessibilityEnabled() }
    val usageOk = remember(refreshKey) { isUsageAccessEnabled() }
    val overlayOk = remember(refreshKey) { isOverlayEnabled() }
    val batteryOk = remember(refreshKey) { isBatteryOptExempted() }
    val notificationsOk = remember(refreshKey) { isNotificationsEnabled() }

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
                    isAccessibilityEnabled = accessibilityOk,
                    onNavigateToPermissions = { selectedTab = NavTab.Permissions }
                )
                NavTab.Analytics -> AnalyticsScreen(
                    history = history,
                    sessionLogs = sessionLogs,
                    dailyLimitSeconds = config.dailyLimitSeconds
                )
                NavTab.Settings -> SettingsScreen(
                    config = config,
                    onRequestLimitChange = { scope.launch { repository.requestDailyLimitChange(it) } },
                    onCancelPendingChange = { scope.launch { repository.cancelPendingConfigChange() } },
                    onUpdateConfig = { scope.launch { repository.updateConfigDirect(it) } }
                )
                NavTab.Permissions -> PermissionsScreen(
                    isAccessibilityEnabled = accessibilityOk,
                    isUsageAccessEnabled = usageOk,
                    isOverlayEnabled = overlayOk,
                    isBatteryOptExempted = batteryOk,
                    isNotificationsEnabled = notificationsOk,
                    onRequestNotifications = onRequestNotifications
                )
            }
        }
    }
}
