package com.example.lemon.ui

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import com.example.lemon.data.local.entity.AppConfigEntity
import com.example.lemon.data.repository.FocusRepository
import com.example.lemon.service.FocusAccessibilityService
import com.example.lemon.service.FocusMonitoringService
import com.example.lemon.ui.analytics.AnalyticsScreen
import com.example.lemon.ui.dashboard.DashboardScreen
import com.example.lemon.ui.permissions.PermissionsScreen
import com.example.lemon.ui.settings.InstalledApp
import com.example.lemon.ui.settings.SettingsScreen
import com.example.lemon.ui.theme.LemonTheme
import com.example.lemon.worker.MidnightResetWorker
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var repository: FocusRepository

    // Bumped on resume / permission result so permission cards re-check the system state.
    private var permissionRefreshTick by mutableIntStateOf(0)

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            permissionRefreshTick++
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = FocusRepository(this)
        MidnightResetWorker.schedule(this)
        runCatching { FocusMonitoringService.startService(this) }

        setContent {
            // Make sure the three default apps exist even before the accessibility service runs.
            LaunchedEffect(Unit) { repository.ensureDefaultApps() }

            LemonTheme {
                MainAppScreen(
                    repository = repository,
                    refreshTick = permissionRefreshTick,
                    isAccessibilityEnabled = ::isAccessibilityEnabled,
                    isUsageAccessEnabled = ::isUsageAccessGranted,
                    isOverlayEnabled = ::isOverlayGranted,
                    isBatteryOptExempted = ::isBatteryOptExempted,
                    isNotificationsEnabled = ::isNotificationsGranted,
                    onRequestNotifications = ::requestNotificationPermission,
                    loadInstalledApps = ::loadInstalledApps
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        permissionRefreshTick++
    }

    /** Every app with a launcher icon (needs the LAUNCHER <queries> entry in the manifest). */
    private fun loadInstalledApps(): List<InstalledApp> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(launcherIntent, 0)
            .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(packageManager).toString()) }
            .filter { it.packageName != packageName }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun isAccessibilityEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val expected = "$packageName/${FocusAccessibilityService::class.java.name}"
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) } ||
            enabled.split(':').any { it.startsWith("$packageName/") }
    }

    private fun isUsageAccessGranted(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun isOverlayGranted(): Boolean = Settings.canDrawOverlays(this)

    private fun isBatteryOptExempted(): Boolean =
        (getSystemService(Context.POWER_SERVICE) as PowerManager)
            .isIgnoringBatteryOptimizations(packageName)

    private fun isNotificationsGranted(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            this, Manifest.permission.POST_NOTIFICATIONS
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
    refreshTick: Int,
    isAccessibilityEnabled: () -> Boolean,
    isUsageAccessEnabled: () -> Boolean,
    isOverlayEnabled: () -> Boolean,
    isBatteryOptExempted: () -> Boolean,
    isNotificationsEnabled: () -> Boolean,
    onRequestNotifications: () -> Unit,
    loadInstalledApps: () -> List<InstalledApp>
) {
    var selectedTab by remember { mutableStateOf<NavTab>(NavTab.Dashboard) }

    val accessibilityOk = remember(refreshTick) { isAccessibilityEnabled() }
    val usageOk = remember(refreshTick) { isUsageAccessEnabled() }
    val overlayOk = remember(refreshTick) { isOverlayEnabled() }
    val batteryOk = remember(refreshTick) { isBatteryOptExempted() }
    val notificationsOk = remember(refreshTick) { isNotificationsEnabled() }

    val apps by repository.getMonitoredAppsFlow().collectAsState(initial = emptyList())
    val todayRows by repository.getTodayUsageFlow().collectAsState(initial = emptyList())
    val usageByPackage = remember(todayRows) { todayRows.associate { it.packageName to it.usedSeconds } }
    val config by repository.getAppConfigFlow().collectAsState(initial = AppConfigEntity())
    val historyRows by repository.get7DayHistoryFlow().collectAsState(initial = emptyList())
    val sessionLogs by repository.get7DaySessionLogsFlow().collectAsState(initial = emptyList())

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
                    apps = apps,
                    usageByPackage = usageByPackage,
                    config = config,
                    isAccessibilityEnabled = accessibilityOk,
                    onNavigateToPermissions = { selectedTab = NavTab.Permissions }
                )
                NavTab.Analytics -> AnalyticsScreen(
                    usageRows = historyRows,
                    apps = apps,
                    sessionLogs = sessionLogs
                )
                NavTab.Settings -> SettingsScreen(
                    config = config,
                    apps = apps,
                    loadInstalledApps = loadInstalledApps,
                    onRequestLimitChange = { pkg, seconds ->
                        scope.launch { repository.requestLimitChange(pkg, seconds) }
                    },
                    onCancelPendingChange = { pkg -> scope.launch { repository.cancelPendingLimitChange(pkg) } },
                    onAddApp = { pkg, label -> scope.launch { repository.addMonitoredApp(pkg, label) } },
                    onRemoveApp = { pkg -> scope.launch { repository.removeMonitoredApp(pkg) } },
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
