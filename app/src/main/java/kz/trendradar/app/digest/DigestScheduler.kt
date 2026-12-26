package kz.trendradar.app.digest

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kz.trendradar.app.domain.Digest
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

object DigestScheduler {
    private const val DAILY = "daily_digest"
    private const val NOW = "digest_now"

    /** Күн сайын таңғы 9 шамасында. Android батарея үшін уақытты жылжытуы мүмкін. */
    fun enable(context: Context) {
        val request = PeriodicWorkRequestBuilder<DigestWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(Digest.delayUntilNext(LocalDateTime.now()).toMillis(), TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(DAILY, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun disable(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(DAILY)
    }

    /** Қорғауда көрсету үшін: таңды күтпей, бірден іске қосу. */
    fun runNow(context: Context) {
        WorkManager.getInstance(context)
            .enqueueUniqueWork(NOW, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<DigestWorker>().build())
    }
}
