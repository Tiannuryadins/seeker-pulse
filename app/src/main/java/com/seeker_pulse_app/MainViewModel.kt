package com.seeker_pulse_app

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import com.funkatronics.encoders.Base58
import com.seeker_pulse_app.data.CgApi
import com.seeker_pulse_app.data.PriceAlert
import com.seeker_pulse_app.data.SolHero
import com.seeker_pulse_app.data.Store
import com.seeker_pulse_app.data.TokenDetail
import com.seeker_pulse_app.data.TokenRow
import com.seeker_pulse_app.data.WalletSummary
import com.solanamobile.seekerconnect.DappIdentity
import com.solanamobile.seekerconnect.SeekerConnect
import com.solanamobile.seekerconnect.SeekerConnectConfig
import com.solanamobile.seekerconnect.SeekerConnectException
import com.solanamobile.seekerconnect.SeekerSignInPayload
import com.solanamobile.seekerconnect.android.MwaSeekerLink
import com.solanamobile.seekerconnect.android.SharedPreferencesAuthorizationCache
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class WalletUiState(
    val address: String? = null,
    val isLoading: Boolean = false,
    val message: String? = null,
    val signed: Boolean = false,
)

data class PulseState(
    val loading: Boolean = true,
    val hero: SolHero? = null,
    val trending: List<TokenRow> = emptyList(),
    val gainers: List<TokenRow> = emptyList(),
    val watchlist: List<TokenRow> = emptyList(),
    val alerts: List<PriceAlert> = emptyList(),
    val detail: TokenDetail? = null,
    val detailLoading: Boolean = false,
    val searchResults: List<TokenRow> = emptyList(),
    val searching: Boolean = false,
    val wallet: WalletSummary? = null,
    val walletLoading: Boolean = false,
    val watchAddress: String? = null,
    val error: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val dialogs = SeekerConnectDialogState()
    private val store = Store(application)

    private val seekerConnect = SeekerConnect(
        SeekerConnectConfig(
            identity = DappIdentity(
                "Seeker Pulse",
                "https://tiannuryadins.github.io/seeker-pulse-preview",
                "favicon.ico",
            ),
            chain = "solana:mainnet",
        ),
        MwaSeekerLink(application),
        SharedPreferencesAuthorizationCache(application),
        dialogs,
    )

    private val _walletState = MutableStateFlow(WalletUiState())
    val walletState: StateFlow<WalletUiState> = _walletState.asStateFlow()

    private val _pulse = MutableStateFlow(PulseState())
    val pulse: StateFlow<PulseState> = _pulse.asStateFlow()

    init {
        CgApi.proxyBase = store.proxyBase
        _pulse.update {
            it.copy(
                watchlist = store.watchlist(),
                alerts = store.alerts(),
                watchAddress = store.watchAddress,
            )
        }
        seekerConnect.authorization
            .onEach { authorization ->
                val addr = authorization?.accounts?.firstOrNull()?.address
                _walletState.update {
                    it.copy(address = addr, signed = if (addr == null) false else it.signed)
                }
                if (addr != null) loadWallet(addr)
            }
            .launchIn(viewModelScope)
        viewModelScope.launch { seekerConnect.restore() }
        refresh()
        store.watchAddress?.let { loadWallet(it) }
    }

    fun refresh() {
        viewModelScope.launch {
            _pulse.update { it.copy(loading = true, error = null) }
            val hero = CgApi.solHero()
            val trending = CgApi.trendingSolana()
            val markets = CgApi.solanaMarkets()
            val gainers = markets
                .filter { (it.change24h ?: 0.0) > 0 }
                .sortedByDescending { it.change24h }
                .take(5)
            _pulse.update {
                it.copy(
                    loading = false,
                    hero = hero ?: it.hero,
                    trending = trending.ifEmpty { it.trending },
                    gainers = gainers.ifEmpty { it.gainers },
                    error = if (hero == null && trending.isEmpty() && markets.isEmpty())
                        "Could not reach CoinGecko. Check connection and pull to retry." else null,
                )
            }
        }
    }

    fun openToken(row: TokenRow) {
        val mint = row.mint
        if (mint == null) {
            _pulse.update {
                it.copy(
                    detail = TokenDetail(
                        name = row.name, symbol = row.symbol, mint = row.coinId ?: "",
                        priceUsd = row.priceUsd, change24h = row.change24h,
                        liquidityUsd = row.liquidityUsd, poolAgeDays = row.poolAgeDays,
                        holders = null, marketCapUsd = row.marketCapUsd,
                        volume24hUsd = row.volume24hUsd, top10Pct = null,
                        mintAuthorityRevoked = null, freezeAuthorityRevoked = null,
                        imageUrl = row.imageUrl,
                    )
                )
            }
            return
        }
        scanMint(mint)
    }

    fun scanMint(raw: String) {
        val input = raw.trim()
        if (input.isBlank()) return
        // Full mint address -> scan directly. Anything else -> name search.
        val isMint = input.length >= 32 &&
            input.all { it in "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz" }
        if (!isMint) {
            viewModelScope.launch {
                _pulse.update { it.copy(searching = true, error = null) }
                val results = CgApi.searchTokens(input)
                _pulse.update {
                    it.copy(
                        searching = false,
                        searchResults = results,
                        error = if (results.isEmpty())
                            "No Solana token found for \"$input\"." else null,
                    )
                }
            }
            return
        }
        val mint = input
        viewModelScope.launch {
            _pulse.update { it.copy(detailLoading = true, error = null) }
            val detail = CgApi.tokenByMint(mint)
            _pulse.update {
                it.copy(
                    detailLoading = false,
                    detail = detail,
                    error = if (detail == null) "Token not found on CoinGecko onchain." else null,
                )
            }
        }
    }

    fun closeDetail() = _pulse.update { it.copy(detail = null) }

    fun toggleWatch(row: TokenRow) {
        val current = _pulse.value.watchlist
        val exists = current.any { it.symbol == row.symbol && it.mint == row.mint }
        val next = if (exists) current.filterNot { it.symbol == row.symbol && it.mint == row.mint }
        else current + row
        store.saveWatchlist(next)
        _pulse.update { it.copy(watchlist = next) }
    }

    fun addAlert(symbol: String, coinId: String?, mint: String?, above: Boolean, target: Double) {
        val alert = PriceAlert(
            id = UUID.randomUUID().toString(),
            symbol = symbol, coinId = coinId, mint = mint,
            above = above, targetUsd = target,
        )
        val next = _pulse.value.alerts + alert
        store.saveAlerts(next)
        _pulse.update { it.copy(alerts = next) }
    }

    fun toggleAlert(id: String) {
        val next = _pulse.value.alerts.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
        store.saveAlerts(next)
        _pulse.update { it.copy(alerts = next) }
    }

    fun deleteAlert(id: String) {
        val next = _pulse.value.alerts.filterNot { it.id == id }
        store.saveAlerts(next)
        _pulse.update { it.copy(alerts = next) }
    }

    fun watchAddress(address: String) {
        val addr = address.trim()
        if (addr.length < 32) {
            _pulse.update { it.copy(error = "Paste a full Solana wallet address.") }
            return
        }
        store.watchAddress = addr
        _pulse.update { it.copy(watchAddress = addr) }
        loadWallet(addr)
    }

    private fun loadWallet(address: String) {
        viewModelScope.launch {
            _pulse.update { it.copy(walletLoading = true) }
            val summary = CgApi.walletSummary(address)
            _pulse.update {
                it.copy(
                    walletLoading = false,
                    wallet = summary ?: it.wallet,
                    error = if (summary == null)
                        "Wallet holdings could not load yet. Pull Retry to try again."
                    else it.error,
                )
            }
        }
    }

    fun setProxyBase(url: String) {
        val clean = url.trim().trimEnd('/')
        store.proxyBase = clean
        CgApi.proxyBase = clean
        refresh()
        _pulse.value.watchAddress?.let { loadWallet(it) }
    }

    fun proxyBase(): String = store.proxyBase

    // ---- Wallet connect / sign (Mobile Wallet Adapter via Seeker Connect)
    fun connect(host: ComponentActivity) = host.lifecycleScope.launch {
        perform { seekerConnect.connect(host); null }
    }

    fun signMessage(host: ComponentActivity, message: String) = host.lifecycleScope.launch {
        perform {
            val address = checkNotNull(_walletState.value.address)
            // Some wallets (Phantom on Android) decline plain signMessages
            // over MWA; fall back to Sign In With Solana, which they accept.
            val signature = try {
                seekerConnect.signMessages(
                    host, listOf(address), listOf(message.encodeToByteArray())
                ).single()
            } catch (e: SeekerConnectException) {
                seekerConnect.signIn(
                    host,
                    SeekerSignInPayload(
                        domain = "tiannuryadins.github.io",
                        address = address,
                        statement = message,
                        uri = "https://tiannuryadins.github.io/seeker-pulse-preview",
                        version = "1",
                        chainId = "solana:mainnet",
                        nonce = UUID.randomUUID().toString().replace("-", "").take(16),
                    )
                ).signature
            }
            _walletState.update { it.copy(signed = true) }
            "Signed ✓ ${Base58.encodeToString(signature).take(16)}…"
        }
    }

    fun disconnect() = viewModelScope.launch {
        perform { seekerConnect.disconnect(); null }
    }

    private suspend fun perform(action: suspend () -> String?) {
        _walletState.update { it.copy(isLoading = true, message = null) }
        try {
            val message = action()
            _walletState.update { it.copy(message = message) }
        } catch (e: SeekerConnectException) {
            _walletState.update { it.copy(message = "Wallet: ${e.code}") }
        } finally {
            _walletState.update { it.copy(isLoading = false) }
        }
    }
}
