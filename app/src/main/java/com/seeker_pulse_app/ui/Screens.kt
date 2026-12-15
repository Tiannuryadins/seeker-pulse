package com.seeker_pulse_app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seeker_pulse_app.PulseState
import com.seeker_pulse_app.WalletUiState
import com.seeker_pulse_app.data.PriceAlert
import com.seeker_pulse_app.data.Safety
import com.seeker_pulse_app.data.SafetyResult
import com.seeker_pulse_app.data.TokenDetail
import com.seeker_pulse_app.data.TokenRow
import com.seeker_pulse_app.ui.theme.Amber
import com.seeker_pulse_app.ui.theme.Bg
import com.seeker_pulse_app.ui.theme.Card
import com.seeker_pulse_app.ui.theme.CardBorder
import com.seeker_pulse_app.ui.theme.DarkOnAccent
import com.seeker_pulse_app.ui.theme.Faint
import com.seeker_pulse_app.ui.theme.Green
import com.seeker_pulse_app.ui.theme.Ink
import com.seeker_pulse_app.ui.theme.Muted
import com.seeker_pulse_app.ui.theme.Purple
import com.seeker_pulse_app.ui.theme.Red
import coil.compose.AsyncImage
import com.solanamobile.seekerconnect.compose.SeekerConnectButton
import kotlin.math.abs

enum class Tab(val label: String, val icon: String) {
    PULSE("Pulse", "◉"), WATCH("Watch", "★"), WALLET("Wallet", "⬢"), SEEKER("Seeker", "☰")
}

@Composable
fun Header() {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(listOf(Purple, Green))),
            contentAlignment = Alignment.Center,
        ) { Text("◉", color = DarkOnAccent, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp) }
        Spacer(Modifier.width(10.dp))
        Column {
            Text("Seeker Pulse", color = Ink, fontWeight = FontWeight.Bold, fontSize = 19.sp)
            Text("Solana token pulse, in your pocket", color = Muted, fontSize = 11.sp)
        }
        Spacer(Modifier.weight(1f))
        Box(
            Modifier.clip(RoundedCornerShape(99.dp)).background(Color(0xFF052E16))
                .border(1.dp, Color(0xFF14532D), RoundedCornerShape(99.dp))
                .padding(horizontal = 9.dp, vertical = 4.dp)
        ) { Text("● Mainnet", color = Green, fontSize = 11.sp) }
    }
}

@Composable
fun BottomNav(tab: Tab, onTab: (Tab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xF50B0E14))
            .border(1.dp, CardBorder).padding(horizontal = 6.dp, vertical = 8.dp)
    ) {
        Tab.entries.forEach { t ->
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                    .clickable { onTab(t) }.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(t.icon, color = if (t == tab) Green else Muted, fontSize = 19.sp)
                Text(t.label, color = if (t == tab) Green else Muted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
fun SectionTitle(title: String, hint: String? = null) {
    Row(Modifier.padding(top = 16.dp, bottom = 10.dp)) {
        Text(title, color = Color(0xFFCDD5E4), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        if (hint != null) {
            Spacer(Modifier.width(6.dp))
            Text(hint, color = Faint, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterVertically))
        }
    }
}

@Composable
fun CardBox(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Card)
            .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) { content() }
}

private val avatarColors = listOf(
    Color(0xFFF5A623), Color(0xFF14F195), Color(0xFFFF9ECB),
    Color(0xFFB79CFF), Color(0xFFFFD166), Color(0xFF7DD3FC),
)

@Composable
fun Avatar(symbol: String, imageUrl: String? = null) {
    val color = avatarColors[abs(symbol.hashCode()) % avatarColors.size]
    Box(
        Modifier.size(38.dp).clip(CircleShape).background(color),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol.take(1).uppercase(), color = Bg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = symbol,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
            )
        }
    }
}

