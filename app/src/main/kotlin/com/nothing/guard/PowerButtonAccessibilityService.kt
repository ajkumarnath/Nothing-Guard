package com.nothing.guard

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.nothing.guard.utils.DebugLogger

class PowerButtonAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private val labelCache = mutableMapOf<String, Pair<Set<String>, Set<String>>>()
    private val controller = PowerMenuController(
        now = SystemClock::uptimeMillis,
        enabled = { SecurityPreferences.isFakeShutdownEnabled(this) },
        schedule = { delay, action ->
            val runnable = Runnable { action() }
            handler.postDelayed(runnable, delay)
            val cancel: () -> Unit = { handler.removeCallbacks(runnable) }
            cancel
        },
        launchMenu = { launchFakePowerMenu() },
        dismissSystemMenu = { performGlobalAction(GLOBAL_ACTION_BACK) },
        restoreAlarmVolume = { forceMaxAlarmVolume() }
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        DebugLogger.log(this, "PowerAccessibility", "Power menu protection service connected", force = true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!SecurityPreferences.isFakeShutdownEnabled(this)) {
            controller.reset()
            return
        }
        if (event.eventType !in listOf(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED, AccessibilityEvent.TYPE_WINDOWS_CHANGED)) return
        runCatching {
            val visibleWindows = windows
            val powerWindow = visibleWindows.firstOrNull { window ->
                if (!window.isActive && !window.isFocused) return@firstOrNull false
                val root = window.root ?: return@firstOrNull false
                matchesMenu(root)
            }
            if (powerWindow != null) {
                controller.systemMenuVisible(powerWindow.id)
            } else {
                // Class-based fallback for devices that do not expose a readable window tree.
                val eventPackage = event.packageName?.toString().orEmpty()
                val namedEvent = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
                    trustedSystemPackage(eventPackage) && PowerMenuDetector.namedMenu(event.className?.toString().orEmpty()) &&
                    (visibleWindows.isEmpty() || visibleWindows.any { it.id == event.windowId && (it.isActive || it.isFocused) })
                if (namedEvent) controller.systemMenuVisible(event.windowId) else controller.systemMenuHidden()
            }
        }.onFailure { DebugLogger.log(this, "PowerAccessibility", "Could not inspect power-menu window: ${it.message}") }
    }

    @Suppress("DEPRECATION")
    private fun matchesMenu(root: AccessibilityNodeInfo): Boolean {
        val packageName = root.packageName?.toString().orEmpty()
        if (!trustedSystemPackage(packageName)) {
            root.recycle()
            return false
        }
        val classes = mutableListOf<String>()
        val ids = mutableListOf<String>()
        val text = mutableListOf<String>()
        val nodes = ArrayDeque<AccessibilityNodeInfo>()
        nodes.add(root)
        var count = 0
        try {
            while (nodes.isNotEmpty() && count++ < 200) {
                val node = nodes.removeFirst()
                try {
                    node.className?.toString()?.let(classes::add)
                    node.viewIdResourceName?.let(ids::add)
                    node.text?.toString()?.let(text::add)
                    node.contentDescription?.toString()?.let(text::add)
                    for (i in 0 until node.childCount.coerceAtMost(200 - count)) {
                        node.getChild(i)?.let(nodes::addLast)
                    }
                } finally { node.recycle() }
            }
        } finally { nodes.forEach { it.recycle() } }
        val labels = localizedLabels(packageName)
        return PowerMenuDetector.matches(true, classes, ids, text, labels.first, labels.second)
    }

    private fun trustedSystemPackage(name: String): Boolean {
        if (name != "android" && !name.contains("systemui", true) && !name.contains("globalactions", true)) return false
        return runCatching {
            val flags = packageManager.getApplicationInfo(name, 0).flags
            flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        }.getOrDefault(false)
    }

    private fun localizedLabels(packageName: String): Pair<Set<String>, Set<String>> {
        val key = "$packageName:${resources.configuration.locales.toLanguageTags()}"
        return labelCache.getOrPut(key) {
            val power = mutableSetOf("Power off")
            val restart = mutableSetOf("Restart", "Reboot")
            for (pkg in listOf(packageName, "android").distinct()) {
                val res = runCatching { packageManager.getResourcesForApplication(pkg) }.getOrNull() ?: continue
                fun collect(names: List<String>, into: MutableSet<String>) {
                    for (name in names) {
                        val id = res.getIdentifier(name, "string", pkg)
                        if (id != 0) runCatching { res.getString(id) }.getOrNull()?.let(into::add)
                    }
                }
                collect(listOf("global_action_power_off", "global_action_shutdown", "power_off", "shutdown"), power)
                collect(listOf("global_action_restart", "global_action_reboot", "restart", "reboot"), restart)
            }
            power to restart
        }
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event == null || event.keyCode != KeyEvent.KEYCODE_POWER) return super.onKeyEvent(event)
        return when (event.action) {
            KeyEvent.ACTION_DOWN -> controller.keyDown(event.downTime,
                event.isLongPress || event.repeatCount > 2 || (event.flags and KeyEvent.FLAG_LONG_PRESS) != 0,
                SecurityAlertService.isRunning)
            KeyEvent.ACTION_UP -> controller.keyUp(event.downTime)
            else -> super.onKeyEvent(event)
        }
    }

    private fun forceMaxAlarmVolume() {
        runCatching {
            val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audio.setStreamVolume(AudioManager.STREAM_ALARM, audio.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0)
        }.onFailure { DebugLogger.log(this, "PowerAccessibility", "Could not restore alert volume: ${it.message}") }
    }

    private fun launchFakePowerMenu() {
        runCatching {
            startActivity(Intent(this, FakePowerMenuActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP))
        }.onFailure { DebugLogger.log(this, "PowerAccessibility", "Could not launch fake power menu: ${it.message}", force = true) }
    }

    override fun onInterrupt() { controller.reset() }
    override fun onDestroy() {
        controller.reset()
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    companion object {
        fun isServiceEnabled(context: Context): Boolean {
            val services = android.provider.Settings.Secure.getString(context.contentResolver,
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
            val expected = ComponentName(context, PowerButtonAccessibilityService::class.java)
            return services.split(':').any { ComponentName.unflattenFromString(it) == expected }
        }
    }
}
