package com.seeker_pulse_app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Local persistence: watchlist, alerts, watch address, proxy override. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("seeker_pulse", Context.MODE_PRIVATE)

    var proxyBase: String
        get() = prefs.getString("proxy_base", CgApi.DEFAULT_PROXY_BASE) ?: CgApi.DEFAULT_PROXY_BASE
        set(v) = prefs.edit().putString("proxy_base", v).apply()

    var watchAddress: String?
        get() = prefs.getString("watch_address", null)
        set(v) = prefs.edit().putString("watch_address", v).apply()

    fun watchlist(): List<TokenRow> {
        val raw = prefs.getString("watchlist", "[]") ?: "[]"
        val arr = JSONArray(raw)
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            TokenRow(
                name = o.optString("name"),
                symbol = o.optString("symbol"),
                mint = o.optString("mint").ifBlank { null },
                coinId = o.optString("coinId").ifBlank { null },
                priceUsd = o.optDouble("price"),
                change24h = if (o.isNull("change")) null else o.optDouble("change"),
                liquidityUsd = if (o.isNull("liq")) null else o.optDouble("liq"),
                poolAgeDays = if (o.isNull("age")) null else o.optDouble("age"),
                volume24hUsd = if (o.isNull("vol")) null else o.optDouble("vol"),
                marketCapUsd = if (o.isNull("mcap")) null else o.optDouble("mcap"),
                imageUrl = o.optString("image").ifBlank { null },
            )
        }
    }

    fun saveWatchlist(rows: List<TokenRow>) {
        val arr = JSONArray()
        rows.forEach { r ->
            arr.put(JSONObject().apply {
                put("name", r.name); put("symbol", r.symbol)
                put("mint", r.mint ?: ""); put("coinId", r.coinId ?: "")
                put("price", r.priceUsd)
                put("change", r.change24h ?: JSONObject.NULL)
                put("liq", r.liquidityUsd ?: JSONObject.NULL)
                put("age", r.poolAgeDays ?: JSONObject.NULL)
                put("vol", r.volume24hUsd ?: JSONObject.NULL)
                put("mcap", r.marketCapUsd ?: JSONObject.NULL)
                put("image", r.imageUrl ?: "")
            })
        }
        prefs.edit().putString("watchlist", arr.toString()).apply()
    }

    fun alerts(): List<PriceAlert> {
        val raw = prefs.getString("alerts", "[]") ?: "[]"
        val arr = JSONArray(raw)
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            PriceAlert(
                id = o.optString("id"),
                symbol = o.optString("symbol"),
                coinId = o.optString("coinId").ifBlank { null },
                mint = o.optString("mint").ifBlank { null },
                above = o.optBoolean("above", true),
                targetUsd = o.optDouble("target"),
                enabled = o.optBoolean("enabled", true),
            )
        }
    }

    fun saveAlerts(alerts: List<PriceAlert>) {
        val arr = JSONArray()
        alerts.forEach { a ->
            arr.put(JSONObject().apply {
                put("id", a.id); put("symbol", a.symbol)
                put("coinId", a.coinId ?: ""); put("mint", a.mint ?: "")
                put("above", a.above); put("target", a.targetUsd)
                put("enabled", a.enabled)
            })
        }
        prefs.edit().putString("alerts", arr.toString()).apply()
    }
}
