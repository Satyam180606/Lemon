package com.example.lemon.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lemon.data.local.entity.AppConfigEntity
import com.example.lemon.data.local.entity.MonitoredAppEntity

private val APP_COLORS = listOf(
    Color(0xFFE1306C), Color(0xFFFFCA28), Color(0xFFFF1744),
    Color(0xFF42A5F5), Color(0xFF66BB6A), Color(0xFFAB47BC)
)

@Composable
fun DashboardScreen(
    apps: List<MonitoredAppEntity>,
    usageByPackage: Map<String, Int>,
    config: AppConfigEntity,
    isAccessibilityEnabled: Boolean,
    onNavigateToPermissions: () -> Unit
) {
    val totalUsedSeconds = apps.sumOf { usageByPackage[it.packageName] ?: 0 }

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
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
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
            Column(modifier = Modifier.padding(22.dp).fillMaxWidth()) {
                Text(
                    text = "Scrolled today",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                )
                Text(
                    text = "${totalUsedSeconds / 60}m ${totalUsedSeconds % 60}s",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "across ${apps.size} monitored apps",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                )
            }
        }

        Text("App limits", fontSize = 17.sp, fontWeight = FontWeight.Bold)

        apps.forEachIndexed { index, app ->
            AppLimitRow(
                app = app,
                usedSeconds = usageByPackage[app.packageName] ?: 0,
                color = APP_COLORS[index % APP_COLORS.size]
            )
        }

        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Active Rules", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                RuleRow("${config.pauseGateDurationSeconds}s Pause Gate before every app", active = true)
                RuleRow("Black freeze screen when an app's limit is hit", active = true)
                RuleRow("Shorts & Reels Blocking", active = config.subFeatureBlockingEnabled)
                RuleRow("Wind-Down ${config.windDownStartTime}–${config.windDownEndTime}", active = config.windDownEnabled)
                RuleRow("${config.coolingOffMinutes}-min Anti-Bypass Delay", active = true)
            }
        }

        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun AppLimitRow(app: MonitoredAppEntity, usedSeconds: Int, color: Color) {
    val limit = app.dailyLimitSeconds.coerceAtLeast(1)
    val remaining = (limit - usedSeconds).coerceAtLeast(0)
    val progress = (usedSeconds.toFloat() / limit).coerceIn(0f, 1f)
    val barColor = when {
        progress >= 1f -> MaterialTheme.colorScheme.error
        progress >= 0.75f -> MaterialTheme.colorScheme.tertiary
        else -> color
    }

    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(color))
                    Spacer(Modifier.width(10.dp))
                    Text(app.label, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1)
                }
                Text(
                    text = if (remaining > 0) "%d:%02d left".format(remaining / 60, remaining % 60) else "🧊 Frozen",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = barColor
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                color = barColor,
                trackColor = barColor.copy(alpha = 0.18f)
            )
            Text(
                text = "${usedSeconds / 60}m ${usedSeconds % 60}s used · ${app.dailyLimitSeconds / 60}m limit",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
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
