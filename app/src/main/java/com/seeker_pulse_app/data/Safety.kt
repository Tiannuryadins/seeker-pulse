package com.seeker_pulse_app.data

import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Seeker Pulse safety score (0–100). Our own computation from CoinGecko
 * onchain fields — NOT a CoinGecko field. Unknown inputs score neutral-low
 * and are reported as "unknown" in the checklist instead of guessed.
 */
data class SafetyResult(
    val score: Int,
    val label: String,
    val summary: String,
    val checks: List<Check>,
) {
    data class Check(val name: String, val value: String, val level: Level)
    enum class Level { GOOD, WARN, BAD, UNKNOWN }
}

object Safety {

    fun score(d: TokenDetail): SafetyResult {
        var pts = 0.0
        var max = 0.0
        val checks = mutableListOf<SafetyResult.Check>()

        // Liquidity depth (25)
        max += 25
        val liq = d.liquidityUsd
        when {
            liq == null -> checks += chk("Liquidity", "Unknown", SafetyResult.Level.UNKNOWN)
            liq >= 1_000_000 -> { pts += 25; checks += chk("Liquidity", fmtUsd(liq), SafetyResult.Level.GOOD) }
            liq >= 250_000 -> { pts += 20; checks += chk("Liquidity", fmtUsd(liq), SafetyResult.Level.GOOD) }
            liq >= 50_000 -> { pts += 13; checks += chk("Liquidity", fmtUsd(liq), SafetyResult.Level.WARN) }
            liq >= 10_000 -> { pts += 6; checks += chk("Liquidity", fmtUsd(liq), SafetyResult.Level.WARN) }
            else -> { pts += 1; checks += chk("Liquidity", fmtUsd(liq), SafetyResult.Level.BAD) }
        }

        // Pool age (20)
        max += 20
        val age = d.poolAgeDays
        when {
            age == null -> checks += chk("Pool age", "Unknown", SafetyResult.Level.UNKNOWN)
            age >= 180 -> { pts += 20; checks += chk("Pool age", "${age.roundToInt()} days", SafetyResult.Level.GOOD) }
            age >= 30 -> { pts += 15; checks += chk("Pool age", "${age.roundToInt()} days", SafetyResult.Level.GOOD) }
            age >= 7 -> { pts += 9; checks += chk("Pool age", "${age.roundToInt()} days", SafetyResult.Level.WARN) }
            age >= 1 -> { pts += 4; checks += chk("Pool age", "${age.roundToInt()} days", SafetyResult.Level.WARN) }
            else -> { pts += 1; checks += chk("Pool age", "Under a day", SafetyResult.Level.BAD) }
        }

        // Holders (15)
        max += 15
        val holders = d.holders
        when {
            holders == null -> checks += chk("Holders", "Unknown", SafetyResult.Level.UNKNOWN)
            holders >= 50_000 -> { pts += 15; checks += chk("Holders", fmtNum(holders.toDouble()), SafetyResult.Level.GOOD) }
            holders >= 5_000 -> { pts += 11; checks += chk("Holders", fmtNum(holders.toDouble()), SafetyResult.Level.GOOD) }
            holders >= 500 -> { pts += 7; checks += chk("Holders", fmtNum(holders.toDouble()), SafetyResult.Level.WARN) }
            holders >= 100 -> { pts += 3; checks += chk("Holders", fmtNum(holders.toDouble()), SafetyResult.Level.WARN) }
            else -> { pts += 1; checks += chk("Holders", fmtNum(holders.toDouble()), SafetyResult.Level.BAD) }
        }

        // Top-10 concentration (15)
        max += 15
        val top10 = d.top10Pct
        when {
            top10 == null -> checks += chk("Top 10 hold", "Unknown", SafetyResult.Level.UNKNOWN)
            top10 <= 20 -> { pts += 15; checks += chk("Top 10 hold", pct(top10), SafetyResult.Level.GOOD) }
            top10 <= 35 -> { pts += 10; checks += chk("Top 10 hold", pct(top10), SafetyResult.Level.WARN) }
            top10 <= 50 -> { pts += 5; checks += chk("Top 10 hold", pct(top10), SafetyResult.Level.WARN) }
            else -> { pts += 1; checks += chk("Top 10 hold", pct(top10), SafetyResult.Level.BAD) }
        }

        // Mint authority (15)
        max += 15
        when (d.mintAuthorityRevoked) {
            true -> { pts += 15; checks += chk("Mint authority", "Revoked ✓", SafetyResult.Level.GOOD) }
            false -> { pts += 0; checks += chk("Mint authority", "Still active ✕", SafetyResult.Level.BAD) }
            null -> { pts += 5; checks += chk("Mint authority", "Unknown", SafetyResult.Level.UNKNOWN) }
        }

        // Freeze authority (10)
        max += 10
        when (d.freezeAuthorityRevoked) {
            true -> { pts += 10; checks += chk("Freeze authority", "Revoked ✓", SafetyResult.Level.GOOD) }
            false -> { pts += 0; checks += chk("Freeze authority", "Still active ✕", SafetyResult.Level.BAD) }
            null -> { pts += 3; checks += chk("Freeze authority", "Unknown", SafetyResult.Level.UNKNOWN) }
        }

        val score = (pts / max * 100).roundToInt().coerceIn(0, 100)
        val label = when {
            score >= 75 -> "Looks healthy"
            score >= 55 -> "Caution"
            else -> "High risk"
        }
        val summary = when {
            score >= 75 -> "Deep liquidity and an established pool. Still volatile — size your position."
            score >= 55 -> "Some healthy signals, some gaps. Check the list below before buying."
            else -> "Thin or brand-new pool with concentrated holders. Most rugs look like this."
        }
        return SafetyResult(score, label, summary, checks)
    }

