package com.golivealarm.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RingSessionTest {

    @Test
    fun startBeginsRingingAndSecondStartIsNoOp() {
        val session = RingSession()
        assertFalse(session.isRinging)
        assertTrue(session.start())
        assertTrue(session.isRinging)
        assertFalse(session.start())
        assertTrue(session.isRinging)
    }

    @Test
    fun stopEndsRingingAndRestoresPreviousVolume() {
        val session = RingSession()
        session.start()
        val restored = session.stop(previousVolume = 4)
        assertEquals(4, restored)
        assertFalse(session.isRinging)
        assertEquals(1, session.stopCount)
    }

    @Test
    fun stopWhenNotRingingIsSafeAndRestoresVolumeAnyway() {
        val session = RingSession()
        val restored = session.stop(previousVolume = 7)
        assertEquals(7, restored)
        assertFalse(session.isRinging)
        assertEquals(0, session.stopCount)
    }

    @Test
    fun noAutoStopPathExists() {
        // Ringing stays on across repeated checks until stop is called.
        val session = RingSession()
        session.start()
        repeat(100) {
            assertTrue(session.isRinging)
        }
        session.stop(previousVolume = 3)
        assertFalse(session.isRinging)
    }

    @Test
    fun ringCanStartAgainAfterStop() {
        val session = RingSession()
        session.start()
        session.stop(previousVolume = 2)
        assertTrue(session.start())
        assertTrue(session.isRinging)
    }
}
