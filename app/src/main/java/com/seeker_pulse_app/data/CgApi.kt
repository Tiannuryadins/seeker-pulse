package com.seeker_pulse_app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant

/**
 * CoinGecko data layer.
 *
 * The Analyst API key NEVER ships in the APK. All keyed calls go through our own
 * proxy (see /proxy/worker.js in the repo): the app calls
 *   GET {PROXY_BASE}/api/v3/<path>
 * and the proxy adds the key server-side. If the proxy is unreachable the app
 * falls back to CoinGecko's public keyless endpoints for basic price data so
 * the UI still shows live numbers (rate-limited, onchain fields unavailable).
 */
object CgApi {

    // Set to the deployed proxy origin, e.g. "https://seeker-pulse-proxy.<account>.workers.dev".
    // Overridable in-app (Seeker tab) and stored in SharedPreferences.
    const val DEFAULT_PROXY_BASE = "https://seeker-pulse-cg.tian-nuryadin.workers.dev"

    private const val PUBLIC_BASE = "https://api.coingecko.com/api/v3"

    @Volatile
    var proxyBase: String = DEFAULT_PROXY_BASE

    private suspend fun get(path: String): String? = withContext(Dispatchers.IO) {
        val bases = buildList {
            if (proxyBase.isNotBlank()) add(proxyBase.trimEnd('/') + "/api/v3")
            add(PUBLIC_BASE)
        }
        for (base in bases) {
            try {
                val conn = (URL("$base/$path").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12_000
                    readTimeout = 12_000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "SeekerPulse/1.0 (Android)")
                }
                if (conn.responseCode in 200..299) {
                    return@withContext conn.inputStream.bufferedReader().use { it.readText() }
                }
            } catch (_: Exception) {
                // try next base
            }
        }
        null
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    // ---- SOL hero -------------------------------------------------------
    suspend fun solHero(): SolHero? {
        val body = get(
            "simple/price?ids=solana&vs_currencies=usd&include_market_cap=true" +
                "&include_24hr_vol=true&include_24hr_change=true"
        ) ?: return null
        val sol = JSONObject(body).optJSONObject("solana") ?: return null
        val chart = get("coins/solana/market_chart?vs_currency=usd&days=1")
        val spark = mutableListOf<Double>()
        if (chart != null) {
            val prices = JSONObject(chart).optJSONArray("prices")
            if (prices != null) {
                val step = maxOf(1, prices.length() / 36)
                var i = 0
                while (i < prices.length()) {
                    prices.optJSONArray(i)?.optDouble(1)?.let { spark.add(it) }
                    i += step
                }
            }
        }
        return SolHero(
            priceUsd = sol.optDouble("usd"),
            change24h = sol.optDouble("usd_24h_change"),
            marketCapUsd = sol.optDouble("usd_market_cap"),
            volume24hUsd = sol.optDouble("usd_24h_vol"),
            sparkline = spark,
        )
    }

    // ---- Trending Solana pools (CoinGecko onchain) ----------------------
    suspend fun trendingSolana(): List<TokenRow> {
        val body = get("onchain/networks/solana/trending_pools?include=base_token") ?: return emptyList()
        val root = JSONObject(body)
        val included = root.optJSONArray("included")
        val tokens = mutableMapOf<String, JSONObject>()
        if (included != null) {
            for (i in 0 until included.length()) {
                val item = included.optJSONObject(i) ?: continue
                tokens[item.optString("id")] = item.optJSONObject("attributes") ?: JSONObject()
            }
        }
        val data = root.optJSONArray("data") ?: return emptyList()
        val rows = mutableListOf<TokenRow>()
        for (i in 0 until minOf(data.length(), 15)) {
            val pool = data.optJSONObject(i) ?: continue
            val attr = pool.optJSONObject("attributes") ?: continue
            val baseId = pool.optJSONObject("relationships")
                ?.optJSONObject("base_token")?.optJSONObject("data")?.optString("id")
            val tok = baseId?.let { tokens[it] }
            val name = tok?.optString("name")?.ifBlank { null }
                ?: attr.optString("name").substringBefore(" /").trim()
            val symbol = tok?.optString("symbol")?.ifBlank { null }
                ?: attr.optString("name").substringBefore(" /").trim()
            val mint = tok?.optString("address")?.ifBlank { null }
                ?: baseId?.substringAfter("_")
            val created = attr.optString("pool_created_at")
            val ageDays = try {
                if (created.isBlank()) null
                else (Instant.now().epochSecond - Instant.parse(created).epochSecond) / 86400.0
            } catch (_: Exception) { null }
            rows.add(
                TokenRow(
                    name = name,
                    symbol = symbol.uppercase(),
                    mint = mint,
                    priceUsd = attr.optString("base_token_price_usd").toDoubleOrNull() ?: 0.0,
                    change24h = attr.optJSONObject("price_change_percentage")
                        ?.optString("h24")?.toDoubleOrNull(),
                    liquidityUsd = attr.optString("reserve_in_usd").toDoubleOrNull(),
                    volume24hUsd = attr.optJSONObject("volume_usd")
                        ?.optString("h24")?.toDoubleOrNull(),
                    marketCapUsd = attr.optString("market_cap_usd").toDoubleOrNull()
                        ?: attr.optString("fdv_usd").toDoubleOrNull(),
                    poolAgeDays = ageDays,
                    imageUrl = tok?.optString("image_url")?.ifBlank { null },
                )
            )
        }
        return rows
    }

