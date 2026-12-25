package com.nothing.guard.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nothing.guard.SecurityPreferences
import com.nothing.guard.ui.components.RoundedCardContainer

import androidx.compose.material.icons.filled.BugReport

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntruderSettingsScreen(
    onNavigateToDebugLogs: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var captureMode by remember { mutableStateOf(SecurityPreferences.getIntruderCaptureMode(context)) }
    var videoDuration by remember { mutableIntStateOf(SecurityPreferences.getIntruderVideoDuration(context)) }

    Scaffold(
        topBar = {
            SettingsCollapsingTopBar(
                "Intruder Selfie Settings", onBack, scrollBehavior,
                actions = {
                    if (onNavigateToDebugLogs != null) {
                        IconButton(onClick = onNavigateToDebugLogs) {
                            Icon(Icons.Default.BugReport, contentDescription = "Diagnostic Logs")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            RoundedCardContainer {
                SettingsSwitchItem(
                    title = "Capture Mode",
                    subtitle = if (captureMode == "VIDEO") "Record a short video" else "Take a silent photo",
                    icon = if (captureMode == "VIDEO") Icons.Default.Videocam else Icons.Default.CameraAlt,
                    isChecked = captureMode == "VIDEO",
                    onCheckedChange = { isVideo ->
                        val newMode = if (isVideo) "VIDEO" else "PHOTO"
                        SecurityPreferences.setIntruderCaptureMode(context, newMode)
                        captureMode = newMode
                        com.nothing.guard.utils.DebugLogger.log(context, "IntruderSettings", "Intruder capture mode changed to: $newMode", force = true)
                    }
                )

                if (captureMode == "VIDEO") {
                    HorizontalDivider(color = MaterialTheme.colorScheme.background)
                    
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Video Duration: ${videoDuration}s",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Slider(
                            value = videoDuration.toFloat(),
                            onValueChange = { 
                                videoDuration = it.toInt()
                                SecurityPreferences.setIntruderVideoDuration(context, videoDuration)
                                com.nothing.guard.utils.DebugLogger.log(context, "IntruderSettings", "Intruder video duration set to: ${videoDuration}s", force = true)
                            },
                            valueRange = 3f..10f,
                            steps = 6,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Intruder Selfie Diagnostics Section
            RoundedCardContainer {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = "Intruder Selfie Diagnostics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Verify front camera access, failed password attempts receiver status, and background capture policies.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val hasCameraPerm = context.checkSelfPermission(android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                val devicePolicyManager = context.getSystemService(android.app.admin.DevicePolicyManager::class.java)
                                val adminComponent = android.content.ComponentName(context, com.nothing.guard.LockScreenAdminReceiver::class.java)
                                val hasAdmin = devicePolicyManager != null && devicePolicyManager.isAdminActive(adminComponent)

                                com.nothing.guard.utils.DebugLogger.log(
                                    context,
                                    "IntruderDiagnostics",
                                    "Camera Permission: $hasCameraPerm | DeviceAdmin Active: $hasAdmin | Mode: $captureMode (${videoDuration}s)"
                                )
                                android.widget.Toast.makeText(context, "Intruder diagnostic logged! (Camera: $hasCameraPerm, Admin: $hasAdmin)", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test Camera", style = MaterialTheme.typography.bodySmall)
                        }

                        if (onNavigateToDebugLogs != null) {
                            Button(
                                onClick = onNavigateToDebugLogs,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("View Logs", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
