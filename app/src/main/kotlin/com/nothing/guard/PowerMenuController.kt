package com.nothing.guard

/** Event orchestration shared by the accessibility adapter and deterministic regression tests. */
internal class PowerMenuController(
    private val now: () -> Long,
    private val enabled: () -> Boolean,
    private val schedule: (Long, () -> Unit) -> (() -> Unit),
    private val launchMenu: () -> Unit,
    private val dismissSystemMenu: () -> Unit,
    private val restoreAlarmVolume: () -> Unit
) {
    private val press = PowerPressState()
    private var consumePress = false
    private var cancelHold: (() -> Unit)? = null
    private var cancelLaunch: (() -> Unit)? = null
    private var interceptedWindow: Int? = null
    private var lastLaunch = Long.MIN_VALUE

    fun keyDown(downTime: Long, longPress: Boolean, alarmActive: Boolean): Boolean {
        if (press.isNewPress(downTime)) {
            cancelHold?.invoke()
            press.begin(downTime)
            // Keep DOWN/UP handling consistent even if the alarm starts or stops mid-press.
            consumePress = alarmActive
            if (enabled()) cancelHold = schedule(1200L) { handleHold(downTime) }
        }
        if (alarmActive) restoreAlarmVolume()
        if (longPress) handleHold(downTime)
        return consumePress
    }

    fun keyUp(downTime: Long): Boolean {
        val consume = !press.isNewPress(downTime) && consumePress
        cancelHold?.invoke()
        cancelHold = null
        press.reset()
        consumePress = false
        return consume
    }

    private fun handleHold(downTime: Long) {
        if (!enabled() || press.isNewPress(downTime) || press.wasHandled(downTime)) return
        press.markHandled()
        cancelHold?.invoke()
        cancelHold = null
        showMenu()
    }

    fun systemMenuVisible(windowId: Int) {
        if (!enabled() || interceptedWindow == windowId) return
        interceptedWindow = windowId
        cancelHold?.invoke()
        cancelHold = null
        if (press.downTime != null) press.markHandled()
        dismissSystemMenu()
        cancelLaunch?.invoke()
        cancelLaunch = schedule(150L) { showMenu() }
    }

    fun systemMenuHidden() { interceptedWindow = null }

    private fun showMenu() {
        if (!enabled()) return
        val time = now()
        if (lastLaunch != Long.MIN_VALUE && time - lastLaunch < 400L) return
        lastLaunch = time
        launchMenu()
    }

    fun reset() {
        cancelHold?.invoke()
        cancelLaunch?.invoke()
        cancelHold = null
        cancelLaunch = null
        press.reset()
        consumePress = false
        interceptedWindow = null
    }
}