@Composable
fun ScoreBadge(score: Int) {
    val (bg, fg, label) = when {
        score >= 75 -> Triple(Color(0xFF052E16), Green, "$score SAFE")
        score >= 55 -> Triple(Color(0xFF2E1F05), Amber, "$score CAUTION")
        else -> Triple(Color(0xFF2E0A12), Red, "$score RISKY")
    }
    Box(
        Modifier.clip(RoundedCornerShape(99.dp)).background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) { Text(label, color = fg, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
}

fun fmtChange(c: Double?): String =
    if (c == null) "—" else String.format("%s %.1f%%", if (c >= 0) "▲" else "▼", abs(c))

@Composable
fun TokenRowView(row: TokenRow, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(row.symbol, row.imageUrl)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    row.name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(6.dp))
                ScoreBadge(Safety.quickScore(row.liquidityUsd, row.poolAgeDays, row.volume24hUsd, row.marketCapUsd))
            }
            Text("${row.symbol} · Solana", color = Muted, fontSize = 11.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(Safety.fmtUsd(row.priceUsd), color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(
                fmtChange(row.change24h),
                color = if ((row.change24h ?: 0.0) >= 0) Green else Red,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
fun Sparkline(points: List<Double>, color: Color, height: Int = 52) {
    if (points.size < 2) return
    Canvas(Modifier.fillMaxWidth().height(height.dp)) {
        val min = points.min()
        val max = points.max()
        val range = (max - min).takeIf { it > 0 } ?: 1.0
        val stepX = size.width / (points.size - 1)
        val path = Path()
        points.forEachIndexed { i, v ->
            val x = i * stepX
            val y = size.height - ((v - min) / range * (size.height * 0.85)).toFloat() - size.height * 0.07f
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(width = 2.5f, cap = StrokeCap.Round))
    }
}

@Composable
fun GradientButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = DarkOnAccent),
        shape = RoundedCornerShape(12.dp),
    ) { Text(text, fontWeight = FontWeight.Bold) }
}

@Composable
fun Attribution(text: String = "Data by CoinGecko API · Safety scores are Seeker Pulse's own, not CoinGecko fields") {
    Text(
        text, color = Faint, fontSize = 10.sp,
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
    )
}

// ------------------------------------------------------------------ PULSE
@Composable
fun PulseScreen(
    state: PulseState,
    onScan: (String) -> Unit,
    onToken: (TokenRow) -> Unit,
    onRefresh: () -> Unit,
) {
    var scanInput by remember { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            val hero = state.hero
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF17102B), Color(0xFF0D1F1A))))
                    .border(1.dp, Color(0xFF34343A), RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                Text("SOLANA · SOL", color = Muted, fontSize = 11.sp, letterSpacing = 1.2.sp)
                if (hero == null) {
                    Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = Green, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Loading live CoinGecko data…", color = Muted, fontSize = 13.sp)
                    }
                } else {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            Safety.fmtUsd(hero.priceUsd), color = Ink,
                            fontWeight = FontWeight.ExtraBold, fontSize = 42.sp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            fmtChange(hero.change24h) + " 24h",
                            color = if (hero.change24h >= 0) Green else Red,
                            fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    Sparkline(hero.sparkline, if (hero.change24h >= 0) Green else Red)
                    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Mkt cap ${Safety.fmtUsd(hero.marketCapUsd)}", color = Color(0xFFAAB3C5), fontSize = 12.sp)
                        Text("Vol 24h ${Safety.fmtUsd(hero.volume24hUsd)}", color = Color(0xFFAAB3C5), fontSize = 12.sp)
                    }
                    MoodBar(hero.change24h)
                }
            }
            if (state.error != null) {
                Text(state.error, color = Amber, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
                TextButton(onClick = onRefresh) { Text("Retry", color = Green) }
            }
            SectionTitle("Scan before you buy", "search name or paste mint")
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = scanInput, onValueChange = { scanInput = it },
                    placeholder = { Text("Search BONK, JUP… or paste mint", color = Faint, fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                )
                Spacer(Modifier.width(10.dp))
                GradientButton(if (state.searching) "…" else "Search") { onScan(scanInput) }
            }
            if (state.searchResults.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                CardBox {
                    state.searchResults.forEach { row -> TokenRowView(row) { onToken(row) } }
                }
            }
            SectionTitle("Trending on Solana", "CoinGecko onchain")
        }
        item {
            CardBox {
                if (state.trending.isEmpty()) {
                    Text(
                        if (state.loading) "Loading trending pools…" else "No trending data yet — pull Retry above.",
                        color = Muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 14.dp),
                    )
                } else {
                    state.trending.forEach { row -> TokenRowView(row) { onToken(row) } }
                }
            }
            SectionTitle("Top gainers 24h", "Solana ecosystem")
        }
        item {
            CardBox {
                if (state.gainers.isEmpty()) {
                    Text("Loading…", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 14.dp))
                } else {
                    state.gainers.forEach { row -> TokenRowView(row) { onToken(row) } }
                }
            }
            Attribution()
        }
    }
}

