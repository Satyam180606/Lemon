package com.example.lemon.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lemon.data.local.entity.AppConfigEntity
import com.example.lemon.data.local.entity.MonitoredAppEntity
import com.example.lemon.data.repository.FocusRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

data class InstalledApp(val packageName: String, val label: String)

@Composable
fun SettingsScreen(
    config: AppConfigEntity,
    apps: List<MonitoredAppEntity>,
    loadInstalledApps: () -> List<InstalledApp>,
    onRequestLimitChange: (String, Int) -> Unit,
    onCancelPendingChange: (String) -> Unit,
    onAddApp: (String, String) -> Unit,
    onRemoveApp: (String) -> Unit,
    onUpdateConfig: (AppConfigEntity) -> Unit
) {
    var pauseGateSlider by remember(config.pauseGateDurationSeconds) {
        mutableFloatStateOf(config.pauseGateDurationSeconds.toFloat())
    }
    var freezeGateSlider by remember(config.freezeGateDurationSeconds) {
        mutableFloatStateOf(config.freezeGateDurationSeconds.toFloat())
    }
    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Settings ⚙️", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)

        // ── Monitored apps, each with its own limit ──────────────────────
        Text("Monitored apps", fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(
            "Every app has its own daily limit. Use it freely until the limit is hit — then a black " +
                "freeze screen covers that app until midnight.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )

        apps.forEach { app ->
            key(app.packageName) {
                AppLimitCard(
                    app = app,
                    coolingOffMinutes = config.coolingOffMinutes,
                    isDefault = app.packageName in FocusRepository.DEFAULT_PACKAGES,
                    onRequest = { seconds -> onRequestLimitChange(app.packageName, seconds) },
                    onCancel = { onCancelPendingChange(app.packageName) },
                    onRemove = { onRemoveApp(app.packageName) }
                )
            }
        }

        OutlinedButton(
            onClick = { showAddDialog = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("+ Add another app", fontWeight = FontWeight.Bold)
        }

        // ── Pause Gate duration ──────────────────────────────────────────
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("✋ Question screen", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${pauseGateSlider.roundToInt()}s",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    "How long the \"why are you opening this?\" screen holds before you can continue.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Slider(
                    value = pauseGateSlider,
                    onValueChange = { pauseGateSlider = it },
                    valueRange = 3f..30f,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onUpdateConfig(config.copy(pauseGateDurationSeconds = pauseGateSlider.roundToInt())) },
                    enabled = pauseGateSlider.roundToInt() != config.pauseGateDurationSeconds,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        }

        // ── Freeze hold duration ─────────────────────────────────────────
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🧊 Freeze screen hold", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${freezeGateSlider.roundToInt()}s",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    "How long the freeze screen holds before its \"Go Home\" button becomes tappable.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Slider(
                    value = freezeGateSlider,
                    onValueChange = { freezeGateSlider = it },
                    valueRange = 5f..120f,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onUpdateConfig(config.copy(freezeGateDurationSeconds = freezeGateSlider.roundToInt())) },
                    enabled = freezeGateSlider.roundToInt() != config.freezeGateDurationSeconds,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        }

        // ── Sub-feature feed blocking ────────────────────────────────────
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Block Shorts, Reels & Spotlight", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Exits short-form feeds on Instagram, YouTube and Snapchat. DMs and search still work.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Switch(
                    checked = config.subFeatureBlockingEnabled,
                    onCheckedChange = { onUpdateConfig(config.copy(subFeatureBlockingEnabled = it)) }
                )
            }
        }

        // ── Wind-down Lockout (Adjustable & Resizable) ──────────────────
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("🌙 Wind-Down Lockout", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Hard overnight lockdown window.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        )
                    }
                    Switch(
                        checked = config.windDownEnabled,
                        onCheckedChange = { onUpdateConfig(config.copy(windDownEnabled = it)) }
                    )
                }

                if (config.windDownEnabled) {
                    Text(
                        "Start Lockout Time:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("21:00", "22:00", "22:30", "23:00", "00:00").forEach { preset ->
                            FilterChip(
                                selected = config.windDownStartTime == preset,
                                onClick = { onUpdateConfig(config.copy(windDownStartTime = preset)) },
                                label = { Text(preset, fontSize = 12.sp) }
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Text(
                        "End Lockout Time:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("05:00", "06:00", "07:00", "08:00", "09:00").forEach { preset ->
                            FilterChip(
                                selected = config.windDownEndTime == preset,
                                onClick = { onUpdateConfig(config.copy(windDownEndTime = preset)) },
                                label = { Text(preset, fontSize = 12.sp) }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
    }

    if (showAddDialog) {
        AddAppDialog(
            monitored = apps.map { it.packageName }.toSet(),
            loadInstalledApps = loadInstalledApps,
            onPick = { picked ->
                onAddApp(picked.packageName, picked.label)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@Composable
private fun AppLimitCard(
    app: MonitoredAppEntity,
    coolingOffMinutes: Int,
    isDefault: Boolean,
    onRequest: (Int) -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit
) {
    var sliderMinutes by remember(app.dailyLimitSeconds) {
        mutableFloatStateOf(app.dailyLimitSeconds / 60f)
    }
    var pendingTimerText by remember { mutableStateOf("") }

    LaunchedEffect(app.coolingOffEndTime, app.pendingLimitSeconds) {
        while (app.pendingLimitSeconds != null && app.coolingOffEndTime > 0L) {
            val diffMs = (app.coolingOffEndTime - System.currentTimeMillis()).coerceAtLeast(0L)
            pendingTimerText = if (diffMs == 0L) "Applying…"
            else String.format(Locale.US, "%02dm %02ds", diffMs / 60_000, (diffMs % 60_000) / 1_000)
            if (diffMs == 0L) break
            delay(1000L)
        }
    }

    val minutes = sliderMinutes.roundToInt()
    val newSeconds = minutes * 60
    val isIncrease = newSeconds > app.dailyLimitSeconds
    val hasChanged = newSeconds != app.dailyLimitSeconds
    val pending = app.pendingLimitSeconds

    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(app.label, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1)
                Text(
                    "${minutes}m / day",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (pending != null) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "⏳ Raise to ${pending / 60}m applies in $pendingTimerText",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        OutlinedButton(onClick = onCancel, modifier = Modifier.align(Alignment.End)) {
                            Text("Abort change", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            Slider(
                value = sliderMinutes,
                onValueChange = { sliderMinutes = it },
                valueRange = 1f..180f,
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10, 30, 60, 90).forEach { preset ->
                    FilterChip(
                        selected = minutes == preset,
                        onClick = { sliderMinutes = preset.toFloat() },
                        label = { Text("${preset}m") }
                    )
                }
            }

            Button(
                onClick = { onRequest(newSeconds) },
                enabled = hasChanged,
                modifier = Modifier.fillMaxWidth(),
                colors = if (isIncrease) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                else ButtonDefaults.buttonColors()
            ) {
                Text(
                    text = when {
                        !hasChanged -> "Current limit (${minutes}m)"
                        isIncrease -> "Request raise → ${coolingOffMinutes}-min delay"
                        else -> "Apply lower limit now"
                    },
                    fontWeight = FontWeight.Bold
                )
            }

            if (isIncrease) {
                Text(
                    "⚠️ Raising a limit waits ${coolingOffMinutes} minutes first. Lowering it is instant.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            if (!isDefault) {
                TextButton(onClick = onRemove, modifier = Modifier.align(Alignment.End)) {
                    Text("Remove app", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun AddAppDialog(
    monitored: Set<String>,
    loadInstalledApps: () -> List<InstalledApp>,
    onPick: (InstalledApp) -> Unit,
    onDismiss: () -> Unit
) {
    var installed by remember { mutableStateOf<List<InstalledApp>?>(null) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        installed = withContext(Dispatchers.IO) { loadInstalledApps() }
    }

    val filtered = remember(query, installed, monitored) {
        installed.orEmpty().filter {
            it.packageName !in monitored &&
                (it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        title = { Text("Add an app to monitor") },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    label = { Text("Search") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                if (installed == null) {
                    Text("Loading apps…", fontSize = 13.sp)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(filtered, key = { it.packageName }) { app ->
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { onPick(app) }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text(app.label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Text(
                                    app.packageName,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }
                }
            }
        }
    )
}
