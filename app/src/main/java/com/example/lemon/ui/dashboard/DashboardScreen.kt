package com.example.lemon.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lemon.data.local.entity.AppConfigEntity
import com.example.lemon.data.local.entity.DailyUsageEntity

@Composable
fun DashboardScreen(
    dailyUsage: DailyUsageEntity,
    config: AppConfigEntity,
    isAccessibilityEnabled: Boolean,
    onNavigateToPermissions: () -> Unit
) {
    val remainingSeconds = (config.dailyLimitSeconds - dailyUsage.totalUsedSeconds).coerceAtLeast(0)
    val usedMins = dailyUsage.totalUsedSeconds / 60
    val remainingMins = remainingSeconds / 60
    val remainingSecsMod = remainingSeconds % 60
    val progress = if (config.dailyLimitSeconds > 0) {
        (dailyUsage.totalUsedSeconds.toFloat() / config.dailyLimitSeconds).coerceIn(0f, 1f)
    } else {
        0f
    }

    val ringColor = when {
        progress >= 1f -> MaterialTheme.colorScheme.error
        progress >= 0.75f -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "🍋 Lemon",
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )

        if (!isAccessibilityEnabled) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                shape = RoundedCornerShape(14.dp),
                onClick = onNavigateToPermissions,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Accessibility Service Off",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            "App blocking won't work. Tap to fix →",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Shared Daily Budget",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                )
                Spacer(Modifier.height(16.dp))

                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(160.dp)) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxSize(),
                        color = ringColor,
                        strokeWidth = 13.dp,
                        trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f)
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "%d:%02d".format(remainingMins, remainingSecsMod),
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "left today",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "${usedMins}m used  ·  ${config.dailyLimitSeconds / 60}m limit",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
        }

        Text("Today's Breakdown", fontSize = 17.sp, fontWeight = FontWeight.Bold)

        AppUsageRow("Instagram", dailyUsage.instagramSeconds, Color(0xFFE1306C), isMonitored = config.monitorInstagram)
        AppUsageRow("Snapchat", dailyUsage.snapchatSeconds, Color(0xFFFFCA28), isMonitored = config.monitorSnapchat)
        AppUsageRow("YouTube", dailyUsage.youtubeSeconds, Color(0xFFFF1744), isMonitored = config.monitorYoutube)

        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Active Rules", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                RuleRow("${config.pauseGateDurationSeconds}s Pause Gate", active = true)
                RuleRow("Shorts & Reels Blocking", active = config.subFeatureBlockingEnabled)
                RuleRow("Wind-Down ${config.windDownStartTime}–${config.windDownEndTime}", active = true)
                RuleRow("${config.coolingOffMinutes}-min Anti-Bypass Delay", active = true)
            }
        }

        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun AppUsageRow(name: String, usedSeconds: Int, color: Color, isMonitored: Boolean) {
    val mins = usedSeconds / 60
    val secs = usedSeconds % 60
    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text(
                        text = if (isMonitored) "Monitored" else "Unmonitored",
                        fontSize = 11.sp,
                        color = if (isMonitored) MaterialTheme.colorScheme.primary else Color.Gray
                    )
                }
            }
            Text(
                "${mins}m ${secs}s",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = if (isMonitored) MaterialTheme.colorScheme.primary else Color.Gray
            )
        }
    }
}

@Composable
private fun RuleRow(title: String, active: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
            modifier = Modifier.weight(1f)
        )
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            tint = if (active) MaterialTheme.colorScheme.primary else Color.Gray,
            modifier = Modifier.size(18.dp)
        )
    }
}