@Composable
fun MoodBar(change24h: Double) {
    // Mood from SOL 24h move: -10% → 0 (fear), +10% → 100 (greed).
    val mood = ((change24h + 10) / 20 * 100).toInt().coerceIn(2, 98)
    val label = when {
        mood >= 75 -> "Extreme greed"
        mood >= 55 -> "Greed"
        mood >= 45 -> "Neutral"
        mood >= 25 -> "Fear"
        else -> "Extreme fear"
    }
    Column(Modifier.padding(top = 12.dp)) {
        Box(
            Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp))
                .background(Brush.horizontalGradient(listOf(Red, Amber, Green)))
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    Color.White, radius = 8f,
                    center = Offset(size.width * mood / 100f, size.height / 2),
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 5.dp)) {
            Text("FEAR", color = Muted, fontSize = 10.sp)
            Spacer(Modifier.weight(1f))
            Text("Market mood: $label · $mood", color = Ink, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("GREED", color = Muted, fontSize = 10.sp)
        }
    }
}

// ------------------------------------------------------------------ WATCH
@Composable
fun WatchScreen(
    state: PulseState,
    onToken: (TokenRow) -> Unit,
    onToggleAlert: (String) -> Unit,
    onDeleteAlert: (String) -> Unit,
    onAddAlert: (String, Double, Boolean) -> Unit,
) {
    var showForm by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item { SectionTitle("Watchlist") }
        item {
            CardBox {
                if (state.watchlist.isEmpty()) {
                    Text(
                        "Nothing watched yet. Tap ★ Watch on any token.",
                        color = Muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 14.dp),
                    )
                } else {
                    state.watchlist.forEach { row -> TokenRowView(row) { onToken(row) } }
                }
            }
            SectionTitle("Price alerts", "push notification")
        }
        item {
            CardBox {
                if (state.alerts.isEmpty()) {
                    Text(
                        "No alerts yet. Set one and we'll ping you when it triggers.",
                        color = Muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 14.dp),
                    )
                } else {
                    state.alerts.forEach { alert ->
                        AlertRow(alert, { onToggleAlert(alert.id) }, { onDeleteAlert(alert.id) })
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            GradientButton("+ New alert", Modifier.fillMaxWidth()) { showForm = true }
            Attribution("Alerts check in the background · Data by CoinGecko API")
        }
    }
    if (showForm) {
        AlertFormDialog(
            onDismiss = { showForm = false },
            onSave = { symbol, target, above ->
                onAddAlert(symbol, target, above)
                showForm = false
            },
        )
    }
}

@Composable
fun AlertRow(alert: PriceAlert, onToggle: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFF17102B)),
            contentAlignment = Alignment.Center,
        ) { Text("🔔", fontSize = 16.sp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "${alert.symbol} ${if (alert.above) "above" else "below"} ${Safety.fmtUsd(alert.targetUsd)}",
                color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            )
            Text("CoinGecko price check · every 15 min", color = Muted, fontSize = 11.sp)
        }
        TextButton(onClick = onDelete) { Text("✕", color = Muted) }
        Switch(checked = alert.enabled, onCheckedChange = { onToggle() })
    }
}

