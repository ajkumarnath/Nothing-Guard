package com.nothing.guard

import org.junit.Assert.*
import org.junit.Test

class PowerPressStateTest {
    @Test fun newHoldWorksWithoutPreviousRelease() {
        val state = PowerPressState()
        state.begin(100L)
        state.markHandled()
        assertTrue(state.isNewPress(200L))
        state.begin(200L)
        assertFalse(state.wasHandled(200L))
        state.markHandled()
        assertTrue(state.wasHandled(200L))
    }

    @Test fun repeatedEventsBelongToTheSameHold() {
        val state = PowerPressState()
        state.begin(100L)
        state.markHandled()
        assertFalse(state.isNewPress(100L))
        assertTrue(state.wasHandled(100L))
        assertFalse(state.wasHandled(200L))
    }

    @Test fun releaseOrInterruptionClearsPendingHold() {
        val state = PowerPressState()
        state.begin(100L)
        state.markHandled()
        state.reset()
        assertFalse(state.wasHandled(100L))
        assertTrue(state.isNewPress(200L))
    }
}
