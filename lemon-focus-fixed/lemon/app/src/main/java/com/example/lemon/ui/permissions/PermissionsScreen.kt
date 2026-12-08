package com.example.lemon.ui.permissions

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PermissionsScreen(
    isAccessibilityEnabled: Boolean,
    isUsageAccessEnabled: Boolean,
    isOverlayEnabled: Boolean,
    isBatteryOptExempted: Boolean
) {
    val context = LocalContext.current
    val allGranted = isAccessibilityEnabled && isUsageAccessEnabled &&
            isOverlayEnabled && isBatteryOptExempted

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Permissions 🔐", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)

        if (allGranted) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("✅", fontSize = 20.sp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "All permissions granted. Lemon Focus is fully operational.",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        } else {
            Text(
                "Grant all permissions below so Lemon Focus can intercept and block target apps deterministically.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
            )
        }

        PermissionCard(
            emoji = "♿",
            title = "Accessibility Service",
            description = "Core engine — detects app launches and blocks short-form feeds in real time.",
            isGranted = isAccessibilityEnabled,
            onGrant = {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        )

        PermissionCard(
            emoji = "📊",
            title = "Usage Access",
            description = "Verifies which app is active in the foreground for accurate second-by-second tracking.",
            isGranted = isUsageAccessEnabled,
            onGrant = {
                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
        )

        PermissionCard(
            emoji = "🪟",
            title = "Display Over Other Apps",
            description = "Required to show the Pause Gate and Lock Overlay above Instagram, Snapchat & YouTube.",
            isGranted = isOverlayEnabled,
            onGrant = {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                )
            }
        )

        PermissionCard(
            emoji = "🔋",
            title = "Ignore Battery Optimizations",
            description = "Prevents the OS from killing the monitoring service in the background.",
            isGranted = isBatteryOptExempted,
            onGrant = {
                context.startActivity(
                    Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:${context.packageName}")
                    )
                )
            }
        )

        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun PermissionCard(
    emoji: String,
    title: String,
    description: String,
    isGranted: Boolean,
    onGrant: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(emoji, fontSize = 18.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = if (isGranted) "Granted" else "Missing",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isGranted) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error
                )
            }

            Text(
                description,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
            )

            if (!isGranted) {
                Button(
                    onClick = onGrant,
                    modifier = Modifier.align(Alignment.End),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Grant →")
                }
            }
        }
    }
}
