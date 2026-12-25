package com.nothing.guard.receivers

import android.annotation.SuppressLint
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.provider.Telephony
import android.telephony.PhoneNumberUtils
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.nothing.guard.LockScreenAdminReceiver
import com.nothing.guard.SecurityAlertService
import com.nothing.guard.SecurityPreferences
import com.nothing.guard.utils.DebugLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

class SmsCommandReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        DebugLogger.log(context, "SmsCommandReceiver", "SMS Intent Received: ${intent.action}", force = true)

        val isArmed = SecurityPreferences.isSmsControlArmed(context)
        if (!isArmed) {
            DebugLogger.log(context, "SmsCommandReceiver", "REJECTED: Remote SMS Control is currently DISARMED in settings.", force = true)
            return
        }

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) {
            DebugLogger.log(context, "SmsCommandReceiver", "REJECTED: Received null or empty SMS message payload from intent.", force = true)
            return
        }

        val sender = messages[0].originatingAddress ?: "Unknown"
        val trustedContacts = SecurityPreferences.getTrustedContacts(context).filter { it.isNotBlank() }

        DebugLogger.log(context, "SmsCommandReceiver", "Incoming SMS from Sender: '$sender' | Configured Trusted Contacts: $trustedContacts", force = true)

        if (trustedContacts.isEmpty()) {
            DebugLogger.log(context, "SmsCommandReceiver", "REJECTED: SMS received from '$sender', but NO trusted contacts are configured in Nothing Guard.", force = true)
            return
        }

        val fullBodyBuilder = StringBuilder()
        for (sms in messages) {
            sms.messageBody?.let { fullBodyBuilder.append(it) }
        }
        val fullBody = fullBodyBuilder.toString().uppercase(Locale.getDefault()).trim()

        DebugLogger.log(context, "SmsCommandReceiver", "Extracted SMS Body: '$fullBody' from '$sender'", force = true)

        var matchedContact: String? = null
        val isTrusted = trustedContacts.any { trusted ->
            if (trusted.isBlank()) false
            else {
                val phoneUtilsMatch = PhoneNumberUtils.compare(sender, trusted)
                val parserMatch = SmsCommandParser.isContactMatch(sender, trusted)
                val matches = phoneUtilsMatch || parserMatch
                DebugLogger.log(
                    context,
                    "SmsCommandReceiver",
                    "Comparing Sender '$sender' against Trusted '$trusted' -> PhoneUtils: $phoneUtilsMatch, ParserMatch: $parserMatch => Result: $matches",
                    force = true
                )
                if (matches) matchedContact = trusted
                matches
            }
        }

        if (!isTrusted) {
            DebugLogger.log(context, "SmsCommandReceiver", "UNAUTHORIZED REJECTION: Incoming number '$sender' did NOT match any trusted contact in $trustedContacts.", force = true)
            return
        }

        val cleanSenderDigits = sender.replace("[^0-9+]".toRegex(), "")
        val responseTarget = if (cleanSenderDigits.startsWith("+")) {
            cleanSenderDigits
        } else if (matchedContact?.startsWith("+") == true) {
            matchedContact
        } else if (cleanSenderDigits.isNotEmpty()) {
            cleanSenderDigits
        } else {
            matchedContact ?: sender
        }

        DebugLogger.log(context, "SmsCommandReceiver", "AUTHORIZED SUCCESS: Number '$sender' matched trusted contact '$matchedContact'. Executing command: '$fullBody'", force = true)

        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                handleCommand(context, responseTarget, fullBody)
            } catch (e: Exception) {
                DebugLogger.log(context, "SmsCommandReceiver", "EXECUTION ERROR: Failed processing command '$fullBody': ${e.message}", force = true)
            } finally {
                pendingResult.finish()
            }
        }
    }

    suspend fun handleCommand(context: Context, sender: String, rawMessage: String) {
        val command = SmsCommandParser.parse(rawMessage)
        DebugLogger.log(context, "SmsCommandReceiver", "Received command: $command from phrase '$rawMessage' from $sender", force = true)

        when (command) {
            RemoteCommand.STOP_SIREN -> {
                DebugLogger.log(context, "SmsCommandReceiver", "Executing STOP SIREN command: Silencing emergency siren...", force = true)
                SecurityAlertService.stop(context)
                sendSms(context, sender, "[Nothing Guard] Emergency siren deactivated.")
            }
            RemoteCommand.LOST_PROTOCOL -> {
                DebugLogger.log(
                    context,
                    "SmsCommandReceiver",
                    "Executing ACTIVATE LOST PROTOCOL: alert effects, device lock and location sharing.",
                    force = true
                )

                // Start the existing Lost Protocol response: siren, spoken warning,
                // red screen pulse, camera torch and Nothing Glyph effects.
                val started = SecurityAlertService.start(
                    context,
                    "Lost Protocol Activated",
                    speakAlert = true
                )
                sendSms(
                    context,
                    sender,
                    if (started) {
                        "[Nothing Guard] Lost Protocol activated. Alert effects have been requested."
                    } else {
                        "[Nothing Guard] Alert service could not start. Lock and location actions will still be attempted."
                    }
                )

                // Apply the same native screen-lock action as the standalone LOCK command.
                // Android may deny this if Device Admin is inactive or its lock permission
                // is unavailable. A lock failure must never prevent location sharing.
                val dpm = context.getSystemService(DevicePolicyManager::class.java)
                val adminComponent = ComponentName(context, LockScreenAdminReceiver::class.java)
                if (dpm != null && dpm.isAdminActive(adminComponent)) {
                    try {
                        dpm.lockNow()
                        DebugLogger.log(
                            context,
                            "SmsCommandReceiver",
                            "Lost Protocol: device lock requested successfully.",
                            force = true
                        )
                        sendSms(context, sender, "[Nothing Guard] Device lock requested.")
                    } catch (securityError: SecurityException) {
                        DebugLogger.log(
                            context,
                            "SmsCommandReceiver",
                            "Lost Protocol device lock denied by Android: ${securityError.message}",
                            force = true
                        )
                        sendSms(
                            context,
                            sender,
                            "[Nothing Guard] Device lock failed: Android denied the device-policy lock permission. Other Lost Protocol actions will continue."
                        )
                    } catch (error: RuntimeException) {
                        DebugLogger.log(
                            context,
                            "SmsCommandReceiver",
                            "Lost Protocol device lock failed: ${error.message}",
                            force = true
                        )
                        sendSms(
                            context,
                            sender,
                            "[Nothing Guard] Device lock failed because of an Android system error. Other Lost Protocol actions will continue."
                        )
                    }
                } else {
                    DebugLogger.log(
                        context,
                        "SmsCommandReceiver",
                        "Lost Protocol device lock skipped: Device Admin is not active.",
                        force = true
                    )
                    sendSms(
                        context,
                        sender,
                        "[Nothing Guard] Device lock unavailable: enable Nothing Guard under Android Device admin apps."
                    )
                }

                // Reuse the existing LOCATION command implementation so permission checks,
                // fresh-fix attempts, last-known fallback and Maps SMS response stay consistent.
                sendSms(context, sender, "[Nothing Guard] Acquiring device location now...")
                trackLocation(context, sender)
            }
            RemoteCommand.LOCK -> {
                DebugLogger.log(context, "SmsCommandReceiver", "Executing LOCK command: Locking screen via DeviceAdmin...", force = true)
                val dpm = context.getSystemService(DevicePolicyManager::class.java)
                val adminComponent = ComponentName(context, LockScreenAdminReceiver::class.java)
                if (dpm != null && dpm.isAdminActive(adminComponent)) {
                    try {
                        dpm.lockNow()
                        sendSms(context, sender, "[Nothing Guard] Device lock requested successfully.")
                        DebugLogger.log(context, "SmsCommandReceiver", "Device lock requested successfully via LOCK command.", force = true)
                    } catch (securityError: SecurityException) {
                        DebugLogger.log(context, "SmsCommandReceiver", "LOCK command denied by Android device-policy permissions: ${securityError.message}", force = true)
                        sendSms(context, sender, "[Nothing Guard] Lock failed: Android denied the device-policy lock permission. Re-enable Nothing Guard under Device admin apps and try again.")
                    } catch (error: RuntimeException) {
                        DebugLogger.log(context, "SmsCommandReceiver", "LOCK command failed: ${error.message}", force = true)
                        sendSms(context, sender, "[Nothing Guard] Lock failed due to an Android system error.")
                    }
                } else {
                    sendSms(context, sender, "[Nothing Guard] Failed: Device Admin permission not granted.")
                    DebugLogger.log(context, "SmsCommandReceiver", "LOCK command failed: Device Admin is not enabled.", force = true)
                }
            }
            RemoteCommand.SIREN -> {
                DebugLogger.log(context, "SmsCommandReceiver", "Executing SIREN/ALERT command: Triggering emergency siren at 100% volume...", force = true)
                SecurityAlertService.start(context, "Remote Alert Triggered!")
                sendSms(context, sender, "[Nothing Guard] Emergency siren activated at max volume.")
            }
            RemoteCommand.LOCATION -> {
                DebugLogger.log(context, "SmsCommandReceiver", "Executing LOCATION/TRACK command: Requesting GPS coordinates...", force = true)
                sendSms(context, sender, "[Nothing Guard] Acquiring live location, please wait...")
                trackLocation(context, sender)
            }
            RemoteCommand.HELP -> {
                DebugLogger.log(context, "SmsCommandReceiver", "Executing HELP/STATUS command.", force = true)
                sendSms(context, sender, "[Nothing Guard] Status: Active. Commands: ACTIVATE LOST PROTOCOL, LOCK, SIREN, STOP SIREN, LOCATION, TRACK, GPS, HELP")
            }
            RemoteCommand.UNKNOWN -> {
                DebugLogger.log(context, "SmsCommandReceiver", "Unrecognized command phrase: '$rawMessage'. (Supported: LOCK, SIREN, STOP SIREN, LOCATION, TRACK, GPS, HELP)", force = true)
                sendSms(context, sender, "[Nothing Guard] Unrecognized command. Available commands: ACTIVATE LOST PROTOCOL, LOCK, SIREN, STOP SIREN, LOCATION, TRACK, GPS, HELP")
            }
        }
    }

    fun sendSms(context: Context, destination: String, message: String) {
        val cleanDest = destination.replace("[^0-9+]".toRegex(), "")
        if (cleanDest.isBlank() || destination == "Unknown") return
        try {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                var subId = SubscriptionManager.getDefaultSmsSubscriptionId()
                if (subId == SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                    val subManager = context.getSystemService(SubscriptionManager::class.java)
                    val activeList = runCatching { subManager?.activeSubscriptionInfoList }.getOrNull()
                    if (!activeList.isNullOrEmpty()) {
                        subId = activeList[0].subscriptionId
                    }
                }
                if (subId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                    context.getSystemService(SmsManager::class.java)?.createForSubscriptionId(subId) ?: context.getSystemService(SmsManager::class.java)
                } else {
                    context.getSystemService(SmsManager::class.java)
                }
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            if (smsManager == null) {
                DebugLogger.log(context, "SmsCommandReceiver", "Failed to send SMS: SmsManager unavailable", force = true)
                return
            }
            val parts = smsManager.divideMessage(message)
            if (parts.size > 1) {
                smsManager.sendMultipartTextMessage(cleanDest, null, parts, null, null)
            } else {
                smsManager.sendTextMessage(cleanDest, null, message, null, null)
            }
            DebugLogger.log(context, "SmsCommandReceiver", "Sent SMS response to $cleanDest: '$message'", force = true)
        } catch (e: Exception) {
            DebugLogger.log(context, "SmsCommandReceiver", "Failed to send SMS response to $cleanDest: ${e.message}", force = true)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun trackLocation(context: Context, requesterNumber: String) {
        DebugLogger.log(context, "SmsCommandReceiver", "Beginning LOCATION tracking flow...", force = true)
        val locationManager = context.getSystemService(LocationManager::class.java)
        if (locationManager == null) {
            DebugLogger.log(context, "SmsCommandReceiver", "LocationManager service is unavailable.", force = true)
            sendSms(context, requesterNumber, "[Nothing Guard] Failed: Location service unavailable on device.")
            return
        }

        try {
            var isGpsOn = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            var isNetOn = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

            DebugLogger.log(context, "SmsCommandReceiver", "Initial Location State -> GPS: $isGpsOn, Network: $isNetOn", force = true)

            val isAutoEnableAllowed = SecurityPreferences.isAutoEnableLocationDataEnabled(context)
            if (isAutoEnableAllowed) {
                DebugLogger.log(context, "SmsCommandReceiver", "Auto-enable setting is ON. Enabling Location & Mobile Data in one go...", force = true)
                enableLocationAndMobileData(context)

                // Wait 2 seconds for Location & Data hardware services to start up
                DebugLogger.log(context, "SmsCommandReceiver", "Waiting 2s for hardware startup...", force = true)
                delay(2000L)
            } else {
                DebugLogger.log(context, "SmsCommandReceiver", "Auto-enable setting is OFF. Skipping hardware toggle.", force = true)
            }

            isGpsOn = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            isNetOn = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            DebugLogger.log(context, "SmsCommandReceiver", "Post-startup Location State -> GPS: $isGpsOn, Network: $isNetOn", force = true)

            val lastKnown = getLastKnownLocation(context, locationManager)

            // Attempt 1: Request fresh high accuracy fix (Fused client first, fallback to LocationManager)
            DebugLogger.log(context, "SmsCommandReceiver", "Attempt 1: Requesting high accuracy location fix...", force = true)
            val attempt1Fix = getFusedLocationFix(context) ?: requestFreshLocationFix(context, locationManager)
            if (attempt1Fix != null) {
                DebugLogger.log(context, "SmsCommandReceiver", "Attempt 1 Fix: Lat=${attempt1Fix.latitude}, Lng=${attempt1Fix.longitude}, Accuracy=${attempt1Fix.accuracy}m", force = true)
            } else {
                DebugLogger.log(context, "SmsCommandReceiver", "Attempt 1: Timed out or no fix.", force = true)
            }

            // Wait 2 seconds for GPS satellites to settle
            DebugLogger.log(context, "SmsCommandReceiver", "Waiting 2s for GPS satellite precision settling...", force = true)
            delay(2000L)

            // Attempt 2: Request settled latest fix
            DebugLogger.log(context, "SmsCommandReceiver", "Attempt 2 (Settled): Requesting latest location fix...", force = true)
            val attempt2Fix = getFusedLocationFix(context) ?: requestFreshLocationFix(context, locationManager)
            if (attempt2Fix != null) {
                DebugLogger.log(context, "SmsCommandReceiver", "Attempt 2 (Latest) Fix: Lat=${attempt2Fix.latitude}, Lng=${attempt2Fix.longitude}, Accuracy=${attempt2Fix.accuracy}m", force = true)
            } else {
                DebugLogger.log(context, "SmsCommandReceiver", "Attempt 2: Timed out or no fix.", force = true)
            }

            // Use the latest fix, falling back to Attempt 1 or Last Known
            val latestLocation = attempt2Fix ?: attempt1Fix ?: lastKnown

            if (latestLocation != null) {
                val accuracyStr = if (latestLocation.hasAccuracy()) "${latestLocation.accuracy.toInt()}m" else "approx"
                val mapsLink = "https://maps.google.com/maps?q=loc:${latestLocation.latitude},${latestLocation.longitude}&z=17"
                val responseMsg = "See my real-time location on Maps (Accuracy: ~$accuracyStr):\n$mapsLink"

                DebugLogger.log(context, "SmsCommandReceiver", "Location acquired successfully (Latest Fix, Accuracy: ~$accuracyStr): $mapsLink", force = true)
                sendSms(context, requesterNumber, responseMsg)
            } else {
                DebugLogger.log(context, "SmsCommandReceiver", "Location Error: Unable to fix coordinates after retries.", force = true)
                sendSms(context, requesterNumber, "[Nothing Guard] Unable to acquire location fix. GPS signal may be weak/indoor.")
            }
        } catch (e: SecurityException) {
            sendSms(context, requesterNumber, "[Nothing Guard] Failed: Location permission missing on device.")
            DebugLogger.log(context, "SmsCommandReceiver", "Location tracking failed: ACCESS_FINE_LOCATION permission missing: ${e.message}", force = true)
        } catch (e: Exception) {
            sendSms(context, requesterNumber, "[Nothing Guard] Failed: Location tracking error.")
            DebugLogger.log(context, "SmsCommandReceiver", "Location tracking error: ${e.message}", force = true)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getFusedLocationFix(context: Context): Location? {
        return try {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                return null
            }
            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
            withTimeoutOrNull(4000L) {
                suspendCancellableCoroutine { cont ->
                    val cancellationTokenSource = CancellationTokenSource()
                    cont.invokeOnCancellation {
                        cancellationTokenSource.cancel()
                    }
                    fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.token)
                        .addOnSuccessListener { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                        .addOnFailureListener {
                            if (cont.isActive) cont.resume(null)
                        }
                        .addOnCanceledListener {
                            if (cont.isActive) cont.resume(null)
                        }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun enableLocationAndMobileData(context: Context) {
        // 1. Turn ON Location
        runCatching {
            android.provider.Settings.Secure.putInt(
                context.contentResolver,
                android.provider.Settings.Secure.LOCATION_MODE,
                android.provider.Settings.Secure.LOCATION_MODE_HIGH_ACCURACY
            )
            DebugLogger.log(context, "SmsCommandReceiver", "Enabled LOCATION_MODE_HIGH_ACCURACY via Secure Settings.", force = true)
        }.onFailure { e ->
            DebugLogger.log(context, "SmsCommandReceiver", "Location toggle attempt: ${e.message}", force = true)
        }

        runCatching {
            val locationManager = context.getSystemService(LocationManager::class.java)
            val setLocationEnabledMethod = locationManager?.javaClass?.getMethod("setLocationEnabledForUser", Boolean::class.javaPrimitiveType, android.os.UserHandle::class.java)
            setLocationEnabledMethod?.invoke(locationManager, true, android.os.Process.myUserHandle())
        }.onFailure { _ -> }

        // 2. Turn ON Mobile Data
        runCatching {
            android.provider.Settings.Global.putInt(
                context.contentResolver,
                "mobile_data",
                1
            )
            DebugLogger.log(context, "SmsCommandReceiver", "Enabled Mobile Data (mobile_data=1) via Global Settings.", force = true)
        }.onFailure { e ->
            DebugLogger.log(context, "SmsCommandReceiver", "Mobile data toggle attempt: ${e.message}", force = true)
        }

        runCatching {
            val telephonyManager = context.getSystemService(android.telephony.TelephonyManager::class.java)
            val setDataEnabledMethod = telephonyManager?.javaClass?.getDeclaredMethod("setDataEnabled", Boolean::class.javaPrimitiveType)
            setDataEnabledMethod?.isAccessible = true
            setDataEnabledMethod?.invoke(telephonyManager, true)
        }.onFailure { _ -> }

        runCatching {
            Runtime.getRuntime().exec(arrayOf("su", "-c", "svc data enable"))
        }.onFailure { _ -> }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestFreshLocationFix(context: Context, locationManager: LocationManager): Location? {
        var listener: LocationListener? = null
        return try {
            withTimeoutOrNull(4000L) {
                suspendCancellableCoroutine { continuation ->
                    val locListener = object : LocationListener {
                        override fun onLocationChanged(loc: Location) {
                            if (continuation.isActive) continuation.resume(loc)
                        }
                        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                        override fun onProviderEnabled(provider: String) {}
                        override fun onProviderDisabled(provider: String) {}
                    }
                    listener = locListener

                    continuation.invokeOnCancellation {
                        runCatching { locationManager.removeUpdates(locListener) }
                    }

                    try {
                        var requestedAny = false
                        if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0L, 0f, locListener, Looper.getMainLooper())
                            requestedAny = true
                        }
                        if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                            locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0L, 0f, locListener, Looper.getMainLooper())
                            requestedAny = true
                        }
                        if (!requestedAny && continuation.isActive) {
                            continuation.resume(null)
                        }
                    } catch (e: Exception) {
                        if (continuation.isActive) continuation.resume(null)
                    }
                }
            }
        } finally {
            listener?.let {
                runCatching { locationManager.removeUpdates(it) }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getLastKnownLocation(context: Context, locationManager: LocationManager): Location? {
        var bestLocation: Location? = null

        // 1. Check FusedLocationProviderClient cache first (works even if LocationManager providers are empty)
        try {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                val fusedClient = LocationServices.getFusedLocationProviderClient(context)
                val fusedLoc = withTimeoutOrNull(1500L) {
                    suspendCancellableCoroutine<Location?> { cont ->
                        fusedClient.lastLocation
                            .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                            .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                    }
                }
                if (fusedLoc != null) {
                    bestLocation = fusedLoc
                }
            }
        } catch (_: Exception) {}

        // 2. Check all enabled providers in LocationManager
        try {
            val providers = locationManager.getProviders(true)
            for (provider in providers) {
                val l = locationManager.getLastKnownLocation(provider) ?: continue
                if (bestLocation == null || l.accuracy < bestLocation.accuracy) {
                    bestLocation = l
                }
            }
        } catch (e: Exception) {
            // Best effort
        }

        return bestLocation
    }
}
