package com.example.lemon.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.lifecycle.lifecycleScope
import com.example.lemon.data.repository.FocusRepository
import com.example.lemon.service.ActiveSessionManager
import com.example.lemon.ui.theme.LemonTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PauseGateActivity : ComponentActivity() {

    private lateinit var repository: FocusRepository

    companion object {
        const val EXTRA_TARGET_PKG = "extra_target_pkg"

        fun launch(context: Context, targetPkg: String) {
            context.startActivity(
                Intent(context, PauseGateActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    putExtra(EXTRA_TARGET_PKG, targetPkg)
                }
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = FocusRepository(this)
        val targetPkg = intent.getStringExtra(EXTRA_TARGET_PKG) ?: "com.instagram.android"

        setContent {
            var initialDurationSeconds by remember { mutableIntStateOf(10) }
            LaunchedEffect(Unit) {
                initialDurationSeconds = withContext(Dispatchers.IO) {
                    repository.getAppConfigDirect().pauseGateDurationSeconds.coerceAtLeast(1)
                }
            }

            LemonTheme {
                BackHandler { goHomeAndFinish() }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PauseGateScreen(
                        targetPkg = targetPkg,
                        initialDurationSeconds = initialDurationSeconds,
                        onCancel = ::goHomeAndFinish,
                        onProceed = { selectedIntent ->
                            val startTime = System.currentTimeMillis()
                            // Mark session active synchronously before launching the target app
                            // so AccessibilityService never bounces the user back to PauseGate.
                            ActiveSessionManager.startSession(targetPkg, selectedIntent)

                            lifecycleScope.launch {
                                val dbId = withContext(Dispatchers.IO) {
                                    repository.openSession(
                                        packageName = targetPkg,
                                        startTime = startTime,
                                        declaredIntent = selectedIntent
                                    )
                                }
                                ActiveSessionManager.attachDbRowId(targetPkg, dbId)
                                packageManager.getLaunchIntentForPackage(targetPkg)?.let {
                                    startActivity(it)
                                }
                                finish()
                            }
                        }
                    )
                }
            }
        }
    }

    private fun goHomeAndFinish() {
        ActiveSessionManager.onNonTargetForegrounded()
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
fun PauseGateScreen(
    targetPkg: String,
    initialDurationSeconds: Int = 10,
    onCancel: () -> Unit,
    onProceed: (String) -> Unit
) {
    var timerSeconds by remember(initialDurationSeconds) { mutableIntStateOf(initialDurationSeconds) }
    var selectedChip by remember { mutableStateOf<String?>(null) }
    var isLaunching by remember { mutableStateOf(false) }

    val (appName, appEmoji) = when (targetPkg) {
        "com.instagram.android" -> "Instagram" to "📸"
        "com.snapchat.android" -> "Snapchat" to "👻"
        "com.google.android.youtube" -> "YouTube" to "▶️"
        else -> "App" to "📱"
    }

    val intentionOptions = listOf(
        "Reply to a message" to "💬",
        "Search specific tutorial/info" to "🔍",
        "Quick check" to "⚡",
        "Just scrolling" to "😶"
    )

    LaunchedEffect(initialDurationSeconds) {
        while (timerSeconds > 0) {
            delay(1000L)
            timerSeconds--
        }
    }

    val canProceed = timerSeconds == 0 && selectedChip != null && !isLaunching

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(8.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Pause & Reflect ✋",
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Opening $appEmoji $appName",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
            )

            Spacer(Modifier.height(28.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(110.dp)
                    .clip(CircleShape)
                    .background(
                        if (timerSeconds > 0) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        }
                    )
            ) {
                Text(
                    text = if (timerSeconds > 0) "${timerSeconds}s" else "✓",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (timerSeconds > 0) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    }
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = if (timerSeconds > 0) "Take a breath…" else "Now pick your intention",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
            )

            Spacer(Modifier.height(24.dp))

            Text(
                text = "Why are you opening $appName?",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                intentionOptions.forEach { (option, emoji) ->
                    val isSelected = selectedChip == option
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                            .clickable { selectedChip = option }
                            .padding(vertical = 15.dp, horizontal = 18.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = emoji, fontSize = 18.sp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = option,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    val chosen = selectedChip ?: return@Button
                    isLaunching = true
                    onProceed(chosen)
                },
                enabled = canProceed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = when {
                        timerSeconds > 0 -> "Wait ${timerSeconds}s…"
                        selectedChip == null -> "Pick an intention first"
                        else -> "Continue to $appName →"
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = "Cancel / Go Home",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
