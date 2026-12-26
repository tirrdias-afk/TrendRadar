package kz.trendradar.app.digest

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import kz.trendradar.app.MainActivity
import kz.trendradar.app.R
import kz.trendradar.app.TrendRadarApp
import kz.trendradar.app.domain.Digest
import kz.trendradar.app.domain.Outcome
import kz.trendradar.app.domain.Story

/** Лентаны фонда жаңартып, күннің топ-5 жазбасын хабарлама ретінде көрсетеді. */
class DigestWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repository = (applicationContext as TrendRadarApp).container.repository
        val refreshed = repository.refreshFeed() is Outcome.Success
        // Желі қатесінде бірнеше рет қайталаймыз, содан кейін кэштегі дерекпен шектелеміз.
        if (!refreshed && runAttemptCount < MAX_RETRIES) return Result.retry()

        val top = Digest.pick(repository.feed.first().stories, System.currentTimeMillis() / 1000)
        if (top.isNotEmpty()) show(top)
        return Result.success()
    }

    private fun show(stories: List<Story>) {
        val permitted = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
            applicationContext, Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!permitted) return

        val context = ContextCompat.getContextForLanguage(applicationContext)
        val manager = NotificationManagerCompat.from(applicationContext)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.digest), NotificationManager.IMPORTANCE_DEFAULT)
        )
        val open = PendingIntent.getActivity(
            applicationContext,
            0,
            Intent(applicationContext, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val lines = NotificationCompat.InboxStyle()
        stories.forEach { lines.addLine(it.title) }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL)
            .setSmallIcon(R.drawable.ic_radar)
            .setContentTitle(context.getString(R.string.digest_title))
            .setContentText(stories.first().title)
            .setStyle(lines)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    private companion object {
        const val CHANNEL = "digest"
        const val NOTIFICATION_ID = 1
        const val MAX_RETRIES = 2
    }
}