    // ---- Search tokens by name/symbol (e.g. BONK) -----------------------
    suspend fun searchTokens(query: String): List<TokenRow> {
        val body = get(
            "onchain/search/pools?query=${enc(query)}&network=solana&include=base_token"
        ) ?: return emptyList()
        val root = JSONObject(body)
        val included = root.optJSONArray("included")
        val tokens = mutableMapOf<String, JSONObject>()
        if (included != null) {
            for (i in 0 until included.length()) {
                val item = included.optJSONObject(i) ?: continue
                tokens[item.optString("id")] = item.optJSONObject("attributes") ?: JSONObject()
            }
        }
        val data = root.optJSONArray("data") ?: return emptyList()
        val byMint = linkedMapOf<String, TokenRow>()
        for (i in 0 until data.length()) {
            val pool = data.optJSONObject(i) ?: continue
            val attr = pool.optJSONObject("attributes") ?: continue
            val baseId = pool.optJSONObject("relationships")
                ?.optJSONObject("base_token")?.optJSONObject("data")?.optString("id")
            val tok = baseId?.let { tokens[it] }
            val mint = tok?.optString("address")?.ifBlank { null }
                ?: baseId?.substringAfter("_") ?: continue
            val created = attr.optString("pool_created_at")
            val ageDays = try {
                if (created.isBlank()) null
                else (Instant.now().epochSecond - Instant.parse(created).epochSecond) / 86400.0
            } catch (_: Exception) { null }
            val row = TokenRow(
                name = tok?.optString("name")?.ifBlank { null }
                    ?: attr.optString("name").substringBefore(" /").trim(),
                symbol = (tok?.optString("symbol")?.ifBlank { null }
                    ?: attr.optString("name").substringBefore(" /").trim()).uppercase(),
                mint = mint,
                priceUsd = attr.optString("base_token_price_usd").toDoubleOrNull() ?: 0.0,
                change24h = attr.optJSONObject("price_change_percentage")
                    ?.optString("h24")?.toDoubleOrNull(),
                liquidityUsd = attr.optString("reserve_in_usd").toDoubleOrNull(),
                volume24hUsd = attr.optJSONObject("volume_usd")
                    ?.optString("h24")?.toDoubleOrNull(),
                marketCapUsd = attr.optString("market_cap_usd").toDoubleOrNull()
                    ?: attr.optString("fdv_usd").toDoubleOrNull(),
                poolAgeDays = ageDays,
                imageUrl = tok?.optString("image_url")?.ifBlank { null },
            )
            val existing = byMint[mint]
            if (existing == null ||
                (row.liquidityUsd ?: 0.0) > (existing.liquidityUsd ?: 0.0)
            ) byMint[mint] = row
        }
        return byMint.values
            .sortedWith(
                compareByDescending<TokenRow> {
                    it.symbol.equals(query.trim(), true) || it.name.equals(query.trim(), true)
                }.thenByDescending { !it.imageUrl.isNullOrBlank() }
                    .thenByDescending { it.volume24hUsd ?: 0.0 }
                    .thenByDescending { it.marketCapUsd ?: 0.0 }
                    .thenByDescending { it.liquidityUsd ?: 0.0 }
            )
            .take(10)
    }

