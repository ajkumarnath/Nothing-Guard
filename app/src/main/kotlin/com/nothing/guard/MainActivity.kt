package com.nothing.guard

import android.content.Context
import android.content.Intent
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.remember
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableStateOf
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.gms.auth.api.identity.Identity
import androidx.activity.result.IntentSenderRequest
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.nothing.guard.security.ProtectionDisarmCoordinator
import com.nothing.guard.ui.screens.AppNavigation
import com.nothing.guard.ui.screens.DisclaimerScreen
import com.nothing.guard.ui.theme.AppTheme
import com.nothing.guard.ui.theme.DarkModeOption
import com.nothing.guard.ui.theme.NothingGuardTheme

class MainActivity : FragmentActivity() {

    private val isArmedState = mutableStateOf(false)
    private val isPocketArmedState = mutableStateOf(false)
    private val isChargingArmedState = mutableStateOf(false)
    private val isIntruderSelfieArmedState = mutableStateOf(false)
    private val isSmsControlArmedState = mutableStateOf(false)
    private val lastAlertState = mutableStateOf("")
    // Intro video is shown once per process. Returning from background uses a brief logo flash.
    private val showFirstLaunchVideoState = mutableStateOf(false)
    // Keep the branded still visible until TextureView reports its first decoded video frame.
    private val showVideoPosterState = mutableStateOf(false)
    private val showFallbackSplashState = mutableStateOf(false)
    // Reveals the already-composed Home screen underneath the video during its exit fade.
    private val revealHomeDuringSplashState = mutableStateOf(false)
    private val showResumeLogoState = mutableStateOf(false)
    private val showDisclaimerState = mutableStateOf(false)
    // First-install disclaimer reveal is independent from the returning Home transition.
    private val revealDisclaimerDuringSplashState = mutableStateOf(false)
    private var firstInstallDisclaimerTransitionStarted = false
    private val firstInstallDisclaimerTransitionHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var firstInstallDisclaimerTransitionRunnable: Runnable? = null
    private val disclaimerExitState = mutableStateOf(false)
    private val fadeHomeAfterDisclaimerState = mutableStateOf(false)
    private val resumeLogoSessionState = mutableStateOf(0)
    private var hasStoppedAfterInitialLaunch = false
    private var introMediaPlayer: MediaPlayer? = null
    private var videoHomeTransitionStarted = false
    private val videoHomeTransitionHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var videoHomeTransitionRunnable: Runnable? = null
    private var introSurface: Surface? = null
    private var introTextureView: TextureView? = null
    private var launchSplashStartedAt: Long = 0L

    private val appThemeState = mutableStateOf(AppTheme.Default)
    private val darkModeState = mutableStateOf(DarkModeOption.System)
    private val amoledModeState = mutableStateOf(false)
    private val useSystemFontState = mutableStateOf(true)

