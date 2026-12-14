# Seeker Pulse

**Solana token pulse, in your pocket.** A native Android app for the Solana
Seeker that answers one question before you buy: *is this token safe enough?*

Built for the **Long Tail × CoinGecko — Seeker Mobile Apps** track on
Superteam Earn.

## Download the APK

**[⬇ seeker-pulse.apk](https://github.com/Tiannuryadins/seeker-pulse/releases/latest/download/seeker-pulse.apk)**
(GitHub Release `v1.0.0`, built by GitHub Actions from this repo)

Install on any Android phone (allow "install unknown apps" for your browser),
open the app, tap **Connect wallet** in the Wallet tab, approve in your
wallet app (Phantom / Solflare / Fake Wallet), then **Sign message to verify**.

## Screenshots

| Pulse + token search | Token safety detail |
| --- | --- |
| ![Pulse tab with SOL hero and BONK search results](docs/screenshot-pulse.jpg) | ![BONK safety detail: score 78, mint/freeze authority revoked](docs/screenshot-token-detail.jpg) |

## What it does

- **Pulse** — live SOL price, 24h move, market cap, volume and a market-mood
  gauge; trending Solana pools and top Solana-ecosystem gainers, each with a
  safety badge.
- **Scan before you buy** — paste any token mint address and get price,
  liquidity, pool age, holders, top-10 concentration, mint/freeze authority
  status and one **safety score (0–100)** with a plain-English checklist.
- **Watch** — watchlist + price alerts checked in the background every
  ~15 minutes with push notifications.
- **Wallet** — connect + sign via **Mobile Wallet Adapter** (Seeker Connect),
  or watch any address: holdings, total value, realized/unrealized PnL.
- **Seeker** — home-screen widget (SOL price + 24h move), Genesis Token
  perks note, proxy settings.

## How the CoinGecko API is used

CoinGecko is the app's only market-data source, attributed in-app wherever
data is shown ("Data by CoinGecko API"):

| Feature | CoinGecko endpoint |
|---|---|
| SOL hero price / cap / volume | `GET /simple/price?ids=solana&include_market_cap&include_24hr_vol&include_24hr_change` |
| SOL sparkline | `GET /coins/solana/market_chart?vs_currency=usd&days=1` |
| Trending on Solana | `GET /onchain/networks/solana/trending_pools?include=base_token` |
| Top gainers | `GET /coins/markets?category=solana-ecosystem&order=market_cap_desc` |
| Scan token | `GET /onchain/networks/solana/tokens/{mint}?include=top_pools` |
| Holders / authority | `GET /onchain/networks/solana/tokens/{mint}/info` |
| Wallet holdings | `GET /onchain/networks/solana/wallets/{address}/tokens` |
| Wallet PnL | `GET /onchain/networks/solana/wallets/{address}/pnl` |
| Price alerts | `GET /simple/price` + onchain token price |

The **safety score is our own computation** from CoinGecko onchain fields
(liquidity depth, pool age, holder count, top-10 concentration, mint/freeze
authority) — it is labelled as such in-app and is not a CoinGecko field.

### API key handling (no key in the APK)

The CoinGecko Analyst key **never ships in the APK**. Keyed calls go through
our own proxy (`proxy/worker.js`, a Cloudflare Worker): the app calls
`GET {proxy}/api/v3/<path>` and the worker adds the key server-side from a
secret, with an allowlist of the read endpoints above. If the proxy is
unreachable, the app falls back to CoinGecko's public keyless endpoints for
basic prices so the UI still shows live numbers.

## How Solana is used

- Started from the official template:
  `npx solana-mobile@latest create seeker-pulse-app -t kotlin-compose-minimal`
  (Kotlin + Jetpack Compose + Seeker Connect).
- **Wallet connect + sign via Mobile Wallet Adapter** through Seeker Connect
  (`com.solanamobile:seeker-connect`), mainnet-beta. Judges can install the
  APK and run connect/sign themselves with any MWA wallet (Fake Wallet works
  for testing).
- Native Android only — no wrapped web view. Home-screen widget included;
  dApp Store ready structure (publishing not required for this track).

## Build it yourself

Requirements: JDK 21, Android SDK (platform 36, build-tools 36+).

```bash
cp .env.example .env   # optional: your proxy URL (no CoinGecko key needed)
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Or just push to `main` — GitHub Actions (`.github/workflows/build.yml`)
builds the APK and publishes it to the `v1.0.0` release.

### Deploy the proxy (optional, for keyed onchain data)

1. Create a Cloudflare Worker and paste `proxy/worker.js`.
2. Add a secret named `CG_KEY` with your CoinGecko Analyst API key.
3. Deploy, then paste the worker URL into the app's **Seeker tab → CoinGecko
   proxy** (or set `DEFAULT_PROXY_BASE` in `data/CgApi.kt`).

## Project layout

```
app/src/main/java/com/seeker_pulse_app/
  MainActivity.kt        entry, tabs, notification permission
  MainViewModel.kt       wallet (MWA) + data state
  AlertWorker.kt         background price-alert checks (WorkManager)
  PulseWidgetProvider.kt home-screen widget
  data/CgApi.kt          CoinGecko API layer (proxy + public fallback)
  data/Safety.kt         safety-score computation
  data/Store.kt          watchlist / alerts / settings persistence
  ui/Screens.kt          Compose UI (Pulse / Watch / Wallet / Seeker)
proxy/worker.js          CoinGecko key proxy (Cloudflare Worker)
```

## License

MIT — see `LICENSE`.

Data by [CoinGecko API](https://www.coingecko.com/en/api). Built for Solana Seeker.
