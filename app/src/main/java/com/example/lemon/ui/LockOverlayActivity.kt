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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Calendar

class LockOverlayActivity : ComponentActivity() {

    companion object {
        const val EXTRA_REASON = "extra_reason"
        const val REASON_QUOTA_EXHAUSTED = "QUOTA_EXHAUSTED"
        const val REASON_WIND_DOWN = "WIND_DOWN"
        const val REASON_COOLING_OFF = "COOLING_OFF"

        fun launch(context: Context, reason: String) {
            val intent = Intent(context, LockOverlayActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                putExtra(EXTRA_REASON, reason)
            }
            context.startActivity(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val reason = intent.getStringExtra(EXTRA_REASON) ?: REASON_QUOTA_EXHAUSTED

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    LockScreen(
                        reason = reason,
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
fun LockScreen(
    reason: String,
    onGoHome: () -> Unit
) {
    var countdownText by remember { mutableStateOf("") }

    LaunchedEffect(reason) {
        while (true) {
            val now = Calendar.getInstance()
            if (reason == LockOverlayActivity.REASON_WIND_DOWN) {
                // Calculate time until 07:00 AM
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
                // Calculate time until Midnight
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
        LockOverlayActivity.REASON_WIND_DOWN -> "Wind-Down Mode Active"
        LockOverlayActivity.REASON_COOLING_OFF -> "Anti-Bypass Warning"
        else -> "Daily Limit Exhausted"
    }

    val description = when (reason) {
        LockOverlayActivity.REASON_WIND_DOWN -> "Scheduled overnight lockdown (22:30 - 07:00). Time to rest and disconnect."
        LockOverlayActivity.REASON_COOLING_OFF -> "A 15-minute Cooling-Off Delay is currently active for rules or settings changes."
        else -> "You have consumed your 30-minute daily social media budget across Instagram, Snapchat, and YouTube."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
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
                    .background(MaterialTheme.colorScheme.error)
            ) {
                Text(
                    text = "🔒",
                    fontSize = 44.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = title,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = description,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Access Restored In",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = countdownText,
                        fontSize = 22.sp,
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
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "Return to Home Screen",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onError
            )
        }
    }
}
