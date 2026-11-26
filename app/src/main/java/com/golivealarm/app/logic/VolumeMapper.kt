package com.golivealarm.app.logic

import kotlin.math.roundToInt

/**
 * Maps the in app volume slider (0 to 100 percent, default 100) onto the
 * real alarm stream volume (0 to the device maximum for STREAM_ALARM).
 */
object VolumeMapper {

    const val DEFAULT_PERCENT = 100

    fun clampPercent(percent: Int): Int = percent.coerceIn(0, 100)

    fun toStreamVolume(percent: Int, maxStreamVolume: Int): Int {
        val safePercent = clampPercent(percent)
        if (maxStreamVolume <= 0) return 0
        return ((safePercent / 100.0) * maxStreamVolume).roundToInt()
            .coerceIn(0, maxStreamVolume)
    }

    fun toPercent(streamVolume: Int, maxStreamVolume: Int): Int {
        if (maxStreamVolume <= 0) return DEFAULT_PERCENT
        return ((streamVolume.toDouble() / maxStreamVolume) * 100).roundToInt()
            .coerceIn(0, 100)
    }
}