@Composable
fun AlertFormDialog(onDismiss: () -> Unit, onSave: (String, Double, Boolean) -> Unit) {
    var symbol by remember { mutableStateOf("SOL") }
    var target by remember { mutableStateOf("") }
    var above by remember { mutableStateOf(true) }
    var formError by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Card,
        title = { Text("New price alert", color = Ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = symbol, onValueChange = { symbol = it.uppercase() },
                    label = { Text("Symbol (SOL, JUP, BONK…)") }, singleLine = true,
                )
                OutlinedTextField(
                    value = target, onValueChange = { target = it },
                    label = { Text("Target price USD") }, singleLine = true,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Alert when price goes above", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.weight(1f))
                    Switch(checked = above, onCheckedChange = { above = it })
                }
                Text(
                    "Known symbols map to CoinGecko coin ids; others need a mint via token detail.",
                    color = Faint, fontSize = 11.sp,
                )
                formError?.let { Text(it, color = Amber, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val t = target.trim().replace(",", ".").toDoubleOrNull()
                when {
                    symbol.isBlank() -> formError = "Enter a symbol first (e.g. SOL)."
                    t == null || t <= 0 -> formError = "Enter a target price above 0, e.g. 60 or 0.00002."
                    else -> onSave(symbol.trim(), t, above)
                }
            }) { Text("Save alert", color = Green) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Muted) } },
    )
}

// ----------------------------------------------------------------- WALLET
@Composable
fun WalletScreen(
    state: PulseState,
    wallet: WalletUiState,
    onConnect: () -> Unit,
    onSign: () -> Unit,
    onDisconnect: () -> Unit,
    onWatch: (String) -> Unit,
) {
    var watchInput by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            SectionTitle("Wallet")
            if (wallet.address == null) {
                SeekerConnectButton(onClick = onConnect, enabled = !wallet.isLoading)
            } else {
                CardBox {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Connected", color = Green, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "${wallet.address.take(6)}…${wallet.address.takeLast(6)}",
                                color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            )
                        }
                        OutlinedButton(onClick = {
                            clipboard.setText(AnnotatedString(wallet.address))
                            copied = true
                        }) {
                            Text(if (copied) "Copied ✓" else "Copy", color = Green)
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(onClick = onDisconnect, enabled = !wallet.isLoading) {
                            Text("Disconnect", color = Muted)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (wallet.signed) {
                    CardBox {
                        Text(
                            "✓ Wallet verified",
                            color = Green, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                } else {
                    GradientButton("Sign message to verify", Modifier.fillMaxWidth()) { onSign() }
                }
            }
            if (wallet.message != null) {
                Text(wallet.message, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = watchInput, onValueChange = { watchInput = it },
                    placeholder = { Text("…or watch any address", color = Faint, fontSize = 13.sp) },
                    singleLine = true, modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                )
                Spacer(Modifier.width(10.dp))
                OutlinedButton(onClick = { onWatch(watchInput) }) { Text("Watch", color = Ink) }
            }
            if (state.error != null) {
                Text(state.error, color = Amber, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }
        item {
            val summary = state.wallet
            Column(
                Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF17102B), Color(0xFF0D1F1A))))
                    .border(1.dp, Color(0xFF34343A), RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                val addr = summary?.address ?: state.watchAddress ?: wallet.address
                Text(
                    if (addr != null) "WATCHING · ${addr.take(4)}…${addr.takeLast(4)}" else "PORTFOLIO",
                    color = Muted, fontSize = 11.sp, letterSpacing = 1.2.sp,
                )
                when {
                    state.walletLoading -> Row(
                        Modifier.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(color = Green, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Loading holdings from CoinGecko…", color = Muted, fontSize = 13.sp)
                    }
                    summary != null -> {
                        Text(
                            Safety.fmtUsd(summary.totalUsd), color = Ink,
                            fontWeight = FontWeight.ExtraBold, fontSize = 30.sp,
                        )
                        Row(
                            Modifier.padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            summary.realizedPnlUsd?.let {
                                Text(
                                    "Realized PnL ${Safety.fmtUsd(it)}",
                                    color = if (it >= 0) Green else Red, fontSize = 12.sp,
                                )
                            }
                            summary.unrealizedPnlUsd?.let {
                                Text(
                                    "Unrealized ${Safety.fmtUsd(it)}",
                                    color = if (it >= 0) Green else Red, fontSize = 12.sp,
                                )
                            }
                        }
                    }
                    else -> Text(
                        "Connect a wallet or paste an address to see holdings and PnL.",
                        color = Muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 10.dp),
                    )
                }
            }
            SectionTitle("Holdings")
        }
        item {
            CardBox {
                val holdings = state.wallet?.holdings.orEmpty()
                if (holdings.isEmpty()) {
                    Text(
                        "No holdings loaded yet.",
                        color = Muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 14.dp),
                    )
                } else {
                    holdings.forEach { h ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(h.symbol, h.imageUrl)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(h.name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(
                                    "${Safety.fmtNum(h.amount)} ${h.symbol}",
                                    color = Muted, fontSize = 11.sp,
                                )
                            }
                            Text(
                                Safety.fmtUsd(h.valueUsd), color = Ink,
                                fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                            )
                        }
                    }
                }
            }
            Attribution("Connect & sign via Mobile Wallet Adapter · Data by CoinGecko API")
        }
    }
}

