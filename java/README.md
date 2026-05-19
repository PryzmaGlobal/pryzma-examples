# Java example

Single-file Java sample that exercises the Pryzma API end-to-end: token acquisition, program creation, account creation, account listing with live TigerBeetle balances.

**Stdlib only** — uses `java.net.http.HttpClient`. No Maven, no Gradle, no third-party dependencies.

## Requirements

- JDK 17 or newer (uses text blocks and modern `HttpClient`).
- API credentials from the Pryzma console (Settings → API credentials → Create).

## Run

```sh
export PRYZMA_CLIENT_ID=<your client id>
export PRYZMA_CLIENT_SECRET=<your client secret>

java PryzmaApiSample.java
```

JDK 17+ supports running a single `.java` file directly without compilation — the JVM compiles in memory. For older JDKs:

```sh
javac PryzmaApiSample.java
java PryzmaApiSample
```

## What it does

1. **Token.** POSTs to the Cognito token endpoint with HTTP Basic auth (`client_id:client_secret` base64-encoded). Cognito returns a JWT good for 1 hour.
2. **Program.** Creates a Program named "Java SDK Smoke Program". Programs are scoped to your org and idempotent on `derivation_seed`.
3. **Account.** Creates an FBO Omnibus account in USD_GT under the program. The Pryzma Gateway creates a corresponding TigerBeetle account behind the scenes.
4. **List.** Reads the account list. Each entry includes a `balance_usd` field populated live from TigerBeetle (see the [TigerBeetle docs](https://tigerbeetle.com) for the ledger model).

## Required scopes

The API credential must have:

- `pryzma:programs.write`
- `pryzma:accounts.write`
- `pryzma:accounts.read`

Add `pryzma:transfers.write` if you also exercise `POST /v1/transfers`.

## Going further

This example deliberately keeps things minimal — no token caching, no JSON binding, no retry policy. For production code:

- **Cache the bearer JWT** until ~5 minutes before its `expires_in` (Cognito default is 3600s). Fetching a new token per request will burn rate budget at Cognito.
- **Use a real JSON binder** (Jackson, Gson, Moshi). The inline string-search in this example is fine for a smoke test, fragile for anything more.
- **Retry idempotently** on 5xx and network errors. The Pryzma API guarantees same-key replays within 24h return the cached response — your retry must use the **same** `Pryzma-Idempotency-Key`, not a fresh one.
- **Validate JWT expiry** before each call (decode the `exp` claim) so you don't waste a round-trip discovering it expired.
- **Handle 402 Payment Required** on transfers — that's the gateway telling you a TigerBeetle account-balance constraint was violated. Surface the body (it includes the shortfall amount) rather than retrying.

## Errors

All Pryzma error responses are JSON `{"error": "<code>", ...}`. Common codes:

| HTTP | code | Meaning |
|---|---|---|
| 400 | `invalid_body` | Body wasn't valid JSON or missed a required field |
| 400 | `cross_currency_unsupported` | Transfer's from/to accounts use different ledgers (USDC ↔ USD_GT etc.) |
| 400 | `transfer_code_not_inferrable` | The (from.type, to.type) pair isn't in the gateway's inference table |
| 401 | `unauthorized` | Missing/expired JWT |
| 403 | `insufficient_scope` | Token doesn't include the scope this endpoint requires |
| 402 | `insufficient_balance` | TigerBeetle rejected the transfer for balance reasons |
| 422 | `validation_failed` | A specific field failed validation; `field` and `message` say which |
| 422 | `idempotency_conflict` | Same key, different body (or vice versa) within the 24h window |
| 502 | `ledger_unavailable` | The Gateway couldn't reach TigerBeetle |

Switch on the `error` code, not the HTTP message — the message text is for humans.
