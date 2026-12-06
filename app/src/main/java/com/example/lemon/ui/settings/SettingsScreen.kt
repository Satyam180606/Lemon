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
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    config: AppConfigEntity,
    onRequestLimitChange: (Int) -> Unit,
    onCancelPendingChange: () -> Unit,
    onUpdateConfig: (AppConfigEntity) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var sliderValueMinutes by remember(config.dailyLimitSeconds) {
        mutableStateOf((config.dailyLimitSeconds / 60).toFloat())
    }

    var pendingTimerText by remember { mutableStateOf("") }

    LaunchedEffect(config.coolingOffEndTime) {
        while (config.pendingDailyLimitSeconds != null && config.coolingOffEndTime > 0L) {
            val now = System.currentTimeMillis()
            val diffMs = (config.coolingOffEndTime - now).coerceAtLeast(0L)
            if (diffMs == 0L) {
                pendingTimerText = "Ready to apply"
                break
            } else {
                val mins = (diffMs / (1000 * 60))
                val secs = (diffMs % (1000 * 60)) / 1000
                pendingTimerText = "%02dm %02ds remaining".format(mins, secs)
            }
            delay(1000L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Protection Settings",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        // Pending Cooling-Off Banner (FR-5)
        if (config.pendingDailyLimitSeconds != null && config.coolingOffEndTime > 0L) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "⏳ Cooling-Off Delay Active",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = "Proposed daily budget increase to ${config.pendingDailyLimitSeconds!! / 60} minutes is pending.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "Countdown: $pendingTimerText",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedButton(
                        onClick = onCancelPendingChange,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Abort Proposed Change")
                    }
                }
            }
        }

        // Shared Daily Budget Limit Card
        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Shared Daily Limit",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${sliderValueMinutes.toInt()} Minutes",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = "Aggregate 30-minute pool shared across Instagram, Snapchat, and YouTube.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )

                Slider(
                    value = sliderValueMinutes,
                    onValueChange = { sliderValueMinutes = it },
                    valueRange = 10f..120f,
                    steps = 21, // 5-minute increments
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val newSeconds = sliderValueMinutes.toInt() * 60
                        onRequestLimitChange(newSeconds)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (sliderValueMinutes.toInt() * 60 > config.dailyLimitSeconds)
                            "Request Limit Increase (Triggers 15-min Cooling Off)"
                        else
                            "Apply Limit Reduction Immediately"
                    )
                }
            }
        }

        // Sub-Feature Feed Blocking Toggle (FR-4)
        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sub-Feature Feed Blocking",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Automatically blocks YouTube Shorts, Instagram Reels, and Snapchat Spotlight views within 200 ms.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = config.subFeatureBlockingEnabled,
                    onCheckedChange = { isChecked ->
                        onUpdateConfig(config.copy(subFeatureBlockingEnabled = isChecked))
                    }
                )
            }
        }

        // Wind-Down Schedule Card (FR-6)
        Card(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Wind-Down Mode Schedule",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Immutable overnight lockdown active from ${config.windDownStartTime} to ${config.windDownEndTime}.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
        }
    }
}
