package com.nothing.guard.security

import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import androidx.activity.result.ActivityResultLauncher
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.nothing.guard.ProtectionController
import com.nothing.guard.SecurityAlertService
import com.nothing.guard.SecurityPreferences

/**
 * Owns the authentication gate and feature-scoped disarm operation.
 * UI state refresh and user messaging remain delegated to the Activity.
 */
internal class ProtectionDisarmCoordinator(
    private val activity: FragmentActivity,
    private val legacyCredentialLauncher: ActivityResultLauncher<Intent>,
    private val onStateChanged: () -> Unit,
    private val showMessage: (String) -> Unit
) {
    private var pendingFeature: String = FEATURE_ALL

    fun confirm(feature: String = FEATURE_ALL) {
        pendingFeature = feature

        val pocketArmed = SecurityPreferences.isPocketArmed(activity)
        val simArmed = SecurityPreferences.isArmed(activity)
        val chargingArmed =
            SecurityPreferences.isPersistentChargingArmed(activity) ||
                SecurityPreferences.isOneTimeChargingArmed(activity)
        val smsArmed = SecurityPreferences.isSmsControlArmed(activity)
        if (pendingFeature == FEATURE_SMS && !smsArmed) {
            showMessage("Remote SMS Control is already disabled.")
            onStateChanged()
            return
        }

        if (!simArmed && !chargingArmed && !pocketArmed && !(pendingFeature == FEATURE_SMS && smsArmed)) {
            activity.stopService(Intent(activity, SecurityAlertService::class.java))
            SecurityPreferences.setOneTimeChargingArmed(activity, false)
            showMessage("No monitor is enabled; any active test alert was stopped.")
            onStateChanged()
            return
        }

        val keyguard = activity.getSystemService(KeyguardManager::class.java)
        if (keyguard == null || !keyguard.isKeyguardSecure) {
            if (pendingFeature == FEATURE_SMS || pendingFeature == FEATURE_POCKET) {
                showMessage("Set a secure phone PIN, password or pattern before disabling protection.")
                return
            }
            disarmPendingFeature()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            authenticateWithBiometrics()
        } else {
            authenticateWithDeviceCredential(keyguard)
        }
    }

    /** Called only after the legacy device-credential activity returns RESULT_OK. */
    fun onCredentialConfirmed() = disarmPendingFeature()

    private fun authenticateWithBiometrics() {
        val authenticators =
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Deactivate Nothing Guard")
            .setSubtitle("Confirm your device credential to deactivate protection.")
            .setAllowedAuthenticators(authenticators)
            .build()

        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    disarmPendingFeature()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED) {
                        showMessage(errString.toString())
                    }
                }
            }
        )

        prompt.authenticate(promptInfo)
    }

    @Suppress("DEPRECATION")
    private fun authenticateWithDeviceCredential(keyguard: KeyguardManager) {
        keyguard.createConfirmDeviceCredentialIntent(
            "Deactivate Nothing Guard",
            "Confirm your device credential to deactivate protection."
        )?.let(legacyCredentialLauncher::launch)
            ?: showMessage("Unable to open device lock.")
    }

    private fun disarmPendingFeature() {
        if (pendingFeature == FEATURE_POCKET) {
            ProtectionController.disarmPocket(activity)
            showMessage("Pocket Snatch Protection disabled after device authentication.")
            onStateChanged()
            return
        }
        if (pendingFeature == FEATURE_SMS) {
            SecurityPreferences.setSmsControlArmed(activity, false)
            showMessage("Remote SMS Control disabled after device authentication.")
            onStateChanged()
            return
        }
        ProtectionController.disarm(
            activity,
            sim = pendingFeature == FEATURE_SIM || pendingFeature == FEATURE_ALL,
            charging = pendingFeature == FEATURE_CHARGE || pendingFeature == FEATURE_ALL
        )
        val confirmationMessage = when (pendingFeature) {
            FEATURE_SIM -> "SIM Protection deactivated and alert stopped."
            FEATURE_CHARGE -> "Charging Guard deactivated and alert stopped."
            else -> "Protection deactivated and alert stopped."
        }
        showMessage(confirmationMessage)
        onStateChanged()
    }

    private companion object {
        const val FEATURE_ALL = "ALL"
        const val FEATURE_SIM = "SIM"
        const val FEATURE_CHARGE = "CHARGE"
        const val FEATURE_SMS = "SMS"
        const val FEATURE_POCKET = "POCKET"
    }
}
