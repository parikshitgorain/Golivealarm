package com.golivealarm.app.logic

/**
 * What a live check can report, for any platform. Only Live means ring.
 * InvalidChannel and NetworkError must never ring.
 */
sealed class LiveResult {
    /** Channel is live. streamId identifies this one stream session. */
    data class Live(val streamId: String) : LiveResult()

    /** Channel exists and is offline right now. */
    object Offline : LiveResult()

    /** 404: the channel name does not exist. Never ring for this. */
    object InvalidChannel : LiveResult()

    /** Any transport or server problem. Never ring for this. */
    object NetworkError : LiveResult()
}

/**
 * One live platform (Kick today, Twitch or YouTube later).
 *
 * Everything platform specific lives behind this interface: how a channel
 * is typed or pasted, where to check it, and how to read the answer.
 * The time alarm, the ringing, the volume and the storage only ever talk
 * to this interface, so a new platform is one new class plus one entry
 * in the registry, never a rewrite of the alarm or ringing code.
 */
interface LivePlatform {
    /** Stable id stored in preferences, for example "kick". */
    val id: String

    /** Name shown in the UI, for example "Kick". */
    val displayName: String

    /** Turn what the user typed (a name or a link) into a clean slug, or null. */
    fun parseChannel(input: String?): String?

    /** The URL to check for one channel slug. */
    fun channelUrl(slug: String): String

    /** Turn an HTTP status and body from channelUrl into a LiveResult. */
    fun parseResponse(httpCode: Int, body: String?): LiveResult

    /**
     * Should this check ring? Ring only on a fresh live stream, never twice
     * for the same stream id, and ring again if the channel went offline
     * and then started a new stream. Returns the ring decision plus the
     * stream id to remember afterwards.
     */
    fun shouldRing(result: LiveResult, lastLiveStreamId: String?): Pair<Boolean, String?>
}

/** Kick, the first live platform. */
object KickLivePlatform : LivePlatform {
    override val id: String = "kick"
    override val displayName: String = "Kick"

    override fun parseChannel(input: String?): String? = KickSlugParser.parse(input)

    override fun channelUrl(slug: String): String = "https://kick.com/api/v2/channels/$slug"

    override fun parseResponse(httpCode: Int, body: String?): LiveResult =
        KickLiveParser.parse(httpCode, body)

    override fun shouldRing(result: LiveResult, lastLiveStreamId: String?): Pair<Boolean, String?> =
        KickLiveParser.shouldRing(result, lastLiveStreamId)
}

/**
 * The platforms the app knows. Only Kick is available today; other
 * platforms are added here when their class exists. An unknown id
 * resolves to null, and a null platform never checks and never rings.
 */
object LivePlatformRegistry {
    private val platforms: List<LivePlatform> = listOf(KickLivePlatform)

    val available: List<LivePlatform>
        get() = platforms

    fun get(id: String?): LivePlatform? = platforms.firstOrNull { it.id == id }

    fun isAvailable(id: String?): Boolean = get(id) != null
}
