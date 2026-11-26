package com.golivealarm.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KickLiveParserTest {

    private val liveBody = """{"id":123,"slug":"chinnzz","livestream":{"id":98765,"slug":"some-stream","session_title":"Live now"}}"""
    private val liveStringIdBody = """{"id":123,"slug":"chinnzz","livestream":{"id":"abc-99","session_title":"Live now"}}"""
    private val offlineBody = """{"id":123,"slug":"chinnzz","livestream":null}"""

    @Test
    fun livestreamPresentMeansLive() {
        val result = KickLiveParser.parse(200, liveBody)
        assertTrue(result is LiveResult.Live)
        assertEquals("98765", (result as LiveResult.Live).streamId)
    }

    @Test
    fun livestreamStringIdIsKept() {
        val result = KickLiveParser.parse(200, liveStringIdBody)
        assertEquals("abc-99", (result as LiveResult.Live).streamId)
    }

    @Test
    fun livestreamNullMeansOffline() {
        assertEquals(LiveResult.Offline, KickLiveParser.parse(200, offlineBody))
    }

    @Test
    fun http404MeansInvalidChannel() {
        assertEquals(LiveResult.InvalidChannel, KickLiveParser.parse(404, """{"message":"Not found"}"""))
        assertEquals(LiveResult.InvalidChannel, KickLiveParser.parse(404, null))
    }

    @Test
    fun networkErrorMeansNoRing() {
        assertEquals(LiveResult.NetworkError, KickLiveParser.parse(500, "error"))
        assertEquals(LiveResult.NetworkError, KickLiveParser.parse(200, null))
        assertEquals(LiveResult.NetworkError, KickLiveParser.parse(200, ""))
        assertEquals(LiveResult.NetworkError, KickLiveParser.parse(200, """{"id":1}"""))
        assertEquals(LiveResult.NetworkError, KickLiveParser.parse(0, null))
    }

    @Test
    fun sameStreamIdTwiceRingsOnlyOnce() {
        val first = KickLiveParser.shouldRing(LiveResult.Live("98765"), null)
        assertTrue(first.first)
        assertEquals("98765", first.second)
        val second = KickLiveParser.shouldRing(LiveResult.Live("98765"), first.second)
        assertFalse(second.first)
        assertEquals("98765", second.second)
    }

    @Test
    fun offlineThenLiveAgainRingsAgain() {
        val live = KickLiveParser.shouldRing(LiveResult.Live("111"), null)
        assertTrue(live.first)
        val offline = KickLiveParser.shouldRing(LiveResult.Offline, live.second)
        assertFalse(offline.first)
        assertNull(offline.second)
        val liveAgain = KickLiveParser.shouldRing(LiveResult.Live("222"), offline.second)
        assertTrue(liveAgain.first)
        assertEquals("222", liveAgain.second)
    }

    @Test
    fun invalidChannelAndNetworkErrorNeverRingAndKeepLastId() {
        val noRing404 = KickLiveParser.shouldRing(LiveResult.InvalidChannel, "555")
        assertFalse(noRing404.first)
        assertEquals("555", noRing404.second)
        val noRingNet = KickLiveParser.shouldRing(LiveResult.NetworkError, "555")
        assertFalse(noRingNet.first)
        assertEquals("555", noRingNet.second)
    }
}
