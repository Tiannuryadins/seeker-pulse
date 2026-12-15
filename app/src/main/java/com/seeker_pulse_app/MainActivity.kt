package com.seeker_pulse_app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seeker_pulse_app.data.TokenRow
import com.seeker_pulse_app.ui.BottomNav
import com.seeker_pulse_app.ui.Header
import com.seeker_pulse_app.ui.PulseScreen
import com.seeker_pulse_app.ui.SeekerScreen
import com.seeker_pulse_app.ui.Tab
import com.seeker_pulse_app.ui.TokenDetailSheet
import com.seeker_pulse_app.ui.WalletScreen
import com.seeker_pulse_app.ui.WatchScreen
import com.seeker_pulse_app.ui.theme.Bg
import com.seeker_pulse_app.ui.theme.Green
import com.seeker_pulse_app.ui.theme.SeekerPulseAppTheme
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogs

/** Well-known Solana symbols → CoinGecko coin ids for price alerts. */
val KNOWN_COIN_IDS = mapOf(
    "SOL" to "solana", "JUP" to "jupiter-exchange-solana", "BONK" to "bonk",
    "WIF" to "dogwifhat", "PYTH" to "pyth-network", "RENDER" to "render-token",
    "RAY" to "raydium", "ORCA" to "orca", "USDC" to "usd-coin", "USDT" to "tether",
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 7
            )
        }
        AlertWorker.schedule(this)
        setContent {
            SeekerPulseAppTheme {
                val viewModel: MainViewModel = viewModel()
                AppRoot(viewModel, this)
                SeekerConnectDialogs(viewModel.dialogs)
            }
        }
    }
}

@Composable
fun AppRoot(viewModel: MainViewModel, activity: ComponentActivity) {
    var tab by remember { mutableStateOf(Tab.PULSE) }
    val pulse by viewModel.pulse.collectAsStateWithLifecycle()
    val wallet by viewModel.walletState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = Bg,
        topBar = { Header() },
        bottomBar = { BottomNav(tab) { tab = it } },
    ) { padding ->
        Box(Modifier.fillMaxSize().background(Bg).padding(padding)) {
            when (tab) {
                Tab.PULSE -> PulseScreen(
                    state = pulse,
                    onScan = { viewModel.scanMint(it) },
                    onToken = { viewModel.openToken(it) },
                    onRefresh = { viewModel.refresh() },
                )
                Tab.WATCH -> WatchScreen(
                    state = pulse,
                    onToken = { viewModel.openToken(it) },
                    onToggleAlert = { viewModel.toggleAlert(it) },
                    onDeleteAlert = { viewModel.deleteAlert(it) },
                    onAddAlert = { symbol, target, above ->
                        viewModel.addAlert(symbol, KNOWN_COIN_IDS[symbol], null, above, target)
                    },
                )
                Tab.WALLET -> WalletScreen(
                    state = pulse,
                    wallet = wallet,
                    onConnect = { viewModel.connect(activity) },
                    onSign = {
                        viewModel.signMessage(
                            activity,
                            "Seeker Pulse: I verify this wallet is mine. No transaction, no transfer."
                        )
                    },
                    onDisconnect = { viewModel.disconnect() },
                    onWatch = { viewModel.watchAddress(it) },
                )
                Tab.SEEKER -> SeekerScreen(
                    proxyBase = viewModel.proxyBase(),
                    onSaveProxy = { viewModel.setProxyBase(it) },
                )
            }
            if (pulse.detailLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Green)
                }
            }
        }
    }

    pulse.detail?.let { detail ->
        val watched = pulse.watchlist.any { it.symbol == detail.symbol && it.mint == detail.mint }
        TokenDetailSheet(
            detail = detail,
            watched = watched,
            walletSigned = wallet.signed,
            onDismiss = { viewModel.closeDetail() },
            onToggleWatch = {
                viewModel.toggleWatch(
                    TokenRow(
                        name = detail.name, symbol = detail.symbol, mint = detail.mint,
                        priceUsd = detail.priceUsd ?: 0.0, change24h = detail.change24h,
                        liquidityUsd = detail.liquidityUsd, poolAgeDays = detail.poolAgeDays,
                        volume24hUsd = detail.volume24hUsd, marketCapUsd = detail.marketCapUsd,
                        imageUrl = detail.imageUrl,
                    )
                )
            },
            onAlert = {
                val price = detail.priceUsd ?: 0.0
                if (price > 0) viewModel.addAlert(
                    detail.symbol, KNOWN_COIN_IDS[detail.symbol],
                    detail.mint.takeIf { it.length >= 32 },
                    above = true, target = price * 1.1,
                )
                viewModel.closeDetail()
                tab = Tab.WATCH
            },
            onSign = {
                viewModel.closeDetail()
                tab = Tab.WALLET
                if (wallet.address != null) {
                    viewModel.signMessage(
                        activity,
                        "Seeker Pulse scan: ${detail.symbol} (${detail.mint}) reviewed before buying."
                    )
                } else {
                    viewModel.connect(activity)
                }
            },
        )
    }
}
