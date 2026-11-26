package com.golivealarm.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for the platform abstraction: everything the app does with a live
 * platform goes through LivePlatform, with Kick as the first implementation.
 * A new platform is one new class plus one registry entry.
 */
class LivePlatformTest {

    private val liveBody = """{"id":123,"slug":"chinnzz","livestream":{"id":98765,"slug":"some-stream"}}"""
    private val offlineBody = """{"id":123,"slug":"chinnzz","livestream":null}"""

    @Test
    fun registryHasKickAvailable() {
        val kick = LivePlatformRegistry.get("kick")
        assertEquals("kick", kick?.id)
        assertEquals("Kick", kick?.displayName)
        assertTrue(LivePlatformRegistry.isAvailable("kick"))
        assertTrue(LivePlatformRegistry.available.map { it.id }.contains("kick"))
    }

    @Test
    fun unknownPlatformResolvesToNullAndNeverRings() {
        assertNull(LivePlatformRegistry.get("twitch"))
        assertNull(LivePlatformRegistry.get("youtube"))
        assertNull(LivePlatformRegistry.get("unknown"))
        assertNull(LivePlatformRegistry.get(null))
        assertNull(LivePlatformRegistry.get(""))
        assertFalse(LivePlatformRegistry.isAvailable("twitch"))
        assertFalse(LivePlatformRegistry.isAvailable("unknown"))
        // A null platform means no check runs at all, so nothing can ring.
        val platform = LivePlatformRegistry.get("twitch")
        assertNull(platform)
    }

    @Test
    fun kickParserWorksThroughTheInterface() {
        val kick = LivePlatformRegistry.get("kick")!!
        assertEquals("chinnzz", kick.parseChannel("chinnzz"))
        assertEquals("chinnzz", kick.parseChannel("https://kick.com/chinnzz"))
        assertEquals("chinnzz", kick.parseChannel("https://www.kick.com/chinnzz/"))
        assertEquals("chinnzz", kick.parseChannel("kick.com/chinnzz"))
        assertNull(kick.parseChannel(""))
        assertNull(kick.parseChannel("not a name"))
        assertNull(kick.parseChannel("kick.com"))
    }

    @Test
    fun kickChannelUrlIsBuiltThroughTheInterface() {
        val kick = LivePlatformRegistry.get("kick")!!
        assertEquals("https://kick.com/api/v2/channels/chinnzz", kick.channelUrl("chinnzz"))
    }

    @Test
    fun kickLiveDetectionWorksThroughTheInterface() {
        val kick = LivePlatformRegistry.get("kick")!!
        val live = kick.parseResponse(200, liveBody)
        assertTrue(live is LiveResult.Live)
        assertEquals("98765", (live as LiveResult.Live).streamId)
        assertEquals(LiveResult.Offline, kick.parseResponse(200, offlineBody))
        assertEquals(LiveResult.InvalidChannel, kick.parseResponse(404, """{"message":"Not found"}"""))
        assertEquals(LiveResult.NetworkError, kick.parseResponse(500, "error"))
        assertEquals(LiveResult.NetworkError, kick.parseResponse(200, null))
    }

    @Test
    fun ringDecisionWorksThroughTheInterface() {
        val kick = LivePlatformRegistry.get("kick")!!
        val first = kick.shouldRing(LiveResult.Live("111"), null)
        assertTrue(first.first)
        val again = kick.shouldRing(LiveResult.Live("111"), first.second)
        assertFalse(again.first)
        val offline = kick.shouldRing(LiveResult.Offline, first.second)
        assertFalse(offline.first)
        assertNull(offline.second)
        val invalid = kick.shouldRing(LiveResult.InvalidChannel, "111")
        assertFalse(invalid.first)
        val error = kick.shouldRing(LiveResult.NetworkError, "111")
        assertFalse(error.first)
    }
}
