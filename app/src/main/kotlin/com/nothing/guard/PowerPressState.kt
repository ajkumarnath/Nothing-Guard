package com.nothing.guard

/** Tracks physical presses even when Android omits a release while changing windows. */
internal class PowerPressState {
    var downTime: Long? = null
        private set
    private var handled = false

    fun isNewPress(eventDownTime: Long): Boolean = downTime != eventDownTime

    fun begin(eventDownTime: Long) {
        downTime = eventDownTime
        handled = false
    }

    fun markHandled() { handled = true }

    fun wasHandled(eventDownTime: Long): Boolean = downTime == eventDownTime && handled

    fun reset() {
        downTime = null
        handled = false
    }
}
