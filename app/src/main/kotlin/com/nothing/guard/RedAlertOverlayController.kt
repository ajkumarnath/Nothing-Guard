package com.nothing.guard

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView

/**
 * Red/black full-screen pulse for Lost Protocol.
 * Requires the user to grant "Display over other apps" permission.
 */
class RedAlertOverlayController(context: Context) {
    private val appContext = context.applicationContext
    private val windowManager = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val handler = Handler(Looper.getMainLooper())

    private var root: FrameLayout? = null
    private var flashTask: Runnable? = null
    private var screenWakeLock: PowerManager.WakeLock? = null
    private var redOn = false

    fun start() {
        if (!Settings.canDrawOverlays(appContext)) {
            com.nothing.guard.utils.DebugLogger.log(
                appContext, "RedAlertOverlay", "Overlay permission is not granted; red screen flash unavailable.", force = true
            )
            return
        }
        if (root != null) return

        try {
            // Best-effort wake of the display for a visible theft alert.
            runCatching {
                val pm = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
                @Suppress("DEPRECATION")
                val flags = PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                    PowerManager.ACQUIRE_CAUSES_WAKEUP or PowerManager.ON_AFTER_RELEASE
                screenWakeLock = pm.newWakeLock(flags, "NothingGuard::LostProtocolScreen")
                    .apply {
                        setReferenceCounted(false)
                        acquire(60_000L)
                    }
            }

            val container = FrameLayout(appContext).apply {
                setBackgroundColor(0xFF000000.toInt())
                isClickable = false
                isFocusable = false
            }
            val message = TextView(appContext).apply {
                text = "NOTHING GUARD\nLOST PROTOCOL ACTIVE"
                setTextColor(0xFFFFFFFF.toInt())
                textSize = 18f
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                gravity = Gravity.CENTER
                letterSpacing = 0.12f
            }
            container.addView(
                message,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.OPAQUE
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                alpha = 0.78f // Keep touch pass-through within Android's obscuring-opacity limit.
            }

            windowManager.addView(container, params)
            root = container
            beginFlash()
        } catch (e: Exception) {
            com.nothing.guard.utils.DebugLogger.log(
                appContext, "RedAlertOverlay", "Could not display red alert overlay: ${e.message}", force = true
            )
            stop()
        }
    }

    private fun beginFlash() {
        val task = object : Runnable {
            override fun run() {
                val view: View = root ?: return
                redOn = !redOn
                view.setBackgroundColor(if (redOn) 0xFFE00018.toInt() else 0xFF080000.toInt())
                handler.postDelayed(this, 180L)
            }
        }
        flashTask = task
        handler.post(task)
    }

    fun stop() {
        flashTask?.let(handler::removeCallbacks)
        flashTask = null
        root?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        root = null
        runCatching {
            screenWakeLock?.let { if (it.isHeld) it.release() }
        }
        screenWakeLock = null
        redOn = false
    }
}
