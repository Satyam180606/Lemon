package com.example.lemon.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

/**
 * Full-screen freeze overlay shown when:
 *  - The daily quota has been exhausted (REASON_QUOTA_EXHAUSTED)
 *  - Wind-Down mode is active (REASON_WIND_DOWN)
 *  - A cooling-off period is enforced (REASON_COOLING_OFF)
 *
 * This replaces LockOverlayActivity and displays a calm dark screen with
 * a motivational message instead of abruptly crashing the target app.
 * The freeze gate itself is timed (freezeGateDurationSeconds) and then
 * lets the user tap "Go Home" — it never lets them back into the app
 * during an active lock.
 */
class FreezeOverlayActivity : ComponentActivity() {

    companion object {
        const val EXTRA_REASON = "extra_reason"
        const val EXTRA_TARGET_PKG = "extra_target_pkg"

        const val REASON_QUOTA_EXHAUSTED = "QUOTA_EXHAUSTED"
        const val REASON_WIND_DOWN = "WIND_DOWN"
        const val REASON_COOLING_OFF = "COOLING_OFF"

        fun launch(context: Context, targetPkg: String, reason: String) {
            context.startActivity(
                Intent(context, FreezeOverlayActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    putExtra(EXTRA_REASON, reason)
                    putExtra(EXTRA_TARGET_PKG, targetPkg)
                }
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val reason    = intent.getStringExtra(EXTRA_REASON) ?: REASON_QUOTA_EXHAUSTED
        val targetPkg = intent.getStringExtra(EXTRA_TARGET_PKG) ?: ""
        val repository = FocusRepository(this)

        setContent {
            var config by remember { mutableStateOf(AppConfigEntity()) }
            LaunchedEffect(Unit) {
                config = withContext(Dispatchers.IO) { repository.getAppConfigDirect() }
            }

            LemonTheme {
                FreezeScreen(
                    reason    = reason,
                    targetPkg = targetPkg,
                    config    = config,
                    onGoHome  = {
                        startActivity(
                            Intent(Intent.ACTION_MAIN).apply {
                                addCategory(Intent.CATEGORY_HOME)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                        )
                        finish()
                    }
                )
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Block hardware back during a lock — route to home instead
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
fun FreezeScreen(
    reason: String,
    targetPkg: String,
    config: AppConfigEntity,
    onGoHome: () -> Unit
) {
    // Countdown until the lock naturally ends (midnight / 07:00 / cooling-off end)
    var unlockCountdown by remember { mutableStateOf("--:--:--") }

    // Freeze gate: how long the overlay holds before "Go Home" becomes tappable.
    // This is the adjustable duration from settings (default 30s).
    var freezeSecondsLeft by remember(config.freezeGateDurationSeconds) {
        mutableIntStateOf(config.freezeGateDurationSeconds.coerceAtLeast(0))
    }

    // Count down the freeze gate
    LaunchedEffect(config.freezeGateDurationSeconds) {
        while (freezeSecondsLeft > 0) {
            delay(1000L)
            freezeSecondsLeft--
        }
    }

    // Live countdown to unlock time
    LaunchedEffect(reason, config) {
        while (true) {
            val nowMs = System.currentTimeMillis()
            val targetMs = when (reason) {
                FreezeOverlayActivity.REASON_WIND_DOWN -> {
                    Calendar.getInstance().apply {
                        if (get(Calendar.HOUR_OF_DAY) >= 7) add(Calendar.DAY_OF_YEAR, 1)
                        set(Calendar.HOUR_OF_DAY, 7)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                }
                FreezeOverlayActivity.REASON_COOLING_OFF -> config.coolingOffEndTime
                else -> Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }

            val diff = (targetMs - nowMs).coerceAtLeast(0L)
            val h = diff / 3_600_000
            val m = (diff % 3_600_000) / 60_000
            val s = (diff % 60_000) / 1_000
            unlockCountdown = "%02d:%02d:%02d".format(h, m, s)
            delay(1000L)
        }
    }

    val appLabel = when (targetPkg) {
        "com.instagram.android"      -> "Instagram"
        "com.snapchat.android"       -> "Snapchat"
        "com.google.android.youtube" -> "YouTube"
        else -> "this app"
    }

    // Dark background — feels like the app froze, not crashed
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D0D)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {

            // Big emoji
            Text(
                text = when (reason) {
                    FreezeOverlayActivity.REASON_WIND_DOWN    -> "🌙"
                    FreezeOverlayActivity.REASON_COOLING_OFF  -> "⏳"
                    else                                       -> "🍋"
                },
                fontSize = 72.sp
            )

            // Title
            Text(
                text = when (reason) {
                    FreezeOverlayActivity.REASON_WIND_DOWN   -> "Wind-Down Mode"
                    FreezeOverlayActivity.REASON_COOLING_OFF -> "Cooling-Off Active"
                    else                                      -> "$appLabel is on freeze"
                },
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            // Message
            Text(
                text = when (reason) {
                    FreezeOverlayActivity.REASON_WIND_DOWN ->
                        "It's past 22:30. Your screen time is locked until 07:00.\nPut the phone down and get some rest. 🛌"
                    FreezeOverlayActivity.REASON_COOLING_OFF ->
                        "You requested a rules change.\nSit with the urge for a few minutes — it usually passes."
                    else ->
                        "You've used your 30-minute shared budget for today.\n\nThat's it for Instagram, Snapchat, and YouTube.\nCome back tomorrow. Touch some grass. 🌿"
                },
                fontSize = 15.sp,
                color = Color.White.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                lineHeight = 23.sp
            )

            // Unlock countdown card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = when (reason) {
                            FreezeOverlayActivity.REASON_WIND_DOWN   -> "Unlocks at 07:00 in"
                            FreezeOverlayActivity.REASON_COOLING_OFF -> "Change applies in"
                            else -> "Resets at midnight in"
                        },
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.5f),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = unlockCountdown,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF66BB6A)   // lemon green
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Go Home button — only enabled after freeze gate elapses
            Button(
                onClick = onGoHome,
                enabled = freezeSecondsLeft == 0,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF43A047),
                    disabledContainerColor = Color.White.copy(alpha = 0.12f)
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = if (freezeSecondsLeft > 0)
                        "Take a breath… ${freezeSecondsLeft}s"
                    else
                        "Go Home 🏠",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (freezeSecondsLeft > 0) Color.White.copy(alpha = 0.5f) else Color.White
                )
            }
        }
    }
}
