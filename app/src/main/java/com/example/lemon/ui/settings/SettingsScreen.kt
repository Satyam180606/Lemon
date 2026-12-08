package com.example.lemon.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    var pauseGateSeconds by remember(config.pauseGateDurationSeconds) {
        mutableFloatStateOf(config.pauseGateDurationSeconds.toFloat())
    }
    var freezeGateSeconds by remember(config.freezeGateDurationSeconds) {
        mutableFloatStateOf(config.freezeGateDurationSeconds.toFloat())
    }

    var pendingTimerText by remember { mutableStateOf("") }

    LaunchedEffect(config.coolingOffEndTime, config.pendingDailyLimitSeconds) {
        while (config.pendingDailyLimitSeconds != null && config.coolingOffEndTime > 0L) {
            val diffMs = (config.coolingOffEndTime - System.currentTimeMillis()).coerceAtLeast(0L)
            pendingTimerText = if (diffMs == 0L) {
                "Applying…"
            } else {
                val m = diffMs / 60_000
                val s = (diffMs % 60_000) / 1_000
                "%02dm %02ds".format(m, s)
            }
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

        val pendingLimit = config.pendingDailyLimitSeconds
        if (pendingLimit != null) {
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
                        "Proposed increase to ${pendingLimit / 60}m is pending.",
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

        // Monitored Target Applications Card
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Monitored Target Applications",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Select which social media apps Lemon actively monitors and restricts.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )

                AppToggleRow("Instagram", config.monitorInstagram) { isChecked ->
                    onUpdateConfig(config.copy(monitorInstagram = isChecked))
                }

                AppToggleRow("Snapchat", config.monitorSnapchat) { isChecked ->
                    onUpdateConfig(config.copy(monitorSnapchat = isChecked))
                }

                AppToggleRow("YouTube", config.monitorYoutube) { isChecked ->
                    onUpdateConfig(config.copy(monitorYoutube = isChecked))
                }
            }
        }

        // Shared Daily Budget Limit Card
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val roundedMinutes = sliderMinutes.roundToInt()

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Shared Daily Limit", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${roundedMinutes}m",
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

                val newSeconds = roundedMinutes * 60
                val isIncrease = newSeconds > config.dailyLimitSeconds
                val hasChanged = newSeconds != config.dailyLimitSeconds

                Button(
                    onClick = { onRequestLimitChange(newSeconds) },
                    enabled = hasChanged,
                    modifier = Modifier.fillMaxWidth(),
                    colors = if (isIncrease) {
                        ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                    } else {
                        ButtonDefaults.buttonColors()
                    }
                ) {
                    Text(
                        text = when {
                            !hasChanged -> "Current Limit (${roundedMinutes}m)"
                            isIncrease -> "Request Increase → ${config.coolingOffMinutes}-min Delay"
                            else -> "Apply Reduction Now"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isIncrease) {
                    Text(
                        "⚠️ Increases require a ${config.coolingOffMinutes}-minute cooling-off period.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        // Pause Gate Duration Card
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val currentPause = pauseGateSeconds.roundToInt()
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pause Gate Reflection Duration", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${currentPause}s",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    "Reflection delay before opening any monitored app.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )

                Slider(
                    value = pauseGateSeconds,
                    onValueChange = {
                        pauseGateSeconds = it
                        onUpdateConfig(config.copy(pauseGateDurationSeconds = it.roundToInt()))
                    },
                    valueRange = 5f..60f,
                    steps = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Freeze Gate Duration Card
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val currentFreeze = freezeGateSeconds.roundToInt()
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Freeze Gate Hold Duration", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${currentFreeze}s",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    "Hold time on the black screen when quota is reached or wind-down is active before 'Return Home' becomes tappable.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )

                Slider(
                    value = freezeGateSeconds,
                    onValueChange = {
                        freezeGateSeconds = it
                        onUpdateConfig(config.copy(freezeGateDurationSeconds = it.roundToInt()))
                    },
                    valueRange = 10f..120f,
                    steps = 21,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Sub-feature Feed Blocking Card
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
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

        // Wind-Down Card
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("🌙 Wind-Down Lockout", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Hard lockdown from ${config.windDownStartTime} to ${config.windDownEndTime} every day. Cannot be disabled during the window.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                )
            }
        }

        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun AppToggleRow(
    appName: String,
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(appName, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Switch(
            checked = isEnabled,
            onCheckedChange = onToggle
        )
    }
}
