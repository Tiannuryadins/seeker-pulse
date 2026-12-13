package com.seeker_pulse_app.data

data class SolHero(
    val priceUsd: Double,
    val change24h: Double,
    val marketCapUsd: Double,
    val volume24hUsd: Double,
    val sparkline: List<Double> = emptyList(),
)

data class TokenRow(
    val name: String,
    val symbol: String,
    val mint: String? = null,
    val coinId: String? = null,
    val priceUsd: Double,
    val change24h: Double? = null,
    val liquidityUsd: Double? = null,
    val volume24hUsd: Double? = null,
    val marketCapUsd: Double? = null,
    val poolAgeDays: Double? = null,
    val imageUrl: String? = null,
)

data class TokenDetail(
    val name: String,
    val symbol: String,
    val mint: String,
    val priceUsd: Double?,
    val change24h: Double?,
    val liquidityUsd: Double?,
    val poolAgeDays: Double?,
    val holders: Long?,
    val marketCapUsd: Double?,
    val volume24hUsd: Double?,
    val top10Pct: Double?,
    val mintAuthorityRevoked: Boolean?,
    val freezeAuthorityRevoked: Boolean?,
    val imageUrl: String?,
    val sparkline: List<Double> = emptyList(),
)

data class Holding(
    val name: String,
    val symbol: String,
    val amount: Double,
    val valueUsd: Double,
    val change24h: Double? = null,
    val mint: String? = null,
    val imageUrl: String? = null,
)

data class WalletSummary(
    val address: String,
    val totalUsd: Double,
    val realizedPnlUsd: Double?,
    val unrealizedPnlUsd: Double?,
    val holdings: List<Holding>,
)

data class PriceAlert(
    val id: String,
    val symbol: String,
    val coinId: String?,
    val mint: String?,
    val above: Boolean,
    val targetUsd: Double,
    val enabled: Boolean = true,
)
