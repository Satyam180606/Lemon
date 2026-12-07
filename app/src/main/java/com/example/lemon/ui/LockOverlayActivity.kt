package com.example.lemon.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lemon.data.local.entity.AppConfigEntity
import com.example.lemon.data.repository.FocusRepository
import com.example.lemon.ui.theme.LemonTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Calendar

class LockOverlayActivity : ComponentActivity() {

    private lateinit var repository: FocusRepository

    companion object {
        const val EXTRA_REASON = "extra_reason"
        const val REASON_QUOTA_EXHAUSTED = "QUOTA_EXHAUSTED"
        const val REASON_WIND_DOWN = "WIND_DOWN"
        const val REASON_COOLING_OFF = "COOLING_OFF"

        fun launch(context: Context, reason: String) {
            context.startActivity(
                Intent(context, LockOverlayActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    putExtra(EXTRA_REASON, reason)
                }
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = FocusRepository(this)
        val reason = intent.getStringExtra(EXTRA_REASON) ?: REASON_QUOTA_EXHAUSTED

        setContent {
            var config by remember { mutableStateOf(AppConfigEntity()) }
            LaunchedEffect(Unit) {
                config = withContext(Dispatchers.IO) { repository.getAppConfigDirect() }
            }

            LemonTheme {
                BackHandler { goHomeAndFinish() }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    LockScreen(
                        reason = reason,
                        config = config,
                        onGoHome = ::goHomeAndFinish
                    )
                }
            }
        }
    }

    private fun goHomeAndFinish() {
        startActivity(
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        )
        finish()
    }
}

@Composable
fun LockScreen(
    reason: String,
    config: AppConfigEntity = AppConfigEntity(),
    onGoHome: () -> Unit
) {
    var countdownText by remember { mutableStateOf("") }

    LaunchedEffect(reason, config.coolingOffEndTime, config.windDownEndTime) {
        while (true) {
            val nowMs = System.currentTimeMillis()
            val targetMs = when (reason) {
                LockOverlayActivity.REASON_COOLING_OFF -> config.coolingOffEndTime
                LockOverlayActivity.REASON_WIND_DOWN -> nextTimeMillis(config.windDownEndTime)
                else -> nextMidnightMillis()
            }

            val diffMs = (targetMs - nowMs).coerceAtLeast(0L)
            val h = diffMs / 3_600_000
            val m = (diffMs % 3_600_000) / 60_000
            val s = (diffMs % 60_000) / 1_000

            countdownText = if (reason == LockOverlayActivity.REASON_COOLING_OFF && diffMs == 0L) {
                "Applying…"
            } else {
                "%02dh %02dm %02ds".format(h, m, s)
            }
            delay(1000L)
        }
    }

    val limitMins = config.dailyLimitSeconds / 60
    val content = when (reason) {
        LockOverlayActivity.REASON_WIND_DOWN -> LockOverlayContent(
            emoji = "🌙",
            title = "Wind-Down Mode",
            description = "Scheduled overnight lockdown (${config.windDownStartTime} – ${config.windDownEndTime}). Put the phone down.",
            resetLabel = "Unlocks at ${config.windDownEndTime}"
        )
        LockOverlayActivity.REASON_COOLING_OFF -> LockOverlayContent(
            emoji = "⏳",
            title = "Cooling-Off Active",
            description = "A ${config.coolingOffMinutes}-minute delay is enforced for any rules change. Sit with it.",
            resetLabel = "Change applies in"
        )
        else -> LockOverlayContent(
            emoji = "🔒",
            title = "Daily Limit Hit",
            description = "You've used your $limitMins-minute shared budget across Instagram, Snapchat, and YouTube.",
            resetLabel = "Resets at midnight in"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(16.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
            ) {
                Text(text = content.emoji, fontSize = 42.sp)
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = content.title,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onErrorContainer,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = content.description,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )

            Spacer(Modifier.height(32.dp))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = content.resetLabel,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = countdownText,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Button(
            onClick = onGoHome,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                text = "Return to Home Screen",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onError
            )
        }
    }
}

private fun nextTimeMillis(hhMm: String): Long {
    val parts = hhMm.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: 7
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val now = Calendar.getInstance()
    return Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (!after(now)) add(Calendar.DAY_OF_YEAR, 1)
    }.timeInMillis
}

private fun nextMidnightMillis(): Long =
    Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

private data class LockOverlayContent(
    val emoji: String,
    val title: String,
    val description: String,
    val resetLabel: String
)