    private val disarmLauncher =
        registerForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (::disarmCoordinator.isInitialized && result.resultCode == RESULT_OK) {
                disarmCoordinator.onCredentialConfirmed()
            }
        }

    private val permissionRevision =
        androidx.compose.runtime.mutableIntStateOf(0)

    private val isFakeShutdownState = mutableStateOf(false)

    // Initialized inside onCreate(), after the Activity context is available.
    private lateinit var permissionFlow: FeaturePermissionFlow
    private lateinit var disarmCoordinator: ProtectionDisarmCoordinator

    override fun onSaveInstanceState(outState: Bundle) {
        if (::permissionFlow.isInitialized) {
            permissionFlow.save(outState)
        }
        super.onSaveInstanceState(outState)
    }

    private companion object {
        // Static state survives Activity recreation but resets when Android creates a new process.
        var launchExperienceStartedInProcess = false
        const val FIRST_INSTALL_PREFS = "nothing_guard_first_install"
        const val DISCLAIMER_INITIALIZED_KEY = "disclaimer_install_state_initialized"
        const val DISCLAIMER_ACKNOWLEDGED_KEY = "disclaimer_acknowledged"
    }

    private fun shouldShowFirstInstallDisclaimer(): Boolean {
        val preferences = getSharedPreferences(FIRST_INSTALL_PREFS, Context.MODE_PRIVATE)
        if (preferences.getBoolean(DISCLAIMER_INITIALIZED_KEY, false)) {
            return !preferences.getBoolean(DISCLAIMER_ACKNOWLEDGED_KEY, false)
        }

        val isFreshInstall = try {
            val packageInfo = packageManager.getPackageInfo(packageName, 0)
            packageInfo.lastUpdateTime - packageInfo.firstInstallTime <= 10_000L
        } catch (_: Exception) {
            // If install metadata cannot be read, require acknowledgement rather than bypassing it.
            true
        }

        preferences.edit()
            .putBoolean(DISCLAIMER_INITIALIZED_KEY, true)
            .putBoolean(DISCLAIMER_ACKNOWLEDGED_KEY, !isFreshInstall)
            .apply()
        return isFreshInstall
    }

    private val googleDriveAuthorizationLauncher =
        registerForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()
        ) { result ->
            if (result.resultCode == RESULT_OK && result.data != null) {
                try {
                    val authorizationResult = Identity.getAuthorizationClient(this)
                        .getAuthorizationResultFromIntent(result.data!!)
                    if (!authorizationResult.accessToken.isNullOrBlank()) {
                        val email = SecurityPreferences.getGoogleDriveEmail(this)
                        if (!email.isNullOrBlank()) completeGoogleDriveConnection(email)
                        else toast("Google account identity is missing. Please reconnect.")
                    } else {
                        toast("Google Drive permission was not granted.")
                    }
                } catch (e: Exception) {
                    com.nothing.guard.utils.DebugLogger.log(
                        this, "MainActivity", "Google Drive authorization result error: ${e.message}", force = true
                    )
                    toast("Google Drive authorization failed: ${e.message}")
                }
            } else {
                toast("Google Drive permission was cancelled.")
            }
        }

    private fun launchGoogleDriveConnect() {
        lifecycleScope.launch {
            try {
                val credentialManager = CredentialManager.create(this@MainActivity)
                val googleOption = GetSignInWithGoogleOption.Builder(
                    com.nothing.guard.utils.GoogleDriveSyncManager.WEB_CLIENT_ID
                ).build()
                val credentialRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(googleOption)
                    .build()

                val credentialResponse = credentialManager.getCredential(
                    context = this@MainActivity,
                    request = credentialRequest
                )
                val customCredential = credentialResponse.credential as? androidx.credentials.CustomCredential
                    ?: throw IllegalStateException("Google did not return a supported sign-in credential.")
                if (customCredential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    throw IllegalStateException("Unexpected credential type returned by Google.")
                }
                val googleCredential = GoogleIdTokenCredential.createFrom(customCredential.data)
                val email = googleCredential.id
                if (email.isBlank()) throw IllegalStateException("Google account email was empty.")

                SecurityPreferences.setGoogleDriveEmail(this@MainActivity, email)
                val authorizationResult = Identity.getAuthorizationClient(this@MainActivity)
                    .authorize(com.nothing.guard.utils.GoogleDriveSyncManager.getAuthorizationRequest()).await()

                if (!authorizationResult.accessToken.isNullOrBlank()) {
                    completeGoogleDriveConnection(email)
                } else {
                    val pendingIntent = authorizationResult.pendingIntent
                        ?: throw IllegalStateException("Google did not return an authorization prompt or access token.")
                    googleDriveAuthorizationLauncher.launch(
                        IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                    )
                }
            } catch (e: androidx.credentials.exceptions.GetCredentialException) {
                com.nothing.guard.utils.DebugLogger.log(
                    this@MainActivity, "MainActivity", "Google account selection failed: ${e.message}", force = true
                )
                toast(if (e is androidx.credentials.exceptions.GetCredentialCancellationException)
                    "Google sign-in was cancelled." else "Google account selection failed: ${e.message}")
            } catch (e: Exception) {
                com.nothing.guard.utils.DebugLogger.log(
                    this@MainActivity, "MainActivity", "Google Drive connection failed: ${e.message}", force = true
                )
                toast("Google Drive connection failed: ${e.message}")
            }
        }
    }

    private fun completeGoogleDriveConnection(email: String) {
        com.nothing.guard.utils.GoogleDriveSyncManager.recordSuccessfulSignIn(this, email)
        Toast.makeText(this, "Connected to Google Drive as $email", Toast.LENGTH_LONG).show()
        com.nothing.guard.utils.DebugLogger.log(
            this, "MainActivity", "Google Drive connected: $email", force = true
        )
        refreshState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showDisclaimerState.value = shouldShowFirstInstallDisclaimer()

        // IMPORTANT: Initialize FeaturePermissionFlow only after Activity creation.
        disarmCoordinator = ProtectionDisarmCoordinator(
            activity = this,
            legacyCredentialLauncher = disarmLauncher,
            onStateChanged = ::refreshState,
            showMessage = ::toast
        )

        permissionFlow = FeaturePermissionFlow(
            this,

            onChanged = {
                permissionRevision.intValue++
                refreshState()
            },

            onReady = { action ->
                when (action) {
                    SetupAction.SIM -> armMonitor()
                    SetupAction.POCKET -> armPocketMonitor()
                    SetupAction.CHARGING -> armChargingMonitor()
                    SetupAction.INTRUDER -> armIntruderSelfie()
                    SetupAction.SMS -> armSmsControl()

                    SetupAction.DECOY ->
                        SecurityPreferences.setFakeShutdownEnabled(this, true)

                    else -> toast("Access granted for ${action.label}.")
                }
            }
        )

        // Restore only after permissionFlow has been initialized.
        permissionFlow.restore(savedInstanceState)

        enableEdgeToEdge()

        refreshState()

        if (
            com.nothing.guard.safezone.SafeZoneStore
                .isActive(this)
        ) {
            com.nothing.guard.safezone.GeofenceRegistrar
                .registerAll(this)
        }

        // Start the launch experience before the first Compose frame is committed.
        // Starting this from onStart() allowed AppNavigation to render Home for one frame
        // before the splash state became true. The process guard keeps Activity recreation
        // from replaying the intro, while a new process (including phone/app restart)
        // starts with the branded splash already active.
        if (!launchExperienceStartedInProcess) {
            launchExperienceStartedInProcess = true
            startLaunchExperience()
        }

        setContent {

            val appTheme by appThemeState
            val darkMode by darkModeState
            val amoledMode by amoledModeState
            val useSystemFont by useSystemFontState

            val isArmed by isArmedState
            val isPocketArmed by isPocketArmedState
            val isChargingArmed by isChargingArmedState
            val isIntruderSelfieArmed by isIntruderSelfieArmedState
            val isSmsControlArmed by isSmsControlArmedState
            val lastAlert by lastAlertState

            NothingGuardTheme(
                appTheme = appTheme,
                darkMode = darkMode,
                amoledMode = amoledMode,
                useSystemFont = useSystemFont
            ) {

                Box(modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black)) {
                    val splashActive = showFirstLaunchVideoState.value || showFallbackSplashState.value
                    val fallbackAlpha = remember { Animatable(1f) }

                    // On video failure, show the static fallback for 2.1 seconds total,
                    // then fade it out over the final 600ms without changing video timing.
                    LaunchedEffect(showFallbackSplashState.value) {
                        if (showFallbackSplashState.value) {
                            fallbackAlpha.snapTo(1f)
                            delay(1500L)
                            fallbackAlpha.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 600)
                            )
                            showFallbackSplashState.value = false
                        }
                    }

                    LaunchedEffect(disclaimerExitState.value) {
                        if (disclaimerExitState.value) {
                            delay(650L)
                            showDisclaimerState.value = false
                            disclaimerExitState.value = false
                        }
                    }

                    // Keep Home composed beneath the video splash on returning launches.
                    // The native TextureView and this layer crossfade together at video completion.
                    if (!showDisclaimerState.value) {
                        val homeAlpha = remember { Animatable(if (splashActive) 0f else 1f) }
                        LaunchedEffect(splashActive, revealHomeDuringSplashState.value) {
                            if (revealHomeDuringSplashState.value || !splashActive) {
                                homeAlpha.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 600)
                                )
                            } else {
                                homeAlpha.snapTo(0f)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = homeAlpha.value }
                        ) {
                            AnimatedVisibility(
                                visible = true,
                                enter = if (fadeHomeAfterDisclaimerState.value) {
                                    fadeIn(animationSpec = tween(durationMillis = 1400))
                                } else {
                                    EnterTransition.None
                                },
                                exit = ExitTransition.None
                            ) {
                                AppNavigation(
                    context = this@MainActivity,
                    isArmed = isArmed,
                    isPocketArmed = isPocketArmed,
                    isChargingArmed = isChargingArmed,
                    isIntruderSelfieArmed = isIntruderSelfieArmed,
                    isSmsControlArmed = isSmsControlArmed,
                    isFakeShutdownEnabled = isFakeShutdownState.value,
                    permissionRevision = permissionRevision.intValue,
                    lastAlert = lastAlert,
                    appTheme = appTheme,
                    darkMode = darkMode,
                    amoledMode = amoledMode,
                    useSystemFont = useSystemFont,

                    onThemeChange = { newTheme ->
                        SecurityPreferences.setAppTheme(this@MainActivity, newTheme)
                        appThemeState.value = newTheme
                    },

                    onDarkModeChange = { newMode ->
                        SecurityPreferences.setDarkMode(this@MainActivity, newMode)
                        darkModeState.value = newMode
                    },

                    onAmoledChange = { newAmoled ->
                        SecurityPreferences.setAmoledMode(this@MainActivity, newAmoled)
                        amoledModeState.value = newAmoled
                    },

                    onSystemFontChange = { newFont ->
                        SecurityPreferences.setUseSystemFont(this@MainActivity, newFont)
                        useSystemFontState.value = newFont
                    },

                    onRequestAppPermissions = {
                        permissionFlow.start(
                            if (it == "phone")
                                SetupAction.PHONE_ACCESS
                            else
                                SetupAction.NOTIFICATIONS
                        )
                    },

                    onRequestLocationPermissions = {
                        permissionFlow.start(SetupAction.LOCATION_ACCESS)
                    },

                    onRequestCameraPermissions = {
                        permissionFlow.start(SetupAction.CAMERA_ACCESS)
                    },

                    onToggleSimArm = { shouldArm ->
                        if (shouldArm)
                            permissionFlow.start(SetupAction.SIM)
                        else
                            confirmDisarm("SIM")
                    },

                    onTogglePocketArm = { shouldArm ->
                        if (shouldArm)
                            permissionFlow.start(SetupAction.POCKET)
                        else
                            confirmDisarm("POCKET")
                    },

                    onToggleChargingArm = { shouldArm ->
                        if (shouldArm)
                            permissionFlow.start(SetupAction.CHARGING)
                        else
                            confirmDisarm("CHARGE")
                    },

                    onToggleIntruderSelfie = { shouldArm ->
                        if (shouldArm)
                            permissionFlow.start(SetupAction.INTRUDER)
                        else
                            disarmIntruderSelfie()
                    },

                    onToggleSmsControl = { shouldArm ->
                        if (shouldArm)
                            permissionFlow.start(SetupAction.SMS)
                        else
                            confirmDisarm("SMS")
                    },

                    onRequestBatteryExemption = {
                        requestIgnoreBatteryOptimizations()
                    },

                    onOpenDndSettings = {
                        openPolicyAccessSettings()
                    },

                    onRestoreRinger = {
                        restoreRinger()
                    },

                    onOpenAccessibilitySettings = {
                        openAccessibilitySettings()
                    },

                    onOpenNotificationListenerSettings = {
                        openNotificationListenerSettings()
                    },

                    onRequestSmsPermission = {
                        permissionFlow.start(SetupAction.SMS_ACCESS)
                    },

                    onRequestContactsPermission = {
                        permissionFlow.start(SetupAction.CONTACT_NAMES)
                    },

                    onToggleFakeShutdown = { enabled ->
                        if (enabled) {
                            permissionFlow.start(SetupAction.DECOY)
                        } else {
                            SecurityPreferences.setFakeShutdownEnabled(
                                this@MainActivity,
                                false
                            )
                            refreshState()
                        }
                    },

                    onRequestGoogleDriveConnect = {
                        launchGoogleDriveConnect()
                    },

                    initialRoute = intent.getStringExtra(ProtectionWidgetProvider.EXTRA_WIDGET_ROUTE) ?: "home",
                    onOpenScreenGuard = {
                        startActivity(
                            Intent(
                                this@MainActivity,
                                DecoyScreenActivity::class.java
                            )
                        )
                    }
                                )
                            }
                        }
                    } else if (!splashActive || revealDisclaimerDuringSplashState.value) {
                        AnimatedVisibility(
                            visible = !disclaimerExitState.value,
                            enter = fadeIn(
                                animationSpec = tween(
                                    durationMillis = if (revealDisclaimerDuringSplashState.value) 600 else 900
                                )
                            ),
                            exit = fadeOut(animationSpec = tween(durationMillis = 650))
                        ) {
                            DisclaimerScreen(
                                onAcknowledge = {
                                    getSharedPreferences(FIRST_INSTALL_PREFS, Context.MODE_PRIVATE)
                                        .edit()
                                        .putBoolean(DISCLAIMER_INITIALIZED_KEY, true)
                                        .putBoolean(DISCLAIMER_ACKNOWLEDGED_KEY, true)
                                        .apply()
                                    fadeHomeAfterDisclaimerState.value = true
                                    disclaimerExitState.value = true
                                }
                            )
                        }
                    }

                    if (showFirstLaunchVideoState.value) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { viewContext ->
                                TextureView(viewContext).apply {
                                    alpha = 1f
                                    introTextureView = this
                                    surfaceTextureListener =
                                        object : TextureView.SurfaceTextureListener {
                                            override fun onSurfaceTextureAvailable(
                                                surfaceTexture: SurfaceTexture,
                                                width: Int,
                                                height: Int
                                            ) {
                                                startIntroVideoPlayback(this@apply, surfaceTexture)
                                            }

                                            override fun onSurfaceTextureSizeChanged(
                                                surfaceTexture: SurfaceTexture,
                                                width: Int,
                                                height: Int
                                            ) {
                                                updateIntroVideoTransform(this@apply)
                                            }

                                            override fun onSurfaceTextureDestroyed(
                                                surfaceTexture: SurfaceTexture
                                            ): Boolean {
                                                releaseIntroVideoPlayer()
                                                return true
                                            }

                                            override fun onSurfaceTextureUpdated(
                                                surfaceTexture: SurfaceTexture
                                            ) {
                                                // TextureView may exist before MediaPlayer has rendered.
                                                // Remove the poster only after the first actual frame arrives.
                                                if (showVideoPosterState.value) {
                                                    showVideoPosterState.value = false
                                                }
                                            }
                                        }
                                }
                            },
                            update = { }
                        )
                    }

                    if (showFallbackSplashState.value) {
                        Image(
                            painter = painterResource(id = R.drawable.nothing_guard_splash_fallback),
                            contentDescription = "Nothing Guard splash screen",
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = fallbackAlpha.value },
                            contentScale = ContentScale.FillBounds
                        )
                    }

                    if (splashActive) {
                        // Consume every pointer event before it can reach the app underneath.
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                }
                        )
                    }
                }
            }
        }
    }

    private fun startLaunchExperience() {
        // This is called only once per process from onStart(). A new process resets
        // the companion-object flag, so the intro plays again after a real process restart.
        showFallbackSplashState.value = false
        revealHomeDuringSplashState.value = false
        videoHomeTransitionStarted = false
        videoHomeTransitionRunnable?.let(videoHomeTransitionHandler::removeCallbacks)
        videoHomeTransitionRunnable = null
        firstInstallDisclaimerTransitionStarted = false
        firstInstallDisclaimerTransitionRunnable?.let(firstInstallDisclaimerTransitionHandler::removeCallbacks)
        firstInstallDisclaimerTransitionRunnable = null
        revealDisclaimerDuringSplashState.value = false
        showVideoPosterState.value = true
        launchSplashStartedAt = android.os.SystemClock.elapsedRealtime()
        showFirstLaunchVideoState.value = true
    }

    private fun showSplashFallback() {
        releaseIntroVideoPlayer()
        introTextureView = null
        showFirstLaunchVideoState.value = false
        showVideoPosterState.value = false
        revealHomeDuringSplashState.value = false
        showFallbackSplashState.value = true
    }

    private fun startIntroVideoPlayback(
        textureView: TextureView,
        surfaceTexture: SurfaceTexture
    ) {
        if (!showFirstLaunchVideoState.value || introMediaPlayer != null) return

        try {
            val descriptor = resources.openRawResourceFd(R.raw.nothing_guard_intro)
            val player = MediaPlayer()
            introMediaPlayer = player
            val surface = Surface(surfaceTexture)
            introSurface = surface

            player.setDataSource(
                descriptor.fileDescriptor,
                descriptor.startOffset,
                descriptor.length
            )
            descriptor.close()
            player.setSurface(surface)
            player.setOnVideoSizeChangedListener { _, _, _ ->
                updateIntroVideoTransform(textureView)
            }
            player.setOnPreparedListener { mediaPlayer ->
                if (showFirstLaunchVideoState.value) {
                    updateIntroVideoTransform(textureView)
                    mediaPlayer.start()
                    // Keep first-install and returning-launch triggers completely independent.
                    if (showDisclaimerState.value) {
                        firstInstallDisclaimerTransitionRunnable = Runnable {
                            startFirstInstallVideoToDisclaimerTransition(textureView)
                        }.also { firstInstallDisclaimerTransitionHandler.postDelayed(it, 6300L) }
                    } else {
                        videoHomeTransitionRunnable = Runnable {
                            startVideoToHomeTransition(textureView)
                        }.also { videoHomeTransitionHandler.postDelayed(it, 6300L) }
                    }
                } else {
                    releaseIntroVideoPlayer()
                }
            }
            player.setOnCompletionListener {
                if (showDisclaimerState.value) {
                    // If playback ends before 6.3s, complete the independent first-install path now.
                    startFirstInstallVideoToDisclaimerTransition(textureView)
                } else {
                    // Fallback for videos shorter than 6.3s or delayed playback callbacks.
                    startVideoToHomeTransition(textureView)
                }
            }
            player.setOnErrorListener { _, what, extra ->
                com.nothing.guard.utils.DebugLogger.log(
                    this,
                    "LaunchSplash",
                    "Intro video playback failed: what=$what extra=$extra",
                    force = true
                )
                showSplashFallback()
                true
            }
            player.prepareAsync()
        } catch (error: Exception) {
            com.nothing.guard.utils.DebugLogger.log(
                this,
                "LaunchSplash",
                "Unable to initialize intro video: ${error.message}",
                force = true
            )
            showSplashFallback()
        }
    }

    private fun startFirstInstallVideoToDisclaimerTransition(textureView: TextureView) {
        if (firstInstallDisclaimerTransitionStarted || !showFirstLaunchVideoState.value || !showDisclaimerState.value) return
        firstInstallDisclaimerTransitionStarted = true
        firstInstallDisclaimerTransitionRunnable?.let(firstInstallDisclaimerTransitionHandler::removeCallbacks)
        firstInstallDisclaimerTransitionRunnable = null

        // Reveal only the first-install Disclaimer beneath the video; this path does not
        // read or modify the returning-launch Home transition state or its timer.
        revealDisclaimerDuringSplashState.value = true
        textureView.animate().cancel()
        textureView.animate()
            .alpha(0f)
            .setDuration(600L)
            .withEndAction { completeFirstLaunchVideo() }
            .start()
    }

    private fun startVideoToHomeTransition(textureView: TextureView) {
        if (videoHomeTransitionStarted || !showFirstLaunchVideoState.value) return
        videoHomeTransitionStarted = true
        videoHomeTransitionRunnable?.let(videoHomeTransitionHandler::removeCallbacks)
        videoHomeTransitionRunnable = null

        // This timed path is used only on returning launches, never on first-install disclaimer flow.
        revealHomeDuringSplashState.value = true
        textureView.animate().cancel()
        textureView.animate()
            .alpha(0f)
            .setDuration(600L)
            .withEndAction { completeFirstLaunchVideo() }
            .start()
    }

    private fun updateIntroVideoTransform(textureView: TextureView) {
        val player = introMediaPlayer ?: return
        val videoWidth = player.videoWidth.toFloat()
        val videoHeight = player.videoHeight.toFloat()
        val viewWidth = textureView.width.toFloat()
        val viewHeight = textureView.height.toFloat()
        if (videoWidth <= 0f || videoHeight <= 0f || viewWidth <= 0f || viewHeight <= 0f) return

        // TextureView already maps the decoded video buffer into the view bounds.
        // Apply only the aspect-ratio correction around the view centre.
        // This avoids scaling the view a second time using raw video-pixel dimensions.
        val bufferScaleX = viewWidth / videoWidth
        val bufferScaleY = viewHeight / videoHeight
        val fitScale = minOf(bufferScaleX, bufferScaleY)
        val correctionX = fitScale / bufferScaleX
        val correctionY = fitScale / bufferScaleY

        val matrix = Matrix().apply {
            setScale(correctionX, correctionY, viewWidth / 2f, viewHeight / 2f)
        }
        textureView.setTransform(matrix)
    }

    private fun releaseIntroVideoPlayer() {
        videoHomeTransitionRunnable?.let(videoHomeTransitionHandler::removeCallbacks)
        videoHomeTransitionRunnable = null
        firstInstallDisclaimerTransitionRunnable?.let(firstInstallDisclaimerTransitionHandler::removeCallbacks)
        firstInstallDisclaimerTransitionRunnable = null
        try {
            introMediaPlayer?.setOnPreparedListener(null)
            introMediaPlayer?.setOnCompletionListener(null)
            introMediaPlayer?.setOnErrorListener(null)
            introMediaPlayer?.stop()
            introMediaPlayer?.reset()
            introMediaPlayer?.release()
        } catch (_: Exception) {
        }
        introMediaPlayer = null
        try {
            introSurface?.release()
        } catch (_: Exception) {
        }
        introSurface = null
    }

    private fun completeFirstLaunchVideo() {
        releaseIntroVideoPlayer()
        introTextureView = null
        showFirstLaunchVideoState.value = false
        showVideoPosterState.value = false
    }

    private val prefsListener =
        android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            refreshState()
        }

    override fun onStart() {
        super.onStart()

        if (hasStoppedAfterInitialLaunch) {
            // A genuine return from background gets a 500ms AMOLED-black logo flash.
            showResumeLogoState.value = true
            resumeLogoSessionState.value++
            hasStoppedAfterInitialLaunch = false
        }
        SecurityPreferences.registerChangeListener(this, prefsListener)

        getSharedPreferences(
            com.nothing.guard.safezone.SafeZoneStore.FILE_NAME,
            Context.MODE_PRIVATE
        ).registerOnSharedPreferenceChangeListener(prefsListener)
    }

    override fun onStop() {
        hasStoppedAfterInitialLaunch = true
        releaseIntroVideoPlayer()
        introTextureView = null
        showFirstLaunchVideoState.value = false
        showVideoPosterState.value = false
        showFallbackSplashState.value = false

        SecurityPreferences.unregisterChangeListener(this, prefsListener)

        getSharedPreferences(
            com.nothing.guard.safezone.SafeZoneStore.FILE_NAME,
            Context.MODE_PRIVATE
        ).unregisterOnSharedPreferenceChangeListener(prefsListener)

        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refreshState()
    }

    private fun refreshState() {

        isFakeShutdownState.value =
            SecurityPreferences.isFakeShutdownEnabled(this)

        isArmedState.value =
            SecurityPreferences.isArmed(this)

        isPocketArmedState.value =
            SecurityPreferences.isPocketArmed(this)

        isChargingArmedState.value =
            SecurityPreferences.isPersistentChargingArmed(this)

        isIntruderSelfieArmedState.value =
            SecurityPreferences.isIntruderSelfieArmed(this)

        isSmsControlArmedState.value =
            SecurityPreferences.isSmsControlArmed(this)

        lastAlertState.value =
            SecurityPreferences.getLastAlert(this)

        appThemeState.value =
            SecurityPreferences.getAppTheme(this)

        darkModeState.value =
            SecurityPreferences.getDarkMode(this)

        amoledModeState.value =
            SecurityPreferences.isAmoledMode(this)

        useSystemFontState.value =
            SecurityPreferences.useSystemFont(this)

        ProtectionWidgetProvider.refreshAll(this)
    }

    private fun armSmsControl() {
        SecurityPreferences.setSmsControlArmed(this, true)

        com.nothing.guard.utils.DebugLogger.log(
            this,
            "MainActivity",
            "Remote SMS Control feature ARMED.",
            force = true
        )

        toast("Remote SMS Control enabled.")
        refreshState()
    }


    private fun armMonitor() {
        when (val result = ProtectionController.armSim(this)) {
            is ArmResult.Blocked -> toast(result.reason)
            ArmResult.Ok -> toast("SIM Protection enabled.")
        }

        refreshState()
    }

    private fun confirmDisarm(feature: String = "ALL") {
        disarmCoordinator.confirm(feature)
    }

    private fun requestIgnoreBatteryOptimizations() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {

            val intent =
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)

            intent.data =
                android.net.Uri.parse("package:$packageName")

            startActivity(intent)

        } else {
            toast("Not required on this Android version.")
        }
    }

    private fun armPocketMonitor() {

        when (val result = ProtectionController.armPocket(this)) {
            is ArmResult.Blocked -> toast(result.reason)
            ArmResult.Ok -> toast("Pocket Snatch protection enabled.")
        }

        refreshState()
    }

    private fun armChargingMonitor() {

        when (val result = ProtectionController.armCharging(this)) {
            is ArmResult.Blocked -> toast(result.reason)
            ArmResult.Ok -> toast("Charging Guard enabled.")
        }

        refreshState()
    }

    private fun armIntruderSelfie() {

        when (val result = ProtectionController.armIntruderSilently(this)) {
            is ArmResult.Blocked -> toast(result.reason)
            ArmResult.Ok -> toast("Intruder Selfie enabled.")
        }

        refreshState()
    }

    private fun disarmIntruderSelfie() {
        SecurityPreferences.setIntruderSelfieArmed(this, false)
        toast("Intruder Selfie disabled.")
        refreshState()
    }

    private fun openPolicyAccessSettings() =
        startActivity(
            Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
        )

    private fun openAccessibilitySettings() =
        startActivity(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        )

    private fun openNotificationListenerSettings() =
        startActivity(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        )

    private fun restoreRinger() {

        toast(
            if (RingerController.restoreNormalRinger(this)) {
                "Ringer mode restored to normal."
            } else {
                "Grant Do Not Disturb access first, then try again."
            }
        )

        refreshState()
    }

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