    // ---- Solana ecosystem markets (top gainers source) ------------------
    suspend fun solanaMarkets(perPage: Int = 30): List<TokenRow> {
        val body = get(
            "coins/markets?vs_currency=usd&category=solana-ecosystem&order=market_cap_desc" +
                "&per_page=$perPage&page=1&price_change_percentage=24h"
        ) ?: return emptyList()
        val arr = JSONArray(body)
        val rows = mutableListOf<TokenRow>()
        for (i in 0 until arr.length()) {
            val c = arr.optJSONObject(i) ?: continue
            rows.add(
                TokenRow(
                    name = c.optString("name"),
                    symbol = c.optString("symbol").uppercase(),
                    coinId = c.optString("id"),
                    priceUsd = c.optDouble("current_price"),
                    change24h = if (c.isNull("price_change_percentage_24h")) null
                    else c.optDouble("price_change_percentage_24h"),
                    volume24hUsd = c.optDouble("total_volume"),
                    marketCapUsd = c.optDouble("market_cap"),
                    imageUrl = c.optString("image").ifBlank { null },
                )
            )
        }
        return rows
    }

    // ---- Scan-before-you-buy: token by mint -----------------------------
    suspend fun tokenByMint(mint: String): TokenDetail? {
        val body = get("onchain/networks/solana/tokens/${enc(mint)}?include=top_pools")
        val infoBody = get("onchain/networks/solana/tokens/${enc(mint)}/info")
        if (body == null && infoBody == null) return null

        var name = "Unknown token"
        var symbol = "?"
        var price: Double? = null
        var change: Double? = null
        var liquidity: Double? = null
        var ageDays: Double? = null
        var mcap: Double? = null
        var vol: Double? = null
        var image: String? = null

        if (body != null) {
            val root = JSONObject(body)
            val attr = root.optJSONObject("data")?.optJSONObject("attributes")
            if (attr != null) {
                name = attr.optString("name").ifBlank { name }
                symbol = attr.optString("symbol").ifBlank { symbol }.uppercase()
                price = attr.optString("price_usd").toDoubleOrNull()
                mcap = attr.optString("market_cap_usd").toDoubleOrNull()
                    ?: attr.optString("fdv_usd").toDoubleOrNull()
                vol = attr.optJSONObject("volume_usd")?.optString("h24")?.toDoubleOrNull()
                image = attr.optString("image_url").ifBlank { null }
            }
            val included = root.optJSONArray("included")
            var bestReserve = -1.0
            if (included != null) {
                for (i in 0 until included.length()) {
                    val item = included.optJSONObject(i) ?: continue
                    if (item.optString("type") != "pool") continue
                    val pa = item.optJSONObject("attributes") ?: continue
                    val reserve = pa.optString("reserve_in_usd").toDoubleOrNull() ?: 0.0
                    if (reserve > bestReserve) {
                        bestReserve = reserve
                        liquidity = reserve
                        change = pa.optJSONObject("price_change_percentage")
                            ?.optString("h24")?.toDoubleOrNull()
                        val created = pa.optString("pool_created_at")
                        ageDays = try {
                            if (created.isBlank()) null
                            else (Instant.now().epochSecond - Instant.parse(created).epochSecond) / 86400.0
                        } catch (_: Exception) { null }
                    }
                }
            }
        }

        var holders: Long? = null
        var top10: Double? = null
        var mintRevoked: Boolean? = null
        var freezeRevoked: Boolean? = null
        if (infoBody != null) {
            val attr = JSONObject(infoBody).optJSONObject("data")?.optJSONObject("attributes")
            if (attr != null) {
                if (name == "Unknown token") name = attr.optString("name").ifBlank { name }
                if (symbol == "?") symbol = attr.optString("symbol").ifBlank { symbol }.uppercase()
                image = image ?: attr.optString("image_url").ifBlank { null }
                holders = attr.optJSONObject("holders")?.let {
                    if (it.isNull("count")) null else it.optLong("count")
                }
                val dist = attr.optJSONObject("holders")?.optJSONObject("distribution_percentage")
                if (dist != null) {
                    top10 = listOf("top_10").sumOf { dist.optString(it).toDoubleOrNull() ?: 0.0 }
                        .takeIf { it > 0 }
                }
                // CoinGecko token info exposes authority fields on some plans; treat
                // explicit null/false as revoked only when the field is present.
                if (attr.has("mint_authority")) {
                    mintRevoked = attr.isNull("mint_authority") ||
                        attr.optString("mint_authority").isBlank()
                }
                if (attr.has("freeze_authority")) {
                    freezeRevoked = attr.isNull("freeze_authority") ||
                        attr.optString("freeze_authority").isBlank()
                }
            }
        }

        // Ground truth for authorities: the mint account on Solana RPC.
        // (CoinGecko info fields can report stale authority values.)
        try {
            val rpc = withContext(Dispatchers.IO) {
                val conn = (URL("https://api.mainnet-beta.solana.com")
                    .openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                val payload = """{"jsonrpc":"2.0","id":1,"method":"getAccountInfo",""" +
                    """"params":["$mint",{"encoding":"jsonParsed"}]}"""
                conn.outputStream.use { it.write(payload.toByteArray()) }
                if (conn.responseCode in 200..299)
                    conn.inputStream.bufferedReader().use { it.readText() } else null
            }
            if (rpc != null) {
                val info = JSONObject(rpc).optJSONObject("result")
                    ?.optJSONObject("value")?.optJSONObject("data")
                    ?.optJSONObject("parsed")?.optJSONObject("info")
                if (info != null) {
                    if (info.has("mintAuthority"))
                        mintRevoked = info.isNull("mintAuthority")
                    if (info.has("freezeAuthority"))
                        freezeRevoked = info.isNull("freezeAuthority")
                }
            }
        } catch (_: Exception) {
            // keep CoinGecko-derived values
        }

        return TokenDetail(
            name = name, symbol = symbol, mint = mint,
            priceUsd = price, change24h = change, liquidityUsd = liquidity,
            poolAgeDays = ageDays, holders = holders, marketCapUsd = mcap,
            volume24hUsd = vol, top10Pct = top10,
            mintAuthorityRevoked = mintRevoked,
            freezeAuthorityRevoked = freezeRevoked,
            imageUrl = image,
        )
    }

    // ---- Wallet holdings + PnL (CoinGecko onchain wallet API) -----------
    // Correct endpoints (docs.coingecko.com/reference/wallet-token-balances,
    // wallet-pnl): GET onchain/wallets/{address}/balances?networks=solana and
    // GET onchain/wallets/{address}/pnl?networks=solana. The old
    // onchain/networks/solana/wallets/{address}/tokens|pnl paths 404.
    suspend fun walletSummary(address: String): WalletSummary? {
        val body = get("onchain/wallets/${enc(address)}/balances?networks=solana&value_usd_min=0.01")
            ?: return null
        val attr = JSONObject(body).optJSONObject("data")?.optJSONObject("attributes")
            ?: return null
        val balances = attr.optJSONArray("balances")
        val holdings = mutableListOf<Holding>()
        if (balances != null) {
            for (i in 0 until balances.length()) {
                val b = balances.optJSONObject(i) ?: continue
                val decimals = b.optInt("decimals", 0)
                val amount = b.optString("balance").toDoubleOrNull()
                    ?: b.optString("balance_raw").toDoubleOrNull()
                        ?.let { it / Math.pow(10.0, decimals.toDouble()) }
                    ?: 0.0
                val price = b.optString("price_usd").toDoubleOrNull() ?: 0.0
                val value = b.optString("value_usd").toDoubleOrNull() ?: amount * price
                if (amount == 0.0 && value < 0.01) continue
                holdings.add(
                    Holding(
                        name = b.optString("name").ifBlank { "Token" },
                        symbol = b.optString("symbol").ifBlank { "?" }.uppercase(),
                        amount = amount,
                        valueUsd = value,
                        change24h = b.optString("h24_price_change_percentage").toDoubleOrNull(),
                        mint = b.optString("address").ifBlank { null },
                        imageUrl = b.optString("image_url").ifBlank { null },
                    )
                )
            }
        }
        holdings.sortByDescending { it.valueUsd }
        val total = attr.optString("total_value_usd").toDoubleOrNull()
            ?: holdings.sumOf { it.valueUsd }

        var realized: Double? = null
        var unrealized: Double? = null
        val pnlBody = get("onchain/wallets/${enc(address)}/pnl?networks=solana")
        if (pnlBody != null) {
            val pa = JSONObject(pnlBody).optJSONObject("data")?.optJSONObject("attributes")
            if (pa != null) {
                realized = pa.optString("total_realized_pnl_usd").toDoubleOrNull()
                unrealized = pa.optString("total_unrealized_pnl_usd").toDoubleOrNull()
            }
        }
        return WalletSummary(address, total, realized, unrealized, holdings)
    }

    // ---- Price lookup for alerts ----------------------------------------
    suspend fun priceOf(coinId: String?, mint: String?): Double? {
        if (coinId != null) {
            val body = get("simple/price?ids=${enc(coinId)}&vs_currencies=usd")
            if (body != null) {
                val v = JSONObject(body).optJSONObject(coinId)?.optDouble("usd")
                if (v != null && v > 0) return v
            }
        }
        if (mint != null) {
            val body = get("onchain/networks/solana/tokens/${enc(mint)}")
            if (body != null) {
                val attr = JSONObject(body).optJSONObject("data")?.optJSONObject("attributes")
                return attr?.optString("price_usd")?.toDoubleOrNull()
            }
        }
        return null
    }
}
