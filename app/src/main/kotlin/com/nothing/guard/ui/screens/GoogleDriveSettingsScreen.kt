package com.nothing.guard.ui.screens

import com.nothing.guard.R

import com.nothing.guard.ui.theme.SettingsTypography

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import com.nothing.guard.ui.components.RoundedCardContainer
import com.nothing.guard.utils.GoogleDriveSyncManager
import com.nothing.guard.utils.SettingsBackupManager
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleDriveSettingsScreen(
    onConnectAccount: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var isConnected by remember { mutableStateOf(GoogleDriveSyncManager.isUserSignedIn(context)) }
    var accountEmail by remember { mutableStateOf(GoogleDriveSyncManager.getSignedInAccountEmail(context)) }
    var backups by remember { mutableStateOf(emptyList<GoogleDriveSyncManager.SettingsBackupFile>()) }
    var isBusy by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var restoreResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var backupResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var passwordErrorMessage by remember { mutableStateOf<String?>(null) }
    var showPasswordSetup by remember { mutableStateOf(false) }
    var setupPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var pendingBackupBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingBackupName by remember { mutableStateOf("") }
    var restorePassword by remember { mutableStateOf("") }
    var showRestorePassword by remember { mutableStateOf(false) }
    var previewPayload by remember { mutableStateOf<JSONObject?>(null) }
    var previewName by remember { mutableStateOf("") }
    var includeProtection by remember { mutableStateOf(true) }
    var includeSafeZones by remember { mutableStateOf(true) }
    var pendingRestoreAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val refreshState: () -> Unit = {
        isConnected = GoogleDriveSyncManager.isUserSignedIn(context)
        accountEmail = GoogleDriveSyncManager.getSignedInAccountEmail(context)
    }
    val refreshBackups: () -> Unit = {
        if (GoogleDriveSyncManager.isUserSignedIn(context)) {
            scope.launch {
                isBusy = true
                backups = GoogleDriveSyncManager.listSettingsBackups(context)
                isBusy = false
            }
        } else backups = emptyList()
    }

    val legacyCredentialLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) pendingRestoreAction?.invoke()
        else statusMessage = "Restore authentication was cancelled. No settings were changed."
        pendingRestoreAction = null
    }

    fun authenticateRestore(action: () -> Unit) {
        val keyguard = context.getSystemService(KeyguardManager::class.java)
        if (keyguard?.isDeviceSecure != true) {
            statusMessage = "Set a secure phone PIN, password or pattern before restoring settings."
            return
        }
        val activity = context as? FragmentActivity
        if (activity == null) {
            statusMessage = "Device authentication is unavailable on this screen."
            return
        }
        pendingRestoreAction = action
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle("Confirm Settings Restore")
                .setSubtitle("Authenticate with your phone security PIN or biometric.")
                .setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
                .build()
            val prompt = BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        super.onAuthenticationSucceeded(result)
                        pendingRestoreAction?.invoke()
                        pendingRestoreAction = null
                    }
                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        super.onAuthenticationError(errorCode, errString)
                        statusMessage = "Restore authentication cancelled or failed. No settings were changed."
                        pendingRestoreAction = null
                    }
                }
            )
            prompt.authenticate(promptInfo)
        } else {
            @Suppress("DEPRECATION")
            val intent = keyguard.createConfirmDeviceCredentialIntent(
                "Confirm Settings Restore",
                "Enter your phone PIN, password or pattern to continue."
            )
            if (intent != null) legacyCredentialLauncher.launch(intent)
            else {
                pendingRestoreAction = null
                statusMessage = "Unable to open phone security verification."
            }
        }
    }

    fun applySelectedRestore() {
        val payload = previewPayload ?: return
        if (!includeProtection && !includeSafeZones) {
            statusMessage = "Select at least one settings category to restore."
            return
        }
        isBusy = true
        try {
            val rollback = SettingsBackupManager.captureCurrentSettings(context)
            try {
                SettingsBackupManager.applyDecryptedSettings(
                    context,
                    payload,
                    includeProtection = includeProtection,
                    includeSafeZones = includeSafeZones
                )
                val successMessage = "Your selected settings were restored successfully. Reopen affected settings screens if their displayed values have not refreshed. Safe Zone monitoring will re-evaluate the current device state."
                statusMessage = successMessage
                restoreResult = true to successMessage
                previewPayload = null
                refreshBackups()
            } catch (restoreError: Exception) {
                val rollbackResult = runCatching {
                    SettingsBackupManager.applyDecryptedSettings(
                        context,
                        rollback,
                        includeProtection = includeProtection,
                        includeSafeZones = includeSafeZones
                    )
                }
                val failureMessage = if (rollbackResult.isSuccess) {
                    "Restore failed. Your previous settings were reinstated. ${restoreError.message ?: "Please try again with another backup."}"
                } else {
                    "Restore failed, and automatic rollback also failed. Please review your settings before relying on protection features. Restart Nothing Guard and check Protection Settings and Safe Zone."
                }
                statusMessage = failureMessage
                restoreResult = false to failureMessage
                if (rollbackResult.isFailure) {
                    restoreError.addSuppressed(rollbackResult.exceptionOrNull()!!)
                }
            }
        } catch (e: Exception) {
            val failureMessage = "Restore could not start or complete. No restore was applied. ${e.message ?: "Please try again."}"
            statusMessage = failureMessage
            restoreResult = false to failureMessage
        } finally {
            isBusy = false
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshState()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(isConnected) { if (isConnected) refreshBackups() }
    LaunchedEffect(passwordErrorMessage) {
        if (passwordErrorMessage != null) {
            delay(3_000)
            passwordErrorMessage = null
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(topBar = { SettingsCollapsingTopBar("Backup & Restore", onBack, scrollBehavior) }, containerColor = MaterialTheme.colorScheme.background) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .padding(16.dp)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            RoundedCardContainer {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (isConnected) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = if (isConnected) Color(0xFF10B981) else Color(0xFFEF4444),
                                modifier = Modifier.size(40.dp).padding(end = 12.dp)
                            )
                            Column {
                                Text(
                                    text = if (isConnected) "Google Account Connected" else "Account Not Connected",
                                    style = SettingsTypography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isConnected) accountEmail ?: "Connected" else "Sign in to enable cloud backup",
                                    style = SettingsTypography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (isConnected) Color(0xFF10B981).copy(alpha = 0.15f) else Color(0xFFEF4444).copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = if (isConnected) "ACTIVE" else "OFFLINE",
                                style = SettingsTypography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isConnected) Color(0xFF10B981) else Color(0xFFEF4444),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    HorizontalDivider()
                    if (isConnected) {
                        OutlinedButton(
                            onClick = { GoogleDriveSyncManager.signOut(context) { refreshState(); backups = emptyList() } },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Disconnect") }
                    } else {
                        Button(onClick = onConnectAccount, modifier = Modifier.fillMaxWidth()) {
                            Text("Connect Google Drive Account")
                        }
                    }
                }
            }

            RoundedCardContainer {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.ng_ic_encryption_backup),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp).padding(end = 2.dp)
                        )
                        Text("Encryption & Backup", style = SettingsTypography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        if (SettingsBackupManager.hasRecoveryPassword(context))
                            "Recovery password is configured. It is reused for future backups until you change it. Keep it safe for restoring on another phone."
                        else "Set a recovery password before creating your first Encryption & Backup archive. Use at least 12 characters and keep it somewhere safe.",
                        style = SettingsTypography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { setupPassword = ""; confirmPassword = ""; showPasswordSetup = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (SettingsBackupManager.hasRecoveryPassword(context)) "Change Recovery Password" else "Set Recovery Password") }
                    Button(
                        onClick = {
                            if (!isConnected) statusMessage = "Connect Google Drive before creating a backup."
                            else if (!SettingsBackupManager.hasRecoveryPassword(context)) statusMessage = "Set your recovery password first."
                            else scope.launch {
                                isBusy = true
                                try {
                                    val bytes = SettingsBackupManager.createEncryptedBackup(context)
                                    val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
                                    val fileName = "NothingGuard-Settings-$stamp.ngbackup"
                                    val uploaded = GoogleDriveSyncManager.uploadSettingsBackup(context, bytes, fileName)
                                    if (uploaded) {
                                        backupResult = true to "Your Encryption & Backup archive was created and uploaded to Google Drive successfully."
                                        refreshBackups()
                                    } else {
                                        backupResult = false to "The backup could not be uploaded. Check your Google Drive connection and try again. No successful cloud backup was confirmed."
                                    }
                                } catch (e: Exception) {
                                    backupResult = false to (e.message ?: "The Encryption & Backup archive could not be created. Please try again.")
                                } finally { isBusy = false }
                            }
                        },
                        enabled = isConnected && !isBusy && SettingsBackupManager.hasRecoveryPassword(context),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Back Up Security Settings") }
                    OutlinedButton(
                        onClick = { refreshBackups() },
                        enabled = isConnected && !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Refresh Backup List") }
                }
            }

            RoundedCardContainer {
                var availableBackupsExpanded by remember { mutableStateOf(false) }
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { availableBackupsExpanded = !availableBackupsExpanded },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ng_ic_archive_restore),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Available Backups",
                            style = SettingsTypography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            " (${backups.size})",
                            style = SettingsTypography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (backups.isEmpty()) Color(0xFFFF5252) else Color(0xFF4CAF50)
                        )
                        Spacer(Modifier.weight(1f))
                        Icon(
                            imageVector = if (availableBackupsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (availableBackupsExpanded) "Collapse available backups" else "Expand available backups"
                        )
                    }
                    if (availableBackupsExpanded) {
                        Text(
                            "All backups are retained until you manually delete them. Backups are stored in NothingGuard / SettingsBackups and are separate from evidence photos and videos.",
                            style = SettingsTypography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!isConnected) Text("Connect Google Drive to view backups.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        else if (isBusy && backups.isEmpty()) CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                        else if (backups.isEmpty()) Text("No settings backups found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        backups.forEach { backup ->
                            HorizontalDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(backup.name, fontWeight = FontWeight.SemiBold)
                                Text(
                                    listOfNotNull(backup.createdTime, backup.sizeBytes?.let { "${it / 1024} KB" }).joinToString(" • "),
                                    style = SettingsTypography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            isBusy = true
                                            try {
                                                val bytes = GoogleDriveSyncManager.downloadSettingsBackup(context, backup.id)
                                                if (bytes == null) statusMessage = "Could not download ${backup.name}."
                                                else {
                                                    pendingBackupBytes = bytes
                                                    pendingBackupName = backup.name
                                                    restorePassword = ""
                                                    showRestorePassword = true
                                                }
                                            } finally { isBusy = false }
                                        }
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Review & Restore") }
                            }
                        }
                    }
                }
            }

            RoundedCardContainer {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                        Text("Cloud Folder: NothingGuard", style = SettingsTypography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Intruder photos (.jpg) and videos (.mp4) continue to use the existing NothingGuard evidence folder. Settings backups use its SettingsBackups subfolder. The evidence upload flow is unchanged.",
                        style = SettingsTypography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            RoundedCardContainer {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                        Text("Privacy & Access Scope", style = SettingsTypography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Nothing Guard uses the restricted Drive file scope. Settings backup contents are encrypted with AES-256-GCM. The recovery password is not uploaded or stored in plaintext.",
                        style = SettingsTypography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            statusMessage?.let { message ->
                Text(message, style = SettingsTypography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (isBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }

    backupResult?.let { result ->
        AlertDialog(
            onDismissRequest = { backupResult = null },
            title = { Text(if (result.first) "Backup Successful" else "Backup Failed") },
            text = { Text(result.second) },
            confirmButton = {
                TextButton(onClick = { backupResult = null }) { Text("OK") }
            },
            icon = {
                Icon(
                    imageVector = if (result.first) Icons.Default.CloudDone else Icons.Default.CloudOff,
                    contentDescription = null,
                    tint = if (result.first) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
        )
    }

    restoreResult?.let { result ->
        AlertDialog(
            onDismissRequest = { restoreResult = null },
            title = { Text(if (result.first) "Restore Successful" else "Restore Failed") },
            text = { Text(result.second) },
            confirmButton = {
                TextButton(onClick = { restoreResult = null }) { Text("OK") }
            },
            icon = {
                Icon(
                    imageVector = if (result.first) Icons.Default.CloudDone else Icons.Default.CloudOff,
                    contentDescription = null,
                    tint = if (result.first) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
        )
    }

    if (showPasswordSetup) {
        AlertDialog(
            onDismissRequest = { showPasswordSetup = false },
            title = { Text("Recovery Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Set a password of at least 12 characters. It will be reused for future backups until changed. It is required to restore backups on a replacement phone. Changing it applies to new backups only; older backups still require the previous password.")
                    OutlinedTextField(setupPassword, { setupPassword = it }, label = { Text("New recovery password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    OutlinedTextField(confirmPassword, { confirmPassword = it }, label = { Text("Confirm recovery password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (setupPassword.length < 12) statusMessage = "Recovery password must contain at least 12 characters."
                    else if (setupPassword != confirmPassword) statusMessage = "The passwords do not match."
                    else {
                        runCatching { SettingsBackupManager.setRecoveryPassword(context, setupPassword.toCharArray()) }
                            .onSuccess { statusMessage = "Recovery password saved securely on this device." }
                            .onFailure { statusMessage = it.message ?: "Could not save recovery password." }
                        showPasswordSetup = false
                        setupPassword = ""
                        confirmPassword = ""
                    }
                }) { Text("Save Password") }
            },
            dismissButton = { TextButton(onClick = { showPasswordSetup = false }) { Text("Cancel") } }
        )
    }

    if (showRestorePassword) {
        AlertDialog(
            onDismissRequest = { showRestorePassword = false; pendingBackupBytes = null },
            title = { Text("Unlock Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter the recovery password used when this backup was created.")
                    passwordErrorMessage?.let { message ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CloudOff, contentDescription = null)
                                Text(message, style = SettingsTypography.bodySmall)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = restorePassword,
                        onValueChange = { restorePassword = it },
                        label = { Text("Recovery password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val bytes = pendingBackupBytes
                    if (bytes == null) statusMessage = "Backup data is unavailable. Download it again."
                    else {
                        runCatching { SettingsBackupManager.decryptBackup(bytes, restorePassword.toCharArray()) }
                            .onSuccess { payload ->
                                previewPayload = payload
                                previewName = pendingBackupName
                                includeProtection = payload.optJSONObject("protection")?.length()?.let { it > 0 } ?: false
                                includeSafeZones = payload.optJSONObject("safeZones")?.length()?.let { it > 0 } ?: false
                                showRestorePassword = false
                            }
                            .onFailure {
                                passwordErrorMessage = "Incorrect recovery password or damaged backup. Please check and try again."
                            }
                    }
                    restorePassword = ""
                }) { Text("Unlock & Preview") }
            },
            dismissButton = { TextButton(onClick = { showRestorePassword = false; pendingBackupBytes = null }) { Text("Cancel") } }
        )
    }

    previewPayload?.let { payload ->
        AlertDialog(
            onDismissRequest = { previewPayload = null },
            title = { Text("Restore Preview") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(previewName, fontWeight = FontWeight.SemiBold)
                    Text("Choose which settings categories to restore. Existing settings in selected categories will be replaced.")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeProtection, onCheckedChange = { includeProtection = it })
                        Column {
                            Text("Protection settings", fontWeight = FontWeight.Medium)
                            Text("${payload.optJSONObject("protection")?.length() ?: 0} saved values", style = SettingsTypography.bodySmall)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeSafeZones, onCheckedChange = { includeSafeZones = it })
                        Column {
                            Text("Safe Zone & automation rules", fontWeight = FontWeight.Medium)
                            Text("${payload.optJSONObject("safeZones")?.length() ?: 0} saved values", style = SettingsTypography.bodySmall)
                        }
                    }
                    Text("Android permissions, SIM subscription IDs, Google sign-in, active alerts and live geofence state are not restored.", style = SettingsTypography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Your phone PIN, password, pattern or biometric will be required before applying the restore.", style = SettingsTypography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val action = { applySelectedRestore() }
                    authenticateRestore(action)
                }, enabled = !isBusy) { Text("Authenticate & Restore") }
            },
            dismissButton = { TextButton(onClick = { previewPayload = null }) { Text("Cancel") } }
        )
    }
}
