package com.golivealarm.app

import com.golivealarm.app.logic.LivePlatform
import com.golivealarm.app.logic.LiveResult
import java.net.HttpURLConnection
import java.net.URL

/**
 * Checks one channel on any live platform. The platform supplies the URL
 * and reads the answer; this class only does the HTTP call, so no platform
 * detail leaks into the polling code.
 */
object LiveApi {

    const val POLL_INTERVAL_MILLIS = 2 * 60 * 1000L

    fun check(platform: LivePlatform, slug: String): LiveResult {
        return try {
            val url = URL(platform.channelUrl(slug))
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("User-Agent", "GoLiveAlarm/1.0")
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            val code = conn.responseCode
            val body = try {
                if (code == 200) conn.inputStream.bufferedReader().use { it.readText() } else null
            } catch (e: Exception) {
                null
            } finally {
                conn.disconnect()
            }
            platform.parseResponse(code, body)
        } catch (e: Exception) {
            LiveResult.NetworkError
        }
    }
}
