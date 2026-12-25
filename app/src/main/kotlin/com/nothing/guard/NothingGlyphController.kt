package com.nothing.guard

import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlin.random.Random
import com.nothing.ketchum.Common
import com.nothing.ketchum.Glyph
import com.nothing.ketchum.GlyphManager

/**
 * Controls the six Glyph Bar segments on Nothing Phone (4a).
 *
 * The alert service owns the blink clock so Glyph output can be kept in the
 * opposite phase to the rear camera torch. This class only applies requested
 * on/off states and never runs an independent timer.
 */
class NothingGlyphController(context: Context) {
    private val appContext = context.applicationContext
    @Volatile private var stopped = false
    @Volatile private var sessionOpen = false
    @Volatile private var connected = false
    @Volatile private var desiredLit = false
    @Volatile private var glyphsLit = false

    private var glyphManager: GlyphManager? = null
    private val blinkHandler = Handler(Looper.getMainLooper())
    @Volatile private var blinkRunning = false
    private var blinkOn = false
    private var blinkRunnable: Runnable? = null

    fun startRapidFlash() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            log("Glyph SDK requires Android 14 or newer; skipped.")
            return
        }
        if (!runCatching { Common.is25111() }.getOrDefault(false)) {
            log("Device is not identified by the SDK as Nothing Phone (4a); Glyph Bar flash skipped.")
            return
        }

        try {
            stopped = false
            val manager = GlyphManager.getInstance(appContext)
            glyphManager = manager
            manager.init(object : GlyphManager.Callback {
                override fun onServiceConnected(componentName: ComponentName?) {
                    if (stopped) return
                    connected = true
                    try {
                        if (!manager.register(Glyph.DEVICE_25111)) {
                            log("Nothing Glyph SDK registration was rejected.")
                            return
                        }
                        manager.openSession()
                        sessionOpen = true
                        manager.turnOff()
                        glyphsLit = false
                        applyDesiredState()
                        log("Nothing Phone (4a) Glyph Bar session ready for synchronized alert flashing.")
                    } catch (e: Exception) {
                        log("Glyph session could not start: ${e.message}")
                    }
                }

                override fun onServiceDisconnected(componentName: ComponentName?) {
                    connected = false
                    sessionOpen = false
                    glyphsLit = false
                    log("Nothing Glyph service disconnected.")
                }
            })
        } catch (e: Exception) {
            log("Glyph SDK unavailable: ${e.message}")
        }
    }

    /** Called by SecurityAlertService on each torch phase transition. */
    fun setLit(enabled: Boolean) {
        desiredLit = enabled
        applyDesiredState()
    }

    /**
     * Charging alerts have no alternating camera torch. Randomly illuminate
     * one of Glyph channels 1..6 at a time, explicitly clearing the frame
     * between pulses so the channels blink independently rather than as a bar.
     */
    fun startBlinking(intervalMs: Long = 180L) {
        stopBlinking()
        blinkRunning = true
        blinkOn = false
        setLit(false)

        var previousChannel = -1
        val random = Random(System.nanoTime())

        blinkRunnable = object : Runnable {
            override fun run() {
                if (!blinkRunning || stopped) return

                if (!blinkOn) {
                    var channel = random.nextInt(0, 6)
                    if (channel == previousChannel) {
                        channel = (channel + random.nextInt(1, 6)) % 6
                    }
                    previousChannel = channel

                    if (applySingleChannelFrame(channel)) {
                        blinkOn = true
                        val onDuration = random.nextLong(60L, 121L)
                        blinkHandler.postDelayed(this, onDuration)
                    } else {
                        // If a frame cannot be applied, retry after a short pause.
                        blinkHandler.postDelayed(this, 120L)
                    }
                } else {
                    // A true dark interval separates each individual Glyph pulse.
                    turnAllGlyphsOff()
                    blinkOn = false
                    val darkDuration = random.nextLong(40L, 91L)
                    blinkHandler.postDelayed(this, darkDuration)
                }
            }
        }
        blinkHandler.post(blinkRunnable!!)
    }

    fun stopBlinking() {
        blinkRunning = false
        blinkRunnable?.let { blinkHandler.removeCallbacks(it) }
        blinkRunnable = null
        blinkOn = false
        setLit(false)
    }

    /**
     * Submit a complete six-channel frame with exactly one channel illuminated.
     * The SDK's default light value is used for the selected channel (4000);
     * every other channel is explicitly set to zero.
     */
    private fun applySingleChannelFrame(channelIndex: Int): Boolean {
        if (stopped || !connected || !sessionOpen || channelIndex !in 0..5) return false
        return try {
            val manager = glyphManager ?: return false
            val builder = manager.glyphFrameBuilder
            for (index in 0..5) {
                builder.buildChannel(index, if (index == channelIndex) 4000 else 0)
            }
            manager.toggle(builder.build())
            desiredLit = true
            glyphsLit = true
            true
        } catch (e: Exception) {
            log("Individual Glyph channel update failed: ${e.message}")
            false
        }
    }

    /** Explicitly clear the complete Glyph Bar between random pulses. */
    private fun turnAllGlyphsOff() {
        try {
            glyphManager?.turnOff()
        } catch (e: Exception) {
            log("Glyph dark-phase update failed: ${e.message}")
        }
        desiredLit = false
        glyphsLit = false
    }

    private fun applyDesiredState() {
        if (stopped || !connected || !sessionOpen || desiredLit == glyphsLit) return
        try {
            val manager = glyphManager ?: return
            if (desiredLit) {
                val frame = manager.glyphFrameBuilder
                    .buildChannel(0)
                    .buildChannel(1)
                    .buildChannel(2)
                    .buildChannel(3)
                    .buildChannel(4)
                    .buildChannel(5)
                    .build()
                manager.toggle(frame)
            } else {
                // toggle(frame) submits an illuminated frame; it is not an
                // explicit OFF command. Use the SDK's turnOff() for dark phases.
                manager.turnOff()
            }
            glyphsLit = desiredLit
        } catch (e: Exception) {
            log("Glyph state update failed: ${e.message}")
        }
    }

    fun stop() {
        stopBlinking()
        stopped = true
        desiredLit = false
        try {
            glyphManager?.turnOff()
        } catch (_: Exception) {}
        glyphsLit = false
        try {
            if (sessionOpen) glyphManager?.closeSession()
        } catch (_: Exception) {}
        sessionOpen = false
        try {
            glyphManager?.unInit()
        } catch (_: Exception) {}
        glyphManager = null
        connected = false
    }

    private fun log(message: String) {
        Log.i("NothingGlyphController", message)
        runCatching {
            com.nothing.guard.utils.DebugLogger.log(
                appContext, "NothingGlyphController", message, force = true
            )
        }
    }
}
