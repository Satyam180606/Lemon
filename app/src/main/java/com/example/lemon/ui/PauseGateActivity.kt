package com.example.lemon.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lemon.data.repository.FocusRepository
import com.example.lemon.service.ActiveSessionManager
import com.example.lemon.ui.theme.LemonTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The "why are you opening this?" screen. Shown every time a monitored app is opened,
 * for [com.example.lemon.data.local.entity.AppConfigEntity.pauseGateDurationSeconds]
 * seconds (5 by default) before the user can continue.
 */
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
        val targetPkg = intent.getStringExtra(EXTRA_TARGET_PKG) ?: run {
            finish()
            return
        }

        setContent {
            var durationSeconds by remember { mutableIntStateOf(5) }
            var appLabel by remember { mutableStateOf(targetPkg.substringAfterLast('.')) }
            var remainingSeconds by remember { mutableStateOf<Int?>(null) }

            LaunchedEffect(Unit) {
                val loaded = withContext(Dispatchers.IO) {
                    val config = repository.getAppConfigDirect()
                    val app = repository.getMonitoredApp(targetPkg)
                    val used = repository.getTodayUsedSeconds(targetPkg)
                    Triple(
                        config.pauseGateDurationSeconds.coerceAtLeast(1),
                        app?.label,
                        app?.let { (it.dailyLimitSeconds - used).coerceAtLeast(0) }
                    )
                }
                durationSeconds = loaded.first
                loaded.second?.let { appLabel = it }
                remainingSeconds = loaded.third
            }

            LemonTheme {
                // Back must not reveal the app sitting behind the gate.
                BackHandler { goHomeAndFinish() }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PauseGateScreen(
                        targetPkg = targetPkg,
                        appName = appLabel,
                        remainingSeconds = remainingSeconds,
                        durationSeconds = durationSeconds,
                        onCancel = ::goHomeAndFinish,
                        onProceed = { selectedIntent ->
                            val startTime = System.currentTimeMillis()

                            // Open the session synchronously BEFORE launching the app so the
                            // very first event from the app is already allowed through.
                            ActiveSessionManager.beginSession(targetPkg)

                            packageManager.getLaunchIntentForPackage(targetPkg)?.let {
                                startActivity(it)
                            }
                            finish()

                            CoroutineScope(Dispatchers.IO).launch {
                                val dbId = repository.openSession(
                                    packageName = targetPkg,
                                    startTime = startTime,
                                    declaredIntent = selectedIntent
                                )
                                // If the user already left, close the row right away.
                                if (!ActiveSessionManager.attachDbId(targetPkg, dbId)) {
                                    repository.finaliseSession(dbId, System.currentTimeMillis())
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        ActiveSessionManager.gateVisible = true
    }

    override fun onStop() {
        ActiveSessionManager.gateVisible = false
        super.onStop()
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
fun PauseGateScreen(
    targetPkg: String,
    appName: String,
    remainingSeconds: Int?,
    durationSeconds: Int,
    onCancel: () -> Unit,
    onProceed: (String) -> Unit
) {
    var timerSeconds by remember(durationSeconds) { mutableIntStateOf(durationSeconds) }
    var selectedChip by remember { mutableStateOf<String?>(null) }

    val appEmoji = when (targetPkg) {
        "com.instagram.android" -> "📸"
        "com.snapchat.android" -> "👻"
        "com.google.android.youtube" -> "▶️"
        else -> "📱"
    }

    val intentionOptions = listOf(
        "Reply to a message" to "💬",
        "Search specific tutorial/info" to "🔍",
        "Quick check" to "⚡",
        "Just scrolling" to "😶"
    )

    LaunchedEffect(durationSeconds) {
        while (timerSeconds > 0) {
            delay(1000L)
            timerSeconds--
        }
    }

    val canProceed = timerSeconds == 0 && selectedChip != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(8.dp))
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
            remainingSeconds?.let {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "%d:%02d left today".format(it / 60, it % 60),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            Spacer(Modifier.height(24.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(
                        if (timerSeconds > 0) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.secondaryContainer
                    )
            ) {
                Text(
                    text = if (timerSeconds > 0) "${timerSeconds}s" else "✓",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (timerSeconds > 0) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = if (timerSeconds > 0) "Take a breath…" else "Now pick your intention",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
            )

            Spacer(Modifier.height(20.dp))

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
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { selectedChip = option }
                            .padding(vertical = 14.dp, horizontal = 18.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = emoji, fontSize = 18.sp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = option,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier.padding(top = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { selectedChip?.let { onProceed(it) } },
                enabled = canProceed,
                modifier = Modifier.fillMaxWidth().height(52.dp),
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
                modifier = Modifier.fillMaxWidth().height(52.dp),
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
