package com.nothing.guard

import android.Manifest
import android.app.AlertDialog
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity

internal enum class SetupAction(val label: String) {
    SIM("SIM Tamper"), POCKET("Pocket Snatch"), CHARGING("Charging Guard"),
    INTRUDER("Intruder Selfie"), SMS("Remote SMS Control"), DECOY("Decoy Power Off"),
    PHONE_ACCESS("SIM Protection"), NOTIFICATIONS("Protection notifications"),
    CAMERA_ACCESS("Intruder Selfie camera"), SMS_ACCESS("SMS commands"),
    LOCATION_ACCESS("Location tracking"), CONTACT_NAMES("Contact names in notifications")
}

/** One user-selected action at a time. Activity-result callbacks resume only that action. */
internal class FeaturePermissionFlow(
    private val activity: FragmentActivity,
    private val onChanged: () -> Unit,
    private val onReady: (SetupAction) -> Unit
) {
    private var pending: SetupAction? = null
    private var waitingPermissions = emptyList<String>()
    private var waitingSetting: String? = null
    private val history = activity.getSharedPreferences("permission_requests", 0)

    private val permissions = activity.registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        onChanged()
        val action = pending ?: return@registerForActivityResult
        if (runtimeGranted(action)) {
            waitingPermissions = emptyList()
            advance()
        } else {
            val blocked = waitingPermissions.any { !granted(it) && !activity.shouldShowRequestPermissionRationale(it) }
            if (blocked) offerSettings(action) else cancel("Permission denied. ${action.label} setup was not completed.")
        }
    }

    private val settings = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        onChanged()
        val action = pending ?: return@registerForActivityResult
        val setting = waitingSetting
        waitingSetting = null
        if (if (setting == "app") runtimeGranted(action) else settingGranted(setting)) advance()
        else cancel("Access was not enabled. ${action.label} setup was not completed.")
    }

    fun restore(state: Bundle?) {
        pending = state?.getString("setup_action")?.let { name -> SetupAction.entries.find { it.name == name } }
        waitingPermissions = state?.getStringArrayList("setup_permissions").orEmpty()
        waitingSetting = state?.getString("setup_setting")
    }

    fun save(state: Bundle) {
        state.putString("setup_action", pending?.name)
        state.putStringArrayList("setup_permissions", ArrayList(waitingPermissions))
        state.putString("setup_setting", waitingSetting)
    }

    fun start(action: SetupAction) {
        if (pending != null) return
        pending = action
        advance()
    }

    private fun granted(permission: String) = activity.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    private fun required(action: SetupAction): List<String> = buildList {
        if (action in listOf(SetupAction.SIM, SetupAction.PHONE_ACCESS)) add(Manifest.permission.READ_PHONE_STATE)
        if (Build.VERSION.SDK_INT >= 33 && action in listOf(SetupAction.SIM, SetupAction.POCKET, SetupAction.CHARGING, SetupAction.NOTIFICATIONS)) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (action in listOf(SetupAction.SMS, SetupAction.SMS_ACCESS)) {
            add(Manifest.permission.SEND_SMS)
            add(Manifest.permission.RECEIVE_SMS)
        }
        if (action in listOf(SetupAction.INTRUDER, SetupAction.CAMERA_ACCESS)) {
            add(Manifest.permission.CAMERA)
            if (Build.VERSION.SDK_INT <= 28) add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        if (action == SetupAction.LOCATION_ACCESS) {
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (action == SetupAction.CONTACT_NAMES) add(Manifest.permission.READ_CONTACTS)
    }

    private fun runtimeGranted(action: SetupAction): Boolean =
        if (action == SetupAction.LOCATION_ACCESS) required(action).any(::granted) else required(action).all(::granted)

    private fun advance() {
        val action = pending ?: return
        if (!runtimeGranted(action)) {
            val missing = required(action).filterNot(::granted)
            waitingPermissions = missing
            if (missing.any { history.getBoolean(it, false) && !activity.shouldShowRequestPermissionRationale(it) }) {
                offerSettings(action)
            } else {
                history.edit().apply { missing.forEach { putBoolean(it, true) } }.apply()
                if (missing.isNotEmpty()) {
                    permissions.launch(missing.toTypedArray())
                } else {
                    advance()
                }
            }
            return
        }
        val next = when (action) {
            SetupAction.POCKET -> "battery".takeUnless { settingGranted(it) }
            SetupAction.INTRUDER -> listOf("overlay", "admin").firstOrNull { !settingGranted(it) }
            SetupAction.DECOY -> "accessibility".takeUnless { settingGranted(it) }
            else -> null
        }
        if (next != null) {
            waitingSetting = next
            val explanation = when (next) {
                "battery" -> "Allow background battery usage to keep Pocket Snatch protection active."
                "overlay" -> "Allow display over other apps so Intruder Selfie can open the camera after a failed unlock."
                "admin" -> "Enable device admin so Intruder Selfie can detect failed unlock attempts."
                else -> "Enable Nothing Guard in Accessibility to detect the system power menu and show the decoy."
            }
            AlertDialog.Builder(activity).setTitle(action.label).setMessage(explanation)
                .setPositiveButton("Continue") { _, _ -> launchSetting(next) }
                .setNegativeButton("Cancel") { _, _ -> cancel() }
                .setOnCancelListener { cancel() }.show()
            return
        }
        pending = null
        waitingPermissions = emptyList()
        waitingSetting = null
        onReady(action)
        onChanged()
    }

    private fun settingGranted(setting: String?): Boolean = when (setting) {
        "battery" -> activity.getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(activity.packageName) == true
        "overlay" -> Settings.canDrawOverlays(activity)
        "admin" -> activity.getSystemService(DevicePolicyManager::class.java)
            ?.isAdminActive(ComponentName(activity, LockScreenAdminReceiver::class.java)) == true
        "accessibility" -> PowerButtonAccessibilityService.isServiceEnabled(activity)
        else -> false
    }

    private fun offerSettings(action: SetupAction) {
        waitingSetting = "app"
        AlertDialog.Builder(activity).setTitle("Allow access for ${action.label}")
            .setMessage("Android is no longer showing a permission prompt. You can allow access in this app's settings.")
            .setPositiveButton("Open settings") { _, _ -> launchSetting("app") }
            .setNegativeButton("Cancel") { _, _ -> cancel() }
            .setOnCancelListener { cancel() }.show()
    }

    private fun launchSetting(setting: String) {
        val intent = when (setting) {
            "battery" -> Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${activity.packageName}"))
            "overlay" -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${activity.packageName}"))
            "admin" -> Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, ComponentName(activity, LockScreenAdminReceiver::class.java))
                .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Detect failed unlock attempts for Intruder Selfie.")
            "accessibility" -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            else -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${activity.packageName}"))
        }
        runCatching { settings.launch(intent) }.onFailure { cancel("Unable to open access settings.") }
    }

    private fun cancel(message: String? = null) {
        pending = null
        waitingPermissions = emptyList()
        waitingSetting = null
        message?.let { Toast.makeText(activity, it, Toast.LENGTH_LONG).show() }
        onChanged()
    }
}
