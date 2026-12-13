package com.seeker_pulse_app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.seeker_pulse_app.data.CgApi
import com.seeker_pulse_app.data.Safety
import com.seeker_pulse_app.data.Store
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Home-screen widget: SOL price + 24h move, refreshed from CoinGecko. */
class PulseWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val store = Store(context)
        CgApi.proxyBase = store.proxyBase
        CoroutineScope(Dispatchers.IO).launch {
            val hero = CgApi.solHero()
            ids.forEach { id ->
                val views = RemoteViews(context.packageName, R.layout.widget_pulse)
                if (hero != null) {
                    views.setTextViewText(R.id.widget_price, Safety.fmtUsd(hero.priceUsd))
                    val sign = if (hero.change24h >= 0) "▲" else "▼"
                    views.setTextViewText(
                        R.id.widget_change,
                        "SOL $sign ${String.format("%.1f", kotlin.math.abs(hero.change24h))}% 24h · CoinGecko"
                    )
                } else {
                    views.setTextViewText(R.id.widget_price, "Seeker Pulse")
                    views.setTextViewText(R.id.widget_change, "Tap to load live data")
                }
                val intent = Intent(context, MainActivity::class.java)
                val pending = PendingIntent.getActivity(
                    context, 0, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_root, pending)
                manager.updateAppWidget(id, views)
            }
        }
    }
}
