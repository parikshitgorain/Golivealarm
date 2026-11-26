package com.golivealarm.app.logic

/**
 * The ring session: ringing starts on a trigger and ends ONLY when the
 * user presses Stop. There is no timer, no auto stop and no auto snooze
 * anywhere in this class, by design. Stop releases the sound and the
 * vibration and hands back the volume that was active before ringing,
 * so the caller can restore it.
 */
class RingSession {

    var isRinging: Boolean = false
        private set

    var stopCount: Int = 0
        private set

    fun start(): Boolean {
        if (isRinging) return false
        isRinging = true
        return true
    }

    /**
     * Ends ringing and returns the previous alarm stream volume to restore.
     * Calling stop when not ringing is a safe no op that still reports
     * the previous volume, so a stray stop can never lose the volume.
     */
    fun stop(previousVolume: Int): Int {
        if (isRinging) {
            isRinging = false
            stopCount++
        }
        return previousVolume
    }
}
