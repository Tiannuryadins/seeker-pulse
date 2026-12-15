// Seeker Pulse — CoinGecko proxy (Cloudflare Worker, free tier)
// The Analyst API key lives ONLY as a Worker secret (CG_KEY), never in the APK.
// App calls: GET https://<worker>/api/v3/<path>?<query>
// Worker forwards to pro-api.coingecko.com with the key header.
// Only GET + an allowlist of read endpoints the app uses.

const ALLOW = [
  /^simple\/price$/,
  /^coins\/markets$/,
  /^coins\/[a-z0-9-]+$/,
  /^coins\/[a-z0-9-]+\/market_chart$/,
  /^search\/trending$/,
  /^onchain\/networks\/solana\/trending_pools$/,
  /^onchain\/search\/pools$/,
  /^onchain\/networks\/solana\/tokens\/[1-9A-HJ-NP-Za-km-z]{32,44}$/,
  /^onchain\/networks\/solana\/tokens\/[1-9A-HJ-NP-Za-km-z]{32,44}\/info$/,
  /^onchain\/networks\/solana\/tokens\/[1-9A-HJ-NP-Za-km-z]{32,44}\/pools$/,
  /^onchain\/networks\/solana\/pools\/[1-9A-HJ-NP-Za-km-z]{32,44}$/,
  /^onchain\/networks\/solana\/wallets\/[1-9A-HJ-NP-Za-km-z]{32,44}\/[a-z_]+$/,
  /^onchain\/wallets\/[1-9A-HJ-NP-Za-km-z]{32,44}\/(balances|pnl)$/,
];

export default {
  async fetch(req, env) {
    const url = new URL(req.url);
    if (req.method !== "GET") return new Response("method", { status: 405 });
    if (url.pathname === "/health") return Response.json({ ok: true, app: "seeker-pulse" });
    const m = url.pathname.match(/^\/api\/v3\/(.+)$/);
    if (!m || !ALLOW.some((r) => r.test(m[1]))) return new Response("not allowed", { status: 403 });
    const target = `https://pro-api.coingecko.com/api/v3/${m[1]}${url.search}`;
    const res = await fetch(target, {
      headers: { "x-cg-pro-api-key": env.CG_KEY, accept: "application/json" },
    });
    const body = await res.text();
    return new Response(body, {
      status: res.status,
      headers: { "content-type": "application/json", "cache-control": "public, max-age=20" },
    });
  },
};
