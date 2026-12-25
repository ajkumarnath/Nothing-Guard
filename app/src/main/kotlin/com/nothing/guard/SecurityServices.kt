package com.nothing.guard

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import java.io.IOException
import java.util.Locale
import kotlin.random.Random

/** Plays alarm audio only during a user-triggered or tamper-triggered incident. No wake lock is held. */
class SecurityAlertService : Service() {
    companion object {
        const val EXTRA_REASON = "reason"
        const val EXTRA_SPEAK_ALERT = "speak_alert"
        const val LOST_PROTOCOL_SPOKEN_ALERT = "This phone is lost or the person in possession has stolen it"
        @Volatile
        var isRunning: Boolean = false
            private set

        fun start(context: Context, reason: String, speakAlert: Boolean = false): Boolean {
            val intent = Intent(context, SecurityAlertService::class.java)
                .putExtra(EXTRA_REASON, reason)
                .putExtra(EXTRA_SPEAK_ALERT, speakAlert)
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (e: Exception) {
                com.nothing.guard.utils.DebugLogger.log(context, "SecurityAlertService", "Background FGS start restricted on Android 12+: ${e.message}")
                SecurityNotifier.postTamperNotification(context, reason)
                val disarmIntent = Intent(context, DisarmActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                try {
                    context.startActivity(disarmIntent)
                } catch (_: Exception) {}
                false
            }
        }

        fun stop(context: Context): Boolean {
            return try {
                val intent = Intent(context, SecurityAlertService::class.java)
                context.stopService(intent)
                com.nothing.guard.utils.DebugLogger.log(context, "SecurityAlertService", "SecurityAlertService stopped successfully.", force = true)
                true
            } catch (e: Exception) {
                com.nothing.guard.utils.DebugLogger.log(context, "SecurityAlertService", "Failed to stop SecurityAlertService: ${e.message}")
                false
            }
        }
    }

    private var player: MediaPlayer? = null
    private var isStrobeRunning = false
    private var strobeHandler = Handler(Looper.getMainLooper())
    private var strobeRunnable: Runnable? = null
    private var torchOn = false
    private var redAlertOverlay: RedAlertOverlayController? = null
    private var nothingGlyphController: NothingGlyphController? = null

    private var volumeHandler = Handler(Looper.getMainLooper())
    private var volumeRunnable: Runnable? = null
    private var wakeLock: android.os.PowerManager.WakeLock? = null

    // Text-to-speech is enabled only for the explicitly authorized SMS Lost Protocol command.
    private var speechEngine: TextToSpeech? = null
    @Volatile private var lostProtocolSpeechActive = false
    private val speechHandler = Handler(Looper.getMainLooper())

    private val userPresentReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            if (intent?.action == Intent.ACTION_USER_PRESENT) {
                // A notification-launched credential prompt also emits USER_PRESENT. Keep the
                // alert active until DisarmActivity confirms authentication success.
                if (DisarmAuthenticationSession.isPending(context)) {
                    com.nothing.guard.utils.DebugLogger.log(context, "SecurityAlertService", "Ignoring unlock broadcast during notification authentication; awaiting explicit result.")
                    return
                }
                // An independent native lockscreen unlock continues to disarm automatically.
                com.nothing.guard.utils.DebugLogger.log(context, "SecurityAlertService", "Alert disarmed via native phone unlock.", force = true)
                ProtectionController.ownerDisarmedAlarm(context)
                stopSelf()
                android.widget.Toast.makeText(context, "Alert Deactivated", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        val filter = IntentFilter(Intent.ACTION_USER_PRESENT)
        registerReceiver(userPresentReceiver, filter)

        // Acquire CPU WakeLock to guarantee CPU stays active during alarm even when screen turns off
        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            wakeLock = powerManager?.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "NothingGuard::SecurityAlertWakeLock")
            wakeLock?.acquire(30 * 60 * 1000L) // 30 mins max safety limit
        } catch (e: Exception) {
            android.util.Log.w("SecurityAlertService", "Could not acquire WakeLock", e)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val reason = intent?.getStringExtra(EXTRA_REASON)
            ?.takeIf { it.isNotBlank() }
            ?: "Security alert is active."
        val speakLostProtocol = intent?.getBooleanExtra(EXTRA_SPEAK_ALERT, false) == true
        com.nothing.guard.utils.DebugLogger.log(this, "SecurityAlertService", "Alert Service Started. Reason: $reason")
        SecurityNotifier.createChannels(this)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    SecurityNotifier.ALERT_ID,
                    SecurityNotifier.alertNotification(this, reason),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
                )
            } else {
                startForeground(SecurityNotifier.ALERT_ID, SecurityNotifier.alertNotification(this, reason))
            }
        } catch (e: Exception) {
            android.util.Log.w("SecurityAlertService", "Could not start as foreground service", e)
            SecurityNotifier.postTamperNotification(this, reason)
        }
        RingerController.restoreNormalRinger(this)

        // Request Audio Focus to override all audio ducking/muting from other apps
        try {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val focusRequest = android.media.AudioFocusRequest.Builder(android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                    .setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .build()
                audioManager.requestAudioFocus(focusRequest)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(null, android.media.AudioManager.STREAM_ALARM, android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            }
        } catch (_: Exception) {}

        // Continuously enforce maximum alarm volume across ALL alarm triggers
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        volumeRunnable = object : Runnable {
            override fun run() {
                try {
                    audioManager.setStreamVolume(
                        android.media.AudioManager.STREAM_ALARM,
                        audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_ALARM),
                        0
                    )
                    volumeHandler.postDelayed(this, 500)
                } catch (_: Exception) {}
            }
        }
        volumeHandler.post(volumeRunnable!!)

        startAlarm(reason)

        val isLostProtocol = reason.contains("lost protocol", ignoreCase = true)
        val isPocket = reason.contains("pocket", ignoreCase = true)
        val isChargingAlert = reason.contains("charger unplugged", ignoreCase = true)

        if (isLostProtocol) {
            // Lost Protocol adds visual deterrents on top of the existing siren.
            // Each hardware path fails independently so the existing alarm keeps running.
            redAlertOverlay?.stop()
            nothingGlyphController?.stop()
            stopStrobe()
            redAlertOverlay = RedAlertOverlayController(this).also { it.start() }
            nothingGlyphController = NothingGlyphController(this).also { it.startRapidFlash() }
            startMorseFlash("SOS HELP", mirrorGlyph = true)
            if (speakLostProtocol) startLostProtocolSpeech() else stopLostProtocolSpeech()
        } else {
            stopLostProtocolSpeech()
            if (isChargingAlert || isPocket) {
                // Charger-disconnect and Pocket Snatch alerts use the same
                // random Glyph Bar flashing pattern without taking Glyph
                // ownership away from the active alert service.
                if (isChargingAlert) {
                    startMorseFlash("CHARGER DISCONNECTED")
                } else if (SecurityPreferences.isPocketUseStrobe(this)) {
                    startMorseFlash("PHONE SNATCHED")
                } else {
                    stopStrobe()
                }
                nothingGlyphController?.stop()
                nothingGlyphController = NothingGlyphController(this).also {
                    it.startRapidFlash()
                    it.startBlinking(180L)
                }
            } else {
                nothingGlyphController?.stop()
                nothingGlyphController = null
                stopStrobe()
            }
        }


        return START_STICKY
    }

    /** Starts a continuous spoken warning alongside the existing looping alarm sound. */
    private fun startLostProtocolSpeech() {
        if (lostProtocolSpeechActive) return
        lostProtocolSpeechActive = true

        if (speechEngine != null) {
            speakLostProtocolPhrase()
            return
        }

        try {
            speechEngine = TextToSpeech(applicationContext) { status ->
                if (!lostProtocolSpeechActive) return@TextToSpeech
                if (status != TextToSpeech.SUCCESS) {
                    com.nothing.guard.utils.DebugLogger.log(
                        this, "SecurityAlertService", "Text-to-speech initialization failed; alert audio will continue.", force = true
                    )
                    lostProtocolSpeechActive = false
                    return@TextToSpeech
                }

                val engine = speechEngine ?: return@TextToSpeech
                try {
                    engine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    engine.setSpeechRate(0.95f)
                    val languageStatus = engine.setLanguage(Locale.US)
                    if (languageStatus == TextToSpeech.LANG_MISSING_DATA ||
                        languageStatus == TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        com.nothing.guard.utils.DebugLogger.log(
                            this, "SecurityAlertService", "English TTS voice unavailable; alert audio will continue.", force = true
                        )
                        lostProtocolSpeechActive = false
                        return@TextToSpeech
                    }

                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit

                        override fun onDone(utteranceId: String?) {
                            speechHandler.post {
                                if (lostProtocolSpeechActive) speakLostProtocolPhrase()
                            }
                        }

                        @Deprecated("Deprecated by Android")
                        override fun onError(utteranceId: String?) {
                            com.nothing.guard.utils.DebugLogger.log(
                                this@SecurityAlertService, "SecurityAlertService", "TTS utterance failed; spoken alert stopped.", force = true
                            )
                            lostProtocolSpeechActive = false
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            com.nothing.guard.utils.DebugLogger.log(
                                this@SecurityAlertService, "SecurityAlertService", "TTS error $errorCode; spoken alert stopped.", force = true
                            )
                            lostProtocolSpeechActive = false
                        }
                    })
                    speakLostProtocolPhrase()
                } catch (e: Exception) {
                    com.nothing.guard.utils.DebugLogger.log(
                        this, "SecurityAlertService", "Could not configure spoken alert: ${e.message}", force = true
                    )
                    lostProtocolSpeechActive = false
                }
            }
        } catch (e: Exception) {
            lostProtocolSpeechActive = false
            com.nothing.guard.utils.DebugLogger.log(
                this, "SecurityAlertService", "Could not create text-to-speech engine: ${e.message}", force = true
            )
        }
    }

    private fun speakLostProtocolPhrase() {
        if (!lostProtocolSpeechActive) return
        val engine = speechEngine ?: return
        try {
            val result = engine.speak(
                LOST_PROTOCOL_SPOKEN_ALERT,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "nothing_guard_lost_protocol"
            )
            if (result == TextToSpeech.ERROR) {
                lostProtocolSpeechActive = false
                com.nothing.guard.utils.DebugLogger.log(
                    this, "SecurityAlertService", "TTS rejected the spoken alert; alert audio will continue.", force = true
                )
            }
        } catch (e: Exception) {
            lostProtocolSpeechActive = false
            com.nothing.guard.utils.DebugLogger.log(
                this, "SecurityAlertService", "Spoken alert failed: ${e.message}", force = true
            )
        }
    }

    private fun stopLostProtocolSpeech() {
        lostProtocolSpeechActive = false
        speechHandler.removeCallbacksAndMessages(null)
        try { speechEngine?.stop() } catch (_: Exception) {}
        try { speechEngine?.shutdown() } catch (_: Exception) {}
        speechEngine = null
    }


    private fun startAlarm(reason: String) {
        val soundUriString = when {
            reason.contains("pocket", ignoreCase = true) -> SecurityPreferences.getPocketAlarmRingtone(this)
            reason.contains("charger", ignoreCase = true) || reason.contains("charging", ignoreCase = true) -> SecurityPreferences.getChargingAlarmRingtone(this)
            reason.contains("SIM", ignoreCase = true) -> SecurityPreferences.getSimAlarmRingtone(this)
            else -> SecurityPreferences.getPocketAlarmRingtone(this)
        }
        val soundUri = Uri.parse(soundUriString)

        try {
            player?.release()
            player = MediaPlayer().apply {
                setDataSource(applicationContext, soundUri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                prepare()
                isLooping = true
                setOnCompletionListener { mp ->
                    try {
                        mp.seekTo(0)
                        mp.start()
                    } catch (_: Exception) {
                        try { mp.start() } catch (_: Exception) {}
                    }
                }
                setOnErrorListener { mp, _, _ ->
                    try {
                        mp.reset()
                        mp.setDataSource(applicationContext, soundUri)
                        mp.prepare()
                        mp.isLooping = true
                        mp.start()
                    } catch (_: Exception) {}
                    true
                }
                start()
            }
        } catch (e: Exception) {
            android.util.Log.e("SecurityAlertService", "Failed to play custom alert sound, falling back", e)
            try {
                val fallbackUri = Settings.System.DEFAULT_ALARM_ALERT_URI
                    ?: Settings.System.DEFAULT_RINGTONE_URI
                player?.release()
                player = MediaPlayer().apply {
                    setDataSource(applicationContext, fallbackUri)
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    isLooping = true
                    prepare()
                    isLooping = true
                    setOnCompletionListener { mp ->
                        try {
                            mp.seekTo(0)
                            mp.start()
                        } catch (_: Exception) {
                            try { mp.start() } catch (_: Exception) {}
                        }
                    }
                    setOnErrorListener { mp, _, _ ->
                        try {
                            mp.reset()
                            mp.setDataSource(applicationContext, fallbackUri)
                            mp.prepare()
                            mp.isLooping = true
                            mp.start()
                        } catch (_: Exception) {}
                        true
                    }
                    start()
                }
            } catch (e2: Exception) {
                android.util.Log.e("SecurityAlertService", "Fallback alert audio failed", e2)
            }
        }
    }

    /**
     * Uses one clock for both lights: torch ON => Glyph OFF, torch OFF => Glyph ON.
     * If camera access is unavailable, the Glyph Bar still alternates on its own.
     */
    private fun startLostProtocolAlternatingFlash(intervalMs: Long = 180L) {
        stopStrobe()

        val hasCameraPermission =
            checkSelfPermission(android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val cameraManager =
            getSystemService(Context.CAMERA_SERVICE) as? android.hardware.camera2.CameraManager
        val cameraId = if (hasCameraPermission) {
            try {
                cameraManager?.cameraIdList?.firstOrNull { id ->
                    cameraManager.getCameraCharacteristics(id)
                        .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                }
            } catch (_: Exception) {
                null
            }
        } else {
            com.nothing.guard.utils.DebugLogger.log(
                this, "SecurityAlertService",
                "Camera permission missing; running Glyph-only Lost Protocol flash.", force = true
            )
            null
        }

        torchOn = false
        // Begin with Glyphs ON while the torch is OFF.
        nothingGlyphController?.setLit(true)
        isStrobeRunning = true
        strobeRunnable = object : Runnable {
            override fun run() {
                if (!isStrobeRunning) return

                torchOn = !torchOn
                if (cameraId != null && cameraManager != null) {
                    try {
                        cameraManager.setTorchMode(cameraId, torchOn)
                    } catch (e: Exception) {
                        com.nothing.guard.utils.DebugLogger.log(
                            this@SecurityAlertService, "SecurityAlertService",
                            "Torch phase update failed: ${e.message}"
                        )
                    }
                }

                // Inverse phase: Glyphs light whenever the torch is dark.
                nothingGlyphController?.setLit(!torchOn)
                strobeHandler.postDelayed(this, intervalMs)
            }
        }
        strobeHandler.postDelayed(strobeRunnable!!, intervalMs)
    }

    /** Repeatedly transmits a text message using International Morse code on the camera torch. */
    private fun startMorseFlash(message: String, mirrorGlyph: Boolean = false) {
        stopStrobe()
        if (checkSelfPermission(android.Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            com.nothing.guard.utils.DebugLogger.log(
                this, "SecurityAlertService", "Camera permission missing; Morse flashlight signal skipped.", force = true
            )
            if (mirrorGlyph) startLostProtocolAlternatingFlash(180L)
            return
        }

        val cameraManager = getSystemService(Context.CAMERA_SERVICE) as? android.hardware.camera2.CameraManager
            ?: run {
                if (mirrorGlyph) startLostProtocolAlternatingFlash(180L)
                return
            }
        val cameraId = try {
            cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: Exception) {
            null
        } ?: run {
            if (mirrorGlyph) startLostProtocolAlternatingFlash(180L)
            return
        }

        val morse = mapOf(
            'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".",
            'F' to "..-.", 'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---",
            'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.", 'O' to "---",
            'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-",
            'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--",
            'Z' to "--.."
        )
        val unitMs = 100L
        val sequence = mutableListOf<Pair<Boolean, Long>>()
        val words = message.uppercase(Locale.US).trim().split(Regex("\\s+"))
        words.forEachIndexed { wordIndex, word ->
            val letters = word.filter { it in 'A'..'Z' }
            letters.forEachIndexed { letterIndex, letter ->
                val symbols = morse[letter].orEmpty()
                symbols.forEachIndexed { symbolIndex, symbol ->
                    sequence += true to (if (symbol == '.') unitMs else unitMs * 3L)
                    if (symbolIndex < symbols.lastIndex) sequence += false to unitMs
                }
                if (letterIndex < letters.lastIndex) sequence += false to (unitMs * 3L)
            }
            if (wordIndex < words.lastIndex) sequence += false to (unitMs * 7L)
        }
        if (sequence.isEmpty()) return
        // A two-second silent pause separates complete repetitions of the message.
        sequence += false to 2_000L

        isStrobeRunning = true
        torchOn = false
        strobeRunnable = object : Runnable {
            private var sequenceIndex = 0

            override fun run() {
                if (!isStrobeRunning) return
                val phase = sequence[sequenceIndex]
                torchOn = phase.first
                try {
                    cameraManager.setTorchMode(cameraId, torchOn)
                } catch (e: Exception) {
                    com.nothing.guard.utils.DebugLogger.log(
                        this@SecurityAlertService, "SecurityAlertService",
                        "Morse flashlight update failed: ${e.message}"
                    )
                }
                if (mirrorGlyph) nothingGlyphController?.setLit(!torchOn)
                sequenceIndex = (sequenceIndex + 1) % sequence.size
                strobeHandler.postDelayed(this, phase.second)
            }
        }
        strobeHandler.post(strobeRunnable!!)
    }

    private fun startStrobe(intervalMs: Long = 150L) {
        if (checkSelfPermission(android.Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            com.nothing.guard.utils.DebugLogger.log(
                this, "SecurityAlertService", "Camera permission missing; flashlight strobe skipped.", force = true
            )
            return
        }
        val cameraManager = getSystemService(Context.CAMERA_SERVICE) as? android.hardware.camera2.CameraManager ?: return
        val cameraId = try {
            cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: Exception) {
            null
        } ?: return

        isStrobeRunning = true
        strobeRunnable = object : Runnable {
            override fun run() {
                if (!isStrobeRunning) return
                try {
                    torchOn = !torchOn
                    cameraManager.setTorchMode(cameraId, torchOn)
                } catch (_: Exception) {}
                strobeHandler.postDelayed(this, intervalMs)
            }
        }
        strobeHandler.post(strobeRunnable!!)
    }

    /** Randomly flashes the camera torch for Charger Disconnect alerts. */
    private fun startRandomStrobe() {
        stopStrobe()
        if (checkSelfPermission(android.Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            com.nothing.guard.utils.DebugLogger.log(
                this, "SecurityAlertService", "Camera permission missing; random flashlight strobe skipped.", force = true
            )
            return
        }
        val cameraManager = getSystemService(Context.CAMERA_SERVICE) as? android.hardware.camera2.CameraManager ?: return
        val cameraId = try {
            cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Exception) {
            null
        } ?: return

        val random = Random(System.nanoTime())
        isStrobeRunning = true
        torchOn = false
        strobeRunnable = object : Runnable {
            override fun run() {
                if (!isStrobeRunning) return
                torchOn = !torchOn
                try {
                    cameraManager.setTorchMode(cameraId, torchOn)
                } catch (e: Exception) {
                    com.nothing.guard.utils.DebugLogger.log(
                        this@SecurityAlertService, "SecurityAlertService",
                        "Random flashlight update failed: ${e.message}"
                    )
                }
                // Charging Guard uses deliberately longer, irregular dark gaps
                // so its camera flash is visibly distinct from Pocket Snatch's
                // rapid, regular 150 ms strobe.
                val nextDelay = if (torchOn) random.nextLong(100L, 251L) else random.nextLong(300L, 701L)
                strobeHandler.postDelayed(this, nextDelay)
            }
        }
        strobeHandler.post(strobeRunnable!!)
    }

    private fun stopStrobe() {
        isStrobeRunning = false
        strobeRunnable?.let { strobeHandler.removeCallbacks(it) }
        strobeRunnable = null
        try {
            val cameraManager = getSystemService(Context.CAMERA_SERVICE) as? android.hardware.camera2.CameraManager
            val cameraId = cameraManager?.cameraIdList?.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (cameraId != null) {
                cameraManager.setTorchMode(cameraId, false)
            }
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        isRunning = false
        volumeRunnable?.let { volumeHandler.removeCallbacks(it) }
        volumeRunnable = null
        stopStrobe()
        stopLostProtocolSpeech()
        redAlertOverlay?.stop()
        redAlertOverlay = null
        nothingGlyphController?.stop()
        nothingGlyphController = null
        try {
            unregisterReceiver(userPresentReceiver)
        } catch (_: Exception) {}
        try {
            player?.stop()
            player?.release()
        } catch (_: Exception) {}
        player = null
        wakeLock?.let {
            try {
                if (it.isHeld) it.release()
            } catch (_: Exception) {}
        }
        wakeLock = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

/** Persistent foreground service that manages all background security monitors. */
class SecurityMonitorService : Service() {
    companion object {
        fun start(context: Context) {
            val intent = Intent(context, SecurityMonitorService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                android.util.Log.e("SecurityMonitorService", "Failed to start service", e)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, SecurityMonitorService::class.java))
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private val recheck = Runnable { evaluateSimStates() }
    private var telephonyManager: TelephonyManager? = null
    private var subscriptionManager: SubscriptionManager? = null
    private var subscriptionListener: SubscriptionManager.OnSubscriptionsChangedListener? = null
    private var simBroadcastReceiver: BroadcastReceiver? = null
    private var lastSimStates: IntArray? = null
    private var receiverRegistered = false

    private var wifiTracker: com.nothing.guard.safezone.HomeWifiTracker? = null
    private var locationReceiver: BroadcastReceiver? = null
    private var locationReceiverRegistered = false
    private val zoneTick = Runnable {
        ProtectionController.refreshZone(this)
        scheduleZoneTick()
    }

    private var sensorManager: SensorManager? = null
    private var proximitySensor: Sensor? = null
    private var accelerometer: Sensor? = null
    private var linearAccelerationSensor: Sensor? = null
    private val gravityEstimate = FloatArray(3)
    private var gravityEstimateInitialized = false
    private var wasNear = false
    private var isSensorListenerRegistered = false
    private var isAccelerometerRegistered = false
    private var pocketArmingRunnable: Runnable? = null
    private var pocketGraceRunnable: Runnable? = null
    private var wakeLock: android.os.PowerManager.WakeLock? = null

    // Text-to-speech is enabled only for the explicitly authorized SMS Lost Protocol command.
    private var speechEngine: TextToSpeech? = null
    @Volatile private var lostProtocolSpeechActive = false
    private val speechHandler = Handler(Looper.getMainLooper())

    private var isSignificantMotion = false
    private var waitingForMotion = false
    private val resetMotionRunnable = Runnable {
        isSignificantMotion = false
        waitingForMotion = false
        unregisterAccelerometer()
    }

    private var proximityDebounceRunnable: Runnable? = null
    private var farStartTime: Long = 0

    private val userPresentReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            if (intent?.action == Intent.ACTION_USER_PRESENT) {
                com.nothing.guard.utils.DebugLogger.log(context, "SecurityMonitorService", "User unlocked phone. Cancelling pocket grace period and stopping vibration.")
                cancelPocketGracePeriod()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        try {
            val filter = IntentFilter(Intent.ACTION_USER_PRESENT)
            registerReceiver(userPresentReceiver, filter)
        } catch (_: Exception) {}
    }

    private val sensorEventListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.values.isEmpty()) return

            val isLinearAcceleration = event.sensor.type == Sensor.TYPE_LINEAR_ACCELERATION
            val isRawAccelerometer = event.sensor.type == Sensor.TYPE_ACCELEROMETER
            if (isLinearAcceleration || isRawAccelerometer) {
                if (!waitingForMotion || isSignificantMotion) return

                val linearX: Float
                val linearY: Float
                val linearZ: Float
                if (isLinearAcceleration) {
                    // TYPE_LINEAR_ACCELERATION is already gravity-compensated (m/s²).
                    linearX = event.values[0]
                    linearY = event.values[1]
                    linearZ = event.values[2]
                } else {
                    // Fallback: estimate gravity with a low-pass filter, then subtract it.
                    val alpha = 0.8f
                    if (!gravityEstimateInitialized) {
                        gravityEstimate[0] = event.values[0]
                        gravityEstimate[1] = event.values[1]
                        gravityEstimate[2] = event.values[2]
                        gravityEstimateInitialized = true
                    }
                    for (axis in 0..2) {
                        gravityEstimate[axis] = alpha * gravityEstimate[axis] +
                            (1f - alpha) * event.values[axis]
                    }
                    linearX = event.values[0] - gravityEstimate[0]
                    linearY = event.values[1] - gravityEstimate[1]
                    linearZ = event.values[2] - gravityEstimate[2]
                }

                val linearAcceleration = Math.sqrt(
                    (linearX * linearX + linearY * linearY + linearZ * linearZ).toDouble()
                ).toFloat()
                val movementG = linearAcceleration / SensorManager.GRAVITY_EARTH
                val motionThreshold = SecurityPreferences.getPocketSensitivityThreshold(this@SecurityMonitorService)
                if (movementG >= motionThreshold) {
                    isSignificantMotion = true
                    waitingForMotion = false
                    com.nothing.guard.utils.DebugLogger.log(
                        this@SecurityMonitorService,
                        "PocketSnatch",
                        "Movement confirmed: ${String.format(Locale.US, "%.2f", movementG)} g; selected threshold: ${String.format(Locale.US, "%.2f", motionThreshold)} g; sensor: ${if (isLinearAcceleration) "linear acceleration" else "gravity-filtered accelerometer"}."
                    )
                    handler.removeCallbacks(resetMotionRunnable)
                    handler.postDelayed(resetMotionRunnable, 3000)
                }
                return
            }

            if (event.sensor.type == Sensor.TYPE_PROXIMITY) {
                val distance = event.values[0]
                val maxRange = proximitySensor?.maximumRange ?: 5f
                val threshold = (maxRange / 2f).coerceAtMost(5f).coerceAtLeast(0.5f)
                val isNear = distance < threshold

                if (isNear) {
                    proximityDebounceRunnable?.let { handler.removeCallbacks(it) }
                    proximityDebounceRunnable = null
                    wasNear = true
                    waitingForMotion = false
                    isSignificantMotion = false
                    handler.removeCallbacks(resetMotionRunnable)
                    unregisterAccelerometer()
                    if (farStartTime > 0 && System.currentTimeMillis() - farStartTime < 1000) {
                        cancelPocketGracePeriod()
                    }
                } else if (wasNear) {
                    if (proximityDebounceRunnable == null) {
                        proximityDebounceRunnable = Runnable {
                            wasNear = false
                            isSignificantMotion = false
                            waitingForMotion = true
                            handler.removeCallbacks(resetMotionRunnable)
                            registerAccelerometer() // Register only while verifying a possible removal.

                            handler.postDelayed({
                                waitingForMotion = false
                                if (isSignificantMotion && !wasNear) {
                                    farStartTime = System.currentTimeMillis()
                                    startPocketGracePeriod()
                                } else {
                                    // Proximity alone is not evidence of a snatch. Require actual movement.
                                    isSignificantMotion = false
                                    // Remain in the FAR state until the sensor reports a fresh NEAR event.
                                    unregisterAccelerometer()
                                }
                            }, 400)
                        }
                        handler.postDelayed(proximityDebounceRunnable!!, 100)
                    }
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    private fun registerAccelerometer() {
        if (!isAccelerometerRegistered) {
            val movementSensor = linearAccelerationSensor ?: accelerometer
            movementSensor?.let {
                val registered = sensorManager?.registerListener(
                    sensorEventListener, it, SensorManager.SENSOR_DELAY_GAME
                ) ?: false
                isAccelerometerRegistered = registered
                if (!registered) {
                    com.nothing.guard.utils.DebugLogger.log(
                        this,
                        "PocketSnatch",
                        "Unable to register movement sensor (${it.name})."
                    )
                }
            } ?: com.nothing.guard.utils.DebugLogger.log(
                this,
                "PocketSnatch",
                "No linear acceleration or accelerometer sensor is available; movement verification cannot run."
            )
        }
    }

    private fun unregisterAccelerometer() {
        if (isAccelerometerRegistered) {
            (linearAccelerationSensor ?: accelerometer)?.let {
                sensorManager?.unregisterListener(sensorEventListener, it)
            }
            isAccelerometerRegistered = false
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        runCatching { ProtectionController.refreshZone(this) }
        val effective = ProtectionController.effective(this)
        val safeZoneActive = com.nothing.guard.safezone.SafeZoneStore.isActive(this)

        // Always enter the foreground first: stopping before startForeground() after
        // startForegroundService() crashes the app on Android 8+.
        SecurityNotifier.createChannels(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                SecurityNotifier.MONITOR_ID,
                SecurityNotifier.monitorNotification(this),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(SecurityNotifier.MONITOR_ID, SecurityNotifier.monitorNotification(this))
        }

        if (!effective.anyMonitor && !safeZoneActive) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (effective.sim) {
            initializeMonitoring()
        } else {
            stopSimMonitoring()
        }

        when {
            effective.pocket -> initializePocketMonitoring()
            // A zone pause never cancels a countdown that is already running.
            effective.pocketPausedByZone && pocketGraceRunnable != null -> Unit
            else -> stopPocketMonitoring()
        }

        if (effective.charging) {
            ChargingMonitor.start(this)
        } else {
            ChargingMonitor.stop(this)
        }

        updateSafeZoneMonitoring()

        return START_STICKY
    }

    private fun initializeMonitoring() {
        if (telephonyManager != null ||
            !packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY_SUBSCRIPTION)
        ) {
            return
        }
        telephonyManager = getSystemService(TelephonyManager::class.java) ?: return
        subscriptionManager = getSystemService(SubscriptionManager::class.java)
        lastSimStates = readSimStates()

        val oldSnapshot = SecurityPreferences.getSimSnapshot(this)
        val initialStates = lastSimStates ?: intArrayOf()
        val currentSnapshot = snapshotOf(initialStates)

        // Filter transient boot states (UNKNOWN / NOT_READY)
        if (oldSnapshot.isNotEmpty() && differsByRemoval(oldSnapshot, initialStates)) {
            val hasValidPrevious = oldSnapshot.split(',').any {
                val st = it.toIntOrNull()
                st != null && st != TelephonyManager.SIM_STATE_UNKNOWN && st != TelephonyManager.SIM_STATE_NOT_READY && st != TelephonyManager.SIM_STATE_ABSENT
            }
            if (hasValidPrevious) {
                raiseSimRemovalAlert("SIM state changed while protection was active.")
            }
        }
        SecurityPreferences.saveSimSnapshot(this, currentSnapshot)
        registerLegacySimBroadcast()
        registerSubscriptionListener()
    }

    private fun registerLegacySimBroadcast() {
        simBroadcastReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = scheduleRecheck()
        }
        val filter = IntentFilter("android.intent.action.SIM_STATE_CHANGED")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(simBroadcastReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(simBroadcastReceiver, filter)
        }
        receiverRegistered = true
    }

    private fun registerSubscriptionListener() {
        val manager = subscriptionManager ?: return
        subscriptionListener = object : SubscriptionManager.OnSubscriptionsChangedListener() {
            override fun onSubscriptionsChanged() = scheduleRecheck()
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                manager.addOnSubscriptionsChangedListener(mainExecutor, subscriptionListener!!)
            } else {
                @Suppress("DEPRECATION")
                manager.addOnSubscriptionsChangedListener(subscriptionListener!!)
            }
        } catch (_: SecurityException) {
            // Legacy broadcast remains as fallback
        }
    }

    private fun scheduleRecheck() {
        handler.removeCallbacks(recheck)
        handler.postDelayed(recheck, 1_500L)
    }

    private fun evaluateSimStates() {
        if (!SecurityPreferences.isArmed(this)) return
        val current = readSimStates()
        val previousStates = lastSimStates
        if (previousStates != null) {
            for (slot in 0 until minOf(previousStates.size, current.size)) {
                if (isRemoval(previousStates[slot], current[slot])) {
                    raiseSimRemovalAlert("SIM card removed from slot ${slot + 1}.")
                    break
                }
            }
        }
        lastSimStates = current
        SecurityPreferences.saveSimSnapshot(this, snapshotOf(current))
    }

    private fun readSimStates(): IntArray {
        val manager = telephonyManager ?: return intArrayOf(TelephonyManager.SIM_STATE_UNKNOWN)
        val slotCount = try {
            @Suppress("DEPRECATION")
            maxOf(1, if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) manager.activeModemCount else manager.phoneCount)
        } catch (_: SecurityException) {
            1
        }
        return IntArray(slotCount) { slot ->
            try {
                manager.getSimState(slot)
            } catch (_: RuntimeException) {
                TelephonyManager.SIM_STATE_UNKNOWN
            }
        }
    }

    private fun differsByRemoval(oldSnapshot: String, current: IntArray): Boolean {
        val previous = oldSnapshot.split(',')
        for (slot in 0 until minOf(previous.size, current.size)) {
            val previousState = previous[slot].toIntOrNull() ?: continue
            if (isRemoval(previousState, current[slot])) return true
        }
        return false
    }

    private fun isRemoval(previous: Int, current: Int): Boolean =
        previous != TelephonyManager.SIM_STATE_UNKNOWN &&
            previous != TelephonyManager.SIM_STATE_NOT_READY &&
            previous != TelephonyManager.SIM_STATE_ABSENT &&
            current == TelephonyManager.SIM_STATE_ABSENT

    private fun snapshotOf(states: IntArray): String = states.joinToString(",")

    private fun raiseSimRemovalAlert(reason: String) {
        com.nothing.guard.utils.DebugLogger.log(this, "SimTamper", "SIM Removal Alert Triggered: $reason")
        SecurityPreferences.recordAlert(this, reason)
        SecurityAlertService.start(this, reason)
    }

    private fun raisePocketRemovalAlert(reason: String) {
        com.nothing.guard.utils.DebugLogger.log(this, "PocketSnatch", "Pocket Removal Alert Triggered: $reason")
        SecurityPreferences.recordAlert(this, reason)
        SecurityAlertService.start(this, reason)
    }

    private fun startPocketGracePeriod() {
        if (pocketGraceRunnable != null) return

        val gracePeriodSeconds = SecurityPreferences.getPocketGracePeriod(this)
        com.nothing.guard.utils.DebugLogger.log(this, "PocketSnatch", "Starting grace period timer (${gracePeriodSeconds}s)")
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator

        val runnable = Runnable {
            pocketGraceRunnable = null
            unregisterAccelerometer()

            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager
            if (keyguardManager?.isKeyguardLocked == false) {
                com.nothing.guard.utils.DebugLogger.log(this, "PocketSnatch", "Grace period ended but phone is unlocked. Cancelling alert and vibration.")
                cancelPocketGracePeriod()
                return@Runnable
            }

            runCatching {
                val v = getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
                v?.cancel()
            }

            raisePocketRemovalAlert("Phone removed from pocket!")
        }
        pocketGraceRunnable = runnable
        handler.postDelayed(runnable, gracePeriodSeconds * 1000L)

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0, 500, 500), intArrayOf(0, 40, 0), 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 500, 500), 0)
            }
        }.onFailure { e ->
            com.nothing.guard.utils.DebugLogger.log(this, "PocketSnatch", "Vibration failed: ${e.message}")
        }
    }

    private fun cancelPocketGracePeriod() {
        if (pocketGraceRunnable != null) {
            com.nothing.guard.utils.DebugLogger.log(this, "PocketSnatch", "Grace period cancelled (phone returned to pocket)")
        }
        pocketGraceRunnable?.let { handler.removeCallbacks(it) }
        pocketGraceRunnable = null
        unregisterAccelerometer()
        runCatching {
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
            vibrator?.cancel()
        }
    }

    private fun initializePocketMonitoring() {
        if (isSensorListenerRegistered || pocketArmingRunnable != null) return

        val armingDelaySeconds = SecurityPreferences.getPocketArmingDelay(this)
        val runnable = Runnable {
            pocketArmingRunnable = null
            if (sensorManager == null) {
                sensorManager = getSystemService(SensorManager::class.java)
            }
            if (proximitySensor == null) {
                proximitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
            }
            if (linearAccelerationSensor == null) {
                linearAccelerationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
            }
            if (accelerometer == null) {
                accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            }
            gravityEstimateInitialized = false
            com.nothing.guard.utils.DebugLogger.log(
                this,
                "PocketSnatch",
                "Movement sensor selected: ${if (linearAccelerationSensor != null) "TYPE_LINEAR_ACCELERATION" else if (accelerometer != null) "TYPE_ACCELEROMETER with gravity filter" else "UNAVAILABLE"}. Threshold: ${SecurityPreferences.getPocketSensitivityThreshold(this)} g."
            )

            if (wakeLock == null) {
                val powerManager = getSystemService(android.os.PowerManager::class.java)
                wakeLock = powerManager?.newWakeLock(
                    android.os.PowerManager.PARTIAL_WAKE_LOCK,
                    "NothingGuard::PocketMonitorWakeLock"
                )
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire() // Continuous WakeLock while armed, released on stop
            }

            proximitySensor?.let {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                    sensorManager?.registerListener(sensorEventListener, it, SensorManager.SENSOR_DELAY_NORMAL, 100_000)
                } else {
                    sensorManager?.registerListener(sensorEventListener, it, SensorManager.SENSOR_DELAY_NORMAL)
                }
                isSensorListenerRegistered = true

                // Initial proximity state starts false until sensor reports NEAR
                wasNear = false
            }
        }
        pocketArmingRunnable = runnable
        handler.postDelayed(runnable, armingDelaySeconds * 1000L)
    }

    private fun stopPocketMonitoring() {
        pocketArmingRunnable?.let { handler.removeCallbacks(it) }
        pocketArmingRunnable = null
        cancelPocketGracePeriod()

        if (isSensorListenerRegistered) {
            sensorManager?.unregisterListener(sensorEventListener)
            isSensorListenerRegistered = false
            isAccelerometerRegistered = false
            wasNear = false
        }

        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
        wakeLock = null
    }

    private fun stopSimMonitoring() {
        handler.removeCallbacks(recheck)
        if (receiverRegistered) {
            simBroadcastReceiver?.let {
                runCatching { unregisterReceiver(it) }
            }
            simBroadcastReceiver = null
            receiverRegistered = false
        }
        subscriptionListener?.let {
            try {
                subscriptionManager?.removeOnSubscriptionsChangedListener(it)
            } catch (_: Exception) {}
        }
        subscriptionListener = null
        telephonyManager = null
        subscriptionManager = null
    }

    /** Starts or stops everything Safe Zones needs while the service is alive. */
    private fun updateSafeZoneMonitoring() {
        val store = com.nothing.guard.safezone.SafeZoneStore
        if (!store.isActive(this)) {
            stopSafeZoneMonitoring()
            return
        }

        val hasHomeWifi = store.zones(this).any { it.bssids.isNotEmpty() }
        if (hasHomeWifi) {
            val tracker = wifiTracker ?: com.nothing.guard.safezone.HomeWifiTracker(this) {
                ProtectionController.refreshZone(this)
                scheduleZoneTick()
            }.also { wifiTracker = it }
            tracker.start()
        } else {
            wifiTracker?.stop()
            store.setWifiConnected(this, null)
            store.setWifiLostAt(this, null)
        }

        if (!locationReceiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(android.location.LocationManager.PROVIDERS_CHANGED_ACTION)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) addAction(android.location.LocationManager.MODE_CHANGED_ACTION)
            }
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    // Play services drops geofences when location is switched off; restore them.
                    com.nothing.guard.safezone.GeofenceRegistrar.registerAll(context)
                }
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
                } else {
                    registerReceiver(receiver, filter)
                }
                locationReceiver = receiver
                locationReceiverRegistered = true
            } catch (_: Exception) {}
        }
        scheduleZoneTick()
    }

    private fun stopSafeZoneMonitoring() {
        wifiTracker?.stop()
        wifiTracker = null
        handler.removeCallbacks(zoneTick)
        if (locationReceiverRegistered) {
            locationReceiver?.let { runCatching { unregisterReceiver(it) } }
            locationReceiver = null
            locationReceiverRegistered = false
        }
    }

    /** Wakes the service when the zone could change by itself (Wi-Fi grace closing, pause ending). */
    private fun scheduleZoneTick() {
        handler.removeCallbacks(zoneTick)
        ProtectionController.nextZoneDeadlineDelayMs(this)?.let { handler.postDelayed(zoneTick, it + 250L) }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(userPresentReceiver) }
        stopSafeZoneMonitoring()
        stopSimMonitoring()
        stopPocketMonitoring()
        ChargingMonitor.stop(this)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