    /** Quick badge score for list rows from partial fields. */
    fun quickScore(liquidityUsd: Double?, poolAgeDays: Double?, volume24hUsd: Double?, marketCapUsd: Double? = null): Int {
        var s = 30.0
        val liq = liquidityUsd ?: marketCapUsd?.let { it / 20.0 }
        if (liq != null && liq > 0) {
            s += (ln(liq) - ln(1_000.0)).coerceIn(0.0, 9.0) * 4.5
        }
        if (poolAgeDays != null) {
            s += when {
                poolAgeDays >= 180 -> 18.0
                poolAgeDays >= 30 -> 13.0
                poolAgeDays >= 7 -> 8.0
                poolAgeDays >= 1 -> 3.0
                else -> 0.0
            }
        }
        if (volume24hUsd != null && liq != null && liq > 0) {
            val ratio = volume24hUsd / liq
            if (ratio in 0.05..3.0) s += 6.0
        }
        return s.roundToInt().coerceIn(1, 99)
    }

    private fun chk(n: String, v: String, l: SafetyResult.Level) = SafetyResult.Check(n, v, l)
    private fun pct(v: Double) = String.format("%.1f%%", v)

    fun fmtUsd(v: Double?): String {
        if (v == null) return "—"
        val loc = java.util.Locale.US
        return when {
            v == 0.0 -> "$0.00"
            v >= 1e9 -> String.format(loc, "$%.2fB", v / 1e9)
            v >= 1e6 -> String.format(loc, "$%.2fM", v / 1e6)
            v >= 1e3 -> String.format(loc, "$%.1fK", v / 1e3)
            v >= 1 -> String.format(loc, "$%.2f", v)
            v >= 0.01 -> String.format(loc, "$%.4f", v)
            else -> String.format(loc, "$%.7f", v)
        }
    }

    fun fmtNum(v: Double): String = when {
        v >= 1e6 -> String.format("%.2fM", v / 1e6)
        v >= 1e3 -> String.format("%.1fK", v / 1e3)
        else -> v.roundToInt().toString()
    }
}
