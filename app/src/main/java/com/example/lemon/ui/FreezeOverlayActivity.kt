package com.example.lemon.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lemon.data.repository.FocusRepository
import kotlinx.coroutines.delay
import java.util.Calendar

class FreezeOverlayActivity : ComponentActivity() {

    private lateinit var repository: FocusRepository

    companion object {
        const val EXTRA_REASON = "extra_reason"
        const val REASON_QUOTA_EXHAUSTED = "QUOTA_EXHAUSTED"
        const val REASON_WIND_DOWN = "WIND_DOWN"
        const val REASON_COOLING_OFF = "COOLING_OFF"

        fun launch(context: Context, reason: String) {
            val intent = Intent(context, FreezeOverlayActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                putExtra(EXTRA_REASON, reason)
            }
            context.startActivity(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = FocusRepository(this)
        val reason = intent.getStringExtra(EXTRA_REASON) ?: REASON_QUOTA_EXHAUSTED

        setContent {
            val config by repository.getAppConfigFlow().collectAsState(initial = com.example.lemon.data.local.entity.AppConfigEntity())
            val freezeSeconds = config.freezeGateDurationSeconds.coerceAtLeast(1)

            MaterialTheme(colorScheme = darkColorScheme(background = Color.Black, surface = Color(0xFF121212))) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Black
                ) {
                    FreezeScreen(
                        reason = reason,
                        freezeHoldSeconds = freezeSeconds,
                        onGoHome = {
                            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                                addCategory(Intent.CATEGORY_HOME)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            startActivity(homeIntent)
                            finish()
                        }
                    )
                }
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }
}

@Composable
fun FreezeScreen(
    reason: String,
    freezeHoldSeconds: Int,
    onGoHome: () -> Unit
) {
    var countdownText by remember { mutableStateOf("") }
    var holdTimerSeconds by remember(freezeHoldSeconds) { mutableStateOf(freezeHoldSeconds) }

    LaunchedEffect(freezeHoldSeconds) {
        while (holdTimerSeconds > 0) {
            delay(1000L)
            holdTimerSeconds--
        }
    }

    LaunchedEffect(reason) {
        while (true) {
            val now = Calendar.getInstance()
            if (reason == FreezeOverlayActivity.REASON_WIND_DOWN) {
                val target7Am = Calendar.getInstance().apply {
                    if (get(Calendar.HOUR_OF_DAY) >= 7) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                    set(Calendar.HOUR_OF_DAY, 7)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                }
                val diffMs = (target7Am.timeInMillis - now.timeInMillis).coerceAtLeast(0)
                val hours = diffMs / (1000 * 60 * 60)
                val mins = (diffMs % (1000 * 60 * 60)) / (1000 * 60)
                val secs = (diffMs % (1000 * 60)) / 1000
                countdownText = "%02dh %02dm %02ds until 07:00 AM".format(hours, mins, secs)
            } else {
                val midnight = Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                }
                val diffMs = (midnight.timeInMillis - now.timeInMillis).coerceAtLeast(0)
                val hours = diffMs / (1000 * 60 * 60)
                val mins = (diffMs % (1000 * 60 * 60)) / (1000 * 60)
                val secs = (diffMs % (1000 * 60)) / 1000
                countdownText = "%02dh %02dm %02ds until Reset".format(hours, mins, secs)
            }
            delay(1000L)
        }
    }

    val title = when (reason) {
        FreezeOverlayActivity.REASON_WIND_DOWN -> "Wind-Down Lockdown"
        FreezeOverlayActivity.REASON_COOLING_OFF -> "Anti-Bypass Protection"
        else -> "Daily Budget Exhausted"
    }

    val description = when (reason) {
        FreezeOverlayActivity.REASON_WIND_DOWN -> "Scheduled overnight wind-down (22:30 - 07:00). Time to disconnect and rest."
        FreezeOverlayActivity.REASON_COOLING_OFF -> "A 15-minute Cooling-Off Delay is currently active for settings or rule changes."
        else -> "You have used your 30-minute daily social media budget across Instagram, Snapchat, and YouTube."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF212121))
            ) {
                Text(
                    text = "🍋",
                    fontSize = 44.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = title,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = description,
                fontSize = 15.sp,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF1E1E1E),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Access Restored In",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = countdownText,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF81C784)
                    )
                }
            }
        }

        Button(
            onClick = onGoHome,
            enabled = holdTimerSeconds == 0,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF43A047),
                disabledContainerColor = Color(0xFF333333)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = if (holdTimerSeconds > 0) "Take a breath... ${holdTimerSeconds}s" else "Return to Home Screen",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (holdTimerSeconds > 0) Color.Gray else Color.White
            )
        }
    }
}
