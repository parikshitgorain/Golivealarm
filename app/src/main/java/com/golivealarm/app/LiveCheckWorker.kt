package com.golivealarm.app

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.golivealarm.app.logic.LivePlatformRegistry
import com.golivealarm.app.logic.LiveResult
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Backup checker that runs about every 15 minutes while live alerts are on.
 * The foreground poll service checks every 2 minutes; this worker keeps a
 * safety net if that service is ever stopped by the system. It talks to
 * the selected platform through the LivePlatform interface only, so an
 * unknown platform simply does nothing and never rings.
 */
class LiveCheckWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        val platform = LivePlatformRegistry.get(prefs.livePlatformId) ?: return Result.success()
        val slug = prefs.liveChannelSlug ?: return Result.success()
        if (!prefs.liveEnabled) return Result.success()
        val result = LiveApi.check(platform, slug)
        recordCheck(prefs, result)
        val (shouldRing, newLastId) = platform.shouldRing(result, prefs.lastLiveStreamId)
        prefs.lastLiveStreamId = newLastId
        if (shouldRing) {
            RingingService.startLive(applicationContext, slug, platform.displayName)
        }
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "live_check"

        fun enqueue(context: Context) {
            val request = PeriodicWorkRequestBuilder<LiveCheckWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }

        fun recordCheck(prefs: Prefs, result: LiveResult) {
            val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            prefs.lastCheckText = time
            prefs.lastLiveState = when (result) {
                is LiveResult.Live -> "live"
                is LiveResult.Offline -> "offline"
                is LiveResult.InvalidChannel -> "not_found"
                else -> "error"
            }
        }
    }
}
