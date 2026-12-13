package com.seeker_pulse_app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.seeker_pulse_app.data.CgApi
import com.seeker_pulse_app.data.Safety
import com.seeker_pulse_app.data.Store
import java.util.concurrent.TimeUnit

/** Background price-alert checker: CoinGecko price every ~15 minutes. */
class AlertWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val store = Store(applicationContext)
        CgApi.proxyBase = store.proxyBase
        val alerts = store.alerts().filter { it.enabled }
        if (alerts.isEmpty()) return Result.success()
        val remaining = store.alerts().toMutableList()
        for (alert in alerts) {
            val price = CgApi.priceOf(alert.coinId, alert.mint) ?: continue
            val triggered = if (alert.above) price >= alert.targetUsd else price <= alert.targetUsd
            if (triggered) {
                notify(
                    "${alert.symbol} alert triggered",
                    "${alert.symbol} is ${Safety.fmtUsd(price)} " +
                        "(${if (alert.above) "above" else "below"} ${Safety.fmtUsd(alert.targetUsd)}) · CoinGecko"
                )
                // One-shot: disable after firing so it doesn't spam.
                val idx = remaining.indexOfFirst { it.id == alert.id }
                if (idx >= 0) remaining[idx] = remaining[idx].copy(enabled = false)
            }
        }
        store.saveAlerts(remaining)
        return Result.success()
    }

    private fun notify(title: String, body: String) {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        val channelId = "price_alerts"
        manager.createNotificationChannel(
            NotificationChannel(channelId, "Price alerts", NotificationManager.IMPORTANCE_HIGH)
        )
        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(title.hashCode(), notification)
        } catch (_: SecurityException) {
            // Notification permission not granted yet.
        }
    }

    companion object {
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<AlertWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "seeker_pulse_alerts", ExistingPeriodicWorkPolicy.KEEP, request
            )
        }
    }
}
