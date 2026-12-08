package com.example.lemon.ui.settings

import androidx.compose.foundation.layout.*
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
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    config: AppConfigEntity,
    onRequestLimitChange: (Int) -> Unit,
    onCancelPendingChange: () -> Unit,
    onUpdateConfig: (AppConfigEntity) -> Unit
) {
    var sliderMinutes by remember(config.dailyLimitSeconds) {
        mutableFloatStateOf((config.dailyLimitSeconds / 60).toFloat())
    }
    // pause gate slider (seconds: 5–30)
    var pauseGateSlider by remember(config.pauseGateDurationSeconds) {
        mutableFloatStateOf(config.pauseGateDurationSeconds.toFloat())
    }
    // freeze gate slider (seconds: 10–120)
    var freezeGateSlider by remember(config.freezeGateDurationSeconds) {
        mutableFloatStateOf(config.freezeGateDurationSeconds.toFloat())
    }
    var pendingTimerText by remember { mutableStateOf("") }

    LaunchedEffect(config.coolingOffEndTime) {
        while (config.pendingDailyLimitSeconds != null && config.coolingOffEndTime > 0L) {
            val diffMs = (config.coolingOffEndTime - System.currentTimeMillis()).coerceAtLeast(0L)
            pendingTimerText = if (diffMs == 0L) "Applying…"
            else "%02dm %02ds".format(diffMs / 60_000, (diffMs % 60_000) / 1_000)
            if (diffMs == 0L) break
            delay(1000L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Settings ⚙️", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)

        // ── Cooling-Off banner ───────────────────────────────────────────
        if (config.pendingDailyLimitSeconds != null) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "⏳ Cooling-Off Active",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        "Proposed increase to ${config.pendingDailyLimitSeconds!! / 60}m is pending.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                    )
                    Text(
                        "⏱ $pendingTimerText remaining",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        "This prevents impulsive limit increases. You can still abort below.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.65f)
                    )
                    OutlinedButton(
                        onClick = onCancelPendingChange,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Abort Change", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // ── Shared daily budget ──────────────────────────────────────────
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Shared Daily Limit", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${sliderMinutes.roundToInt()}m",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    "One pool shared across Instagram, Snapchat & YouTube.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Slider(
                    value = sliderMinutes,
                    onValueChange = { sliderMinutes = it },
                    valueRange = 10f..120f,
                    steps = 21,
                    modifier = Modifier.fillMaxWidth()
                )

                val newSeconds = sliderMinutes.roundToInt() * 60
                val isIncrease = newSeconds > config.dailyLimitSeconds

                Button(
                    onClick = { onRequestLimitChange(newSeconds) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = if (isIncrease)
                        ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                    else ButtonDefaults.buttonColors()
                ) {
                    Text(
                        text = if (isIncrease) "Request Increase → 15-min Delay"
                               else "Apply Reduction Now",
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isIncrease) {
                    Text(
                        "⚠️ Increases require a 15-minute cooling-off period.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        // ── Pause Gate duration ──────────────────────────────────────────
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("✋ Pause Gate Duration", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${pauseGateSlider.roundToInt()}s",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    "How long you must wait before opening a monitored app.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Slider(
                    value = pauseGateSlider,
                    onValueChange = { pauseGateSlider = it },
                    valueRange = 5f..30f,
                    steps = 4,  // 5, 10, 15, 20, 25, 30
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onUpdateConfig(
                            config.copy(pauseGateDurationSeconds = pauseGateSlider.roundToInt())
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Pause Duration", fontWeight = FontWeight.Bold)
                }
            }
        }

        // ── Freeze Gate duration ─────────────────────────────────────────
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🧊 Freeze Screen Hold", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${freezeGateSlider.roundToInt()}s",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    "How long the freeze overlay holds before \"Go Home\" becomes tappable. When your quota runs out, this is the minimum time you spend off the app.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Slider(
                    value = freezeGateSlider,
                    onValueChange = { freezeGateSlider = it },
                    valueRange = 10f..120f,
                    steps = 10,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onUpdateConfig(
                            config.copy(freezeGateDurationSeconds = freezeGateSlider.roundToInt())
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Freeze Duration", fontWeight = FontWeight.Bold)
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
                    Text(
                        "Block Shorts, Reels & Spotlight",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Exits algorithmic short-form feeds within 200ms. DMs and search still work.",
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

        // ── Wind-down info ───────────────────────────────────────────────
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("🌙 Wind-Down Lockout", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Hard lockdown from ${config.windDownStartTime} to ${config.windDownEndTime} every day.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                )
            }
        }

        Spacer(Modifier.height(4.dp))
    }
}