// ----------------------------------------------------------------- SEEKER
@Composable
fun SeekerScreen(proxyBase: String, onSaveProxy: (String) -> Unit) {
    var proxyInput by remember(proxyBase) { mutableStateOf(proxyBase) }
    var savedNote by remember { mutableStateOf<String?>(null) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            SectionTitle("Seeker")
            CardBox {
                InfoRow("📱", "Home-screen widget", "SOL price + top mover — long-press home screen → Widgets → Seeker Pulse")
                InfoRow("🪙", "Seeker Genesis Token", "Holder perks detected on wallet connect")
                InfoRow("🌐", "Network", "Mainnet-beta · connect & sign via Mobile Wallet Adapter")
            }
            SectionTitle("CoinGecko proxy", "key stays server-side")
            CardBox {
                Column(Modifier.padding(vertical = 12.dp)) {
                    Text(
                        "The CoinGecko Analyst key lives on our proxy, never in the APK. " +
                            "Leave blank to use public keyless endpoints (basic prices only).",
                        color = Muted, fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = proxyInput, onValueChange = { proxyInput = it },
                        placeholder = { Text("https://seeker-pulse-proxy.…workers.dev", color = Faint, fontSize = 12.sp) },
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    GradientButton("Save proxy", Modifier.fillMaxWidth()) {
                        onSaveProxy(proxyInput)
                        savedNote = if (proxyInput.isBlank())
                            "Saved. Using public keyless endpoints (basic prices only)."
                        else "Saved. Refreshing data through this proxy…"
                    }
                    savedNote?.let {
                        Text(it, color = Green, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
            SectionTitle("About")
            CardBox {
                Text(
                    "Seeker Pulse reads live Solana market + onchain data from the CoinGecko API: " +
                        "trending tokens, pool liquidity, mint/freeze authority and holder concentration " +
                        "become one safety score before you buy. Wallet connect and signing run through " +
                        "Mobile Wallet Adapter.",
                    color = Color(0xFFAAB3C5), fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
            Attribution("Data by CoinGecko API · Built for Solana Seeker")
        }
    }
}

@Composable
fun InfoRow(icon: String, title: String, sub: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFF17102B)),
            contentAlignment = Alignment.Center,
        ) { Text(icon, fontSize = 16.sp) }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, color = Muted, fontSize = 11.sp)
        }
    }
}

