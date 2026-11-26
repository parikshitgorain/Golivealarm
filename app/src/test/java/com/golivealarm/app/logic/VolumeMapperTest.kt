package com.golivealarm.app.logic

import org.junit.Assert.assertEquals
import org.junit.Test

class VolumeMapperTest {

    @Test
    fun defaultIsFullVolume() {
        assertEquals(100, VolumeMapper.DEFAULT_PERCENT)
    }

    @Test
    fun zeroPercentMapsToZero() {
        assertEquals(0, VolumeMapper.toStreamVolume(0, 15))
    }

    @Test
    fun fiftyPercentMapsToHalfOfMax() {
        assertEquals(8, VolumeMapper.toStreamVolume(50, 15))
        assertEquals(5, VolumeMapper.toStreamVolume(50, 10))
    }

    @Test
    fun hundredPercentMapsToMax() {
        assertEquals(15, VolumeMapper.toStreamVolume(100, 15))
        assertEquals(7, VolumeMapper.toStreamVolume(100, 7))
    }

    @Test
    fun outOfRangePercentIsClamped() {
        assertEquals(15, VolumeMapper.toStreamVolume(150, 15))
        assertEquals(0, VolumeMapper.toStreamVolume(-20, 15))
    }

    @Test
    fun zeroMaxMapsToZero() {
        assertEquals(0, VolumeMapper.toStreamVolume(100, 0))
    }

    @Test
    fun streamVolumeConvertsBackToPercent() {
        assertEquals(100, VolumeMapper.toPercent(15, 15))
        assertEquals(0, VolumeMapper.toPercent(0, 15))
        assertEquals(50, VolumeMapper.toPercent(5, 10))
    }
}
