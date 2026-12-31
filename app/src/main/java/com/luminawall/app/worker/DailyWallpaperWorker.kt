package com.luminawall.app.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.luminawall.app.data.WallpaperRepository
import com.luminawall.app.model.AutoWallpaperConfig
import com.luminawall.app.model.FeedQuery
import com.luminawall.app.model.OrientationFilter
import com.luminawall.app.model.SortOrder
import com.luminawall.app.util.DeviceDisplayInspector
import com.luminawall.app.util.ImageProcessor
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class DailyWallpaperWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val repo = WallpaperRepository(applicationContext)
        val config = repo.getAutoConfig()
        val device = DeviceDisplayInspector.inspect(applicationContext)
        val category = repo.pickRandomCategoryForAuto(config)
        val seed = repo.generateSeed(salt = Random.nextInt(1, 5000))
        val page = Random.nextInt(1, 5)

        val feed = repo.fetchFeed(
            query = FeedQuery(
                category = category,
                sortOrder = SortOrder.RANDOM,
                orientationFilter = if (config.matchDeviceOrientation) OrientationFilter.AUTO else OrientationFilter.ANY,
                page = page,
                seed = seed
            ),
            device = device,
            prioritizeUnseen = true
        )

        val chosen = feed.items.firstOrNull() ?: return Result.retry()
        val applied = ImageProcessor.applyWallpaper(
            context = applicationContext,
            wallpaper = chosen,
            target = config.target,
            device = device,
            targetWidthOverride = config.savedDeviceWidth,
            targetHeightOverride = config.savedDeviceHeight
        )

        return if (applied.isSuccess) {
            repo.markSeen(listOf(chosen.id))
            repo.recordHistory(chosen, "Auto-Applied (${config.target.label})")
            repo.saveAutoConfig(
                config.copy(
                    lastAppliedTimestamp = System.currentTimeMillis(),
                    lastAppliedTitle = "${category.title} • ${chosen.source.badge} • ${chosen.qualityBadge}"
                )
            )
            Result.success()
        } else {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_PERIODIC_WORK = "luminawall_daily_auto_wallpaper"

        fun syncSchedule(context: Context, config: AutoWallpaperConfig) {
            val wm = WorkManager.getInstance(context)
            if (!config.enabled) {
                wm.cancelUniqueWork(UNIQUE_PERIODIC_WORK)
                return
            }

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(
                    if (config.wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
                )
                .setRequiresCharging(config.chargingOnly)
                .build()

            val request = PeriodicWorkRequestBuilder<DailyWallpaperWorker>(
                config.interval.hours,
                TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()

            wm.enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun triggerImmediate(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = OneTimeWorkRequestBuilder<DailyWallpaperWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueue(req)
        }
    }
}