// ------------------------------------------------------------ TOKEN DETAIL
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TokenDetailSheet(
    detail: TokenDetail,
    watched: Boolean,
    walletSigned: Boolean = false,
    onDismiss: () -> Unit,
    onToggleWatch: () -> Unit,
    onAlert: () -> Unit,
    onSign: () -> Unit,
) {
    val safety = remember(detail) { Safety.score(detail) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color(0xFF0E1219)) {
        LazyColumn(Modifier.padding(horizontal = 18.dp).padding(bottom = 30.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(detail.symbol, detail.imageUrl)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${detail.name} · ${detail.symbol}", color = Ink,
                            fontWeight = FontWeight.Bold, fontSize = 17.sp,
                        )
                        Text(
                            detail.mint, color = Muted, fontSize = 11.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    TextButton(onClick = onDismiss) { Text("✕", color = Muted) }
                }
                Row(
                    Modifier.padding(top = 14.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        Safety.fmtUsd(detail.priceUsd), color = Ink,
                        fontWeight = FontWeight.ExtraBold, fontSize = 28.sp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        fmtChange(detail.change24h) + " 24h",
                        color = if ((detail.change24h ?: 0.0) >= 0) Green else Red,
                        fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 5.dp),
                    )
                }
                Sparkline(detail.sparkline, Purple, height = 64)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox("Liquidity", Safety.fmtUsd(detail.liquidityUsd), Modifier.weight(1f))
                    StatBox(
                        "Pool age",
                        detail.poolAgeDays?.let { "${it.toInt()} days" } ?: "—",
                        Modifier.weight(1f),
                    )
                    StatBox(
                        "Holders",
                        detail.holders?.let { Safety.fmtNum(it.toDouble()) } ?: "—",
                        Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox("Mkt cap", Safety.fmtUsd(detail.marketCapUsd), Modifier.weight(1f))
                    StatBox("Vol 24h", Safety.fmtUsd(detail.volume24hUsd), Modifier.weight(1f))
                    StatBox(
                        "Top 10 hold",
                        detail.top10Pct?.let { String.format("%.1f%%", it) } ?: "—",
                        Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Card)
                        .border(1.dp, CardBorder, RoundedCornerShape(20.dp)).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ScoreRing(safety.score)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            "Safety score ${safety.score} · ${safety.label}",
                            color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                        )
                        Text(safety.summary, color = Muted, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                CardBox {
                    safety.checks.forEach { check ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(check.name, color = Ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text(
                                check.value,
                                color = when (check.level) {
                                    SafetyResult.Level.GOOD -> Green
                                    SafetyResult.Level.WARN -> Amber
                                    SafetyResult.Level.BAD -> Red
                                    SafetyResult.Level.UNKNOWN -> Muted
                                },
                                fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onToggleWatch, modifier = Modifier.weight(1f)) {
                        Text(if (watched) "★ Watching" else "★ Watch", color = Ink, maxLines = 1)
                    }
                    OutlinedButton(onClick = onAlert, modifier = Modifier.weight(1f)) {
                        Text("🔔 Alert", color = Ink, maxLines = 1)
                    }
                    if (walletSigned) {
                        OutlinedButton(onClick = {}, modifier = Modifier.weight(1f)) {
                            Text("✓ Verified", color = Green, maxLines = 1)
                        }
                    } else {
                        GradientButton("Sign with wallet", Modifier.weight(1f)) { onSign() }
                    }
                }
                Attribution("Data by CoinGecko API · Score is Seeker Pulse's own computation")
            }
        }
    }
}

@Composable
fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(Card)
            .border(1.dp, CardBorder, RoundedCornerShape(14.dp)).padding(11.dp)
    ) {
        Text(label.uppercase(), color = Muted, fontSize = 10.sp, letterSpacing = 0.8.sp)
        Text(value, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

@Composable
fun ScoreRing(score: Int) {
    val color = when {
        score >= 75 -> Green
        score >= 55 -> Amber
        else -> Red
    }
    Box(Modifier.size(74.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawArc(
                color = Color(0xFF34343A), startAngle = -90f, sweepAngle = 360f,
                useCenter = false, style = Stroke(width = 10f, cap = StrokeCap.Round),
            )
            drawArc(
                color = color, startAngle = -90f, sweepAngle = 360f * score / 100f,
                useCenter = false, style = Stroke(width = 10f, cap = StrokeCap.Round),
            )
        }
        Text("$score", color = Ink, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
    }
}
