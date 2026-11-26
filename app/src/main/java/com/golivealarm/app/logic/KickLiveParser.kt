package com.golivealarm.app.logic

/**
 * Decides what a Kick channel lookup means, from the HTTP status and body
 * of GET https://kick.com/api/v2/channels/{slug}.
 *
 * The API returns JSON with a "livestream" field: an object while the
 * channel is live, null while it is offline. This parser reads that field
 * with plain string scanning on purpose, so it stays testable without
 * any Android or JSON library, and so an unexpected body shape can never
 * cause a false ring.
 */
object KickLiveParser {

    fun parse(httpCode: Int, body: String?): LiveResult {
        if (httpCode == 404) return LiveResult.InvalidChannel
        if (httpCode != 200 || body.isNullOrBlank()) return LiveResult.NetworkError
        val liveIndex = body.indexOf("\"livestream\"")
        if (liveIndex < 0) return LiveResult.NetworkError
        val afterKey = body.substring(liveIndex + "\"livestream\"".length)
        val trimmed = afterKey.trimStart().removePrefix(":").trimStart()
        if (trimmed.startsWith("null")) return LiveResult.Offline
        if (!trimmed.startsWith("{")) return LiveResult.NetworkError
        // Live: pull the stream id so one stream rings only once.
        val id = extractId(trimmed) ?: "unknown"
        return LiveResult.Live(id)
    }

    private fun extractId(livestreamJson: String): String? {
        val keyIndex = livestreamJson.indexOf("\"id\"")
        if (keyIndex < 0) return null
        val after = livestreamJson.substring(keyIndex + 4).trimStart().removePrefix(":").trimStart()
        return when {
            after.startsWith("\"") -> {
                val end = after.indexOf('"', 1)
                if (end > 1) after.substring(1, end) else null
            }
            else -> {
                val end = after.indexOfFirst { it == ',' || it == '}' || it.isWhitespace() }
                val raw = if (end < 0) after else after.substring(0, end)
                raw.takeIf { it.isNotEmpty() }
            }
        }
    }

    /**
     * Should this check ring? Ring only on a fresh live stream, never twice
     * for the same stream id, and ring again if the channel went offline
     * and then started a new stream.
     */
    fun shouldRing(
        result: LiveResult,
        lastLiveStreamId: String?,
    ): Pair<Boolean, String?> {
        return when (result) {
            is LiveResult.Live -> {
                if (result.streamId == lastLiveStreamId) {
                    Pair(false, lastLiveStreamId)
                } else {
                    Pair(true, result.streamId)
                }
            }
            is LiveResult.Offline -> Pair(false, null)
            else -> Pair(false, lastLiveStreamId)
        }
    }
}
