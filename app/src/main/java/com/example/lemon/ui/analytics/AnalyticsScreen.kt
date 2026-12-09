package com.example.lemon.ui.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lemon.data.local.entity.AppUsageEntity
import com.example.lemon.data.local.entity.MonitoredAppEntity
import com.example.lemon.data.local.entity.SessionLogEntity
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
    usageRows: List<AppUsageEntity>,
    apps: List<MonitoredAppEntity>,
    sessionLogs: List<SessionLogEntity>
) {
    // One bar per day: total seconds across all monitored apps.
    val history = remember(usageRows) {
        usageRows.groupBy { it.date }
            .map { (date, rows) -> DayUsage(date, rows.sumOf { it.usedSeconds }) }
            .sortedBy { it.date }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Behavioral Telemetry", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)

        // ── 7-day bar chart ──────────────────────────────────────────────
        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Rolling 7-Day Usage", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Daily minutes across Instagram, Snapchat & YouTube",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )

                // Daily limit reference line label
                val limitMins = (apps.sumOf { it.dailyLimitSeconds } / 60).coerceAtLeast(1)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        "── ${limitMins}m combined limit",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    if (history.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                "No data yet — open an app to start tracking.",
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    } else {
                        val maxMins = history.maxOf { it.totalUsedSeconds / 60 }.coerceAtLeast(limitMins)
                        history.forEach { item ->
                            val mins = item.totalUsedSeconds / 60
                            val fraction = (mins.toFloat() / maxMins).coerceIn(0.04f, 1f)
                            val barColor = when {
                                mins >= limitMins -> MaterialTheme.colorScheme.error
                                mins >= limitMins * 0.75 -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.primary
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    "${mins}m",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = barColor
                                )
                                Spacer(Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.55f)
                                        .fillMaxHeight(fraction)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(barColor)
                                )
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    item.date.takeLast(5), // MM-DD
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── Per-app breakdown over 7 days ────────────────────────────────
        if (usageRows.isNotEmpty()) {
            val palette = listOf(
                Color(0xFFE1306C), Color(0xFFFFCA28), Color(0xFFFF1744),
                Color(0xFF42A5F5), Color(0xFF66BB6A), Color(0xFFAB47BC)
            )
            val perApp = usageRows.groupBy { it.packageName }
                .mapValues { (_, rows) -> rows.sumOf { it.usedSeconds } }
            val grandTotal = perApp.values.sum().coerceAtLeast(1)
            val labels = apps.associate { it.packageName to it.label }

            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("7-Day App Split", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    perApp.entries.sortedByDescending { it.value }.forEachIndexed { i, (pkg, secs) ->
                        AppSplitRow(labels[pkg] ?: pkg, secs, grandTotal, palette[i % palette.size])
                    }
                }
            }
        }

        // ── Intention breakdown ──────────────────────────────────────────
        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Why You Opened the Apps", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Logged across ${sessionLogs.size} sessions in the last 7 days",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )

                val totalSessions = sessionLogs.size.coerceAtLeast(1)
                val counts = sessionLogs.groupingBy { it.declaredIntent }.eachCount()

                val intentions = listOf(
                    Triple("Reply to a message", "💬", Color(0xFF4CAF50)),
                    Triple("Search specific tutorial/info", "🔍", Color(0xFF2196F3)),
                    Triple("Quick check", "⚡", Color(0xFFFF9800)),
                    Triple("Just scrolling", "😶", Color(0xFFF44336))
                )

                intentions.forEach { (label, emoji, color) ->
                    val count = counts[label] ?: 0
                    val pct = (count.toFloat() / totalSessions * 100).roundToInt()
                    IntentionRow(emoji, label, pct, count, color)
                }
            }
        }

        // ── Friction stats ───────────────────────────────────────────────
        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Friction Stats", fontSize = 15.sp, fontWeight = FontWeight.Bold)

                val avgDuration = if (sessionLogs.isNotEmpty())
                    sessionLogs.map { it.durationSeconds }.average().roundToInt()
                else 0

                StatRow("Total sessions (7 days)", "${sessionLogs.size}")
                StatRow("Avg session duration", "${avgDuration}s")

                val scrollingSessions = sessionLogs.count { it.declaredIntent == "Just scrolling" }
                val scrollPct = if (sessionLogs.isNotEmpty())
                    (scrollingSessions.toFloat() / sessionLogs.size * 100).roundToInt()
                else 0

                StatRow("\"Just scrolling\" sessions", "$scrollPct% ($scrollingSessions)")

                if (scrollPct >= 50) {
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            "🚨 Over half your sessions are mindless scrolling. Might be time to cut down.",
                            modifier = Modifier.padding(10.dp),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun AppSplitRow(name: String, seconds: Int, grandTotal: Int, color: Color) {
    val pct = (seconds.toFloat() / grandTotal * 100).roundToInt()
    val mins = seconds / 60
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(name, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(
                "${mins}m  ·  $pct%",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
        LinearProgressIndicator(
            progress = { pct / 100f },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.18f)
        )
    }
}

@Composable
private fun IntentionRow(emoji: String, label: String, pct: Int, count: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Text(emoji, fontSize = 16.sp)
                Spacer(Modifier.width(6.dp))
                Text(
                    label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
            Text(
                "$pct%  ($count)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
        LinearProgressIndicator(
            progress = { pct / 100f },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.18f)
        )
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}

private data class DayUsage(val date: String, val totalUsedSeconds: Int)
