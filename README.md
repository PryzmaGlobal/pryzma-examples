# Pryzma API examples

Runnable sample code for the [Pryzma](https://pryzma.global) developer API. Each subdirectory is a self-contained example in one language with its own README and run instructions.

```
.
├── java/        Java 17+ — stdlib HttpClient, no third-party deps
└── (more languages welcome — open a PR)
```

## What's Pryzma?

Pryzma is a stablecoin orchestration platform. Your application interacts with a REST API using ordinary USD operations; Pryzma handles stablecoin custody (Paxos), wallet management (Fordefi), and on-chain settlement. You don't touch stablecoins, wallets, or chains directly.

| Resource | URL |
|---|---|
| Developer docs | https://docs-dev.pryzma.global |
| API (sandbox) | https://api-dev.pryzma.global |
| API Explorer (Scalar, "Try it" enabled) | https://console.pryzma.global/api-explorer |
| OpenAPI spec | https://docs-dev.pryzma.global/openapi.yaml |

## Getting credentials

Sample code calls the Pryzma API with an OAuth 2.0 Cognito-issued bearer token. To obtain credentials:

1. Log in to the [Pryzma operator console](https://console.pryzma.global).
2. Navigate to **Settings → API credentials**.
3. Click **Create credential**, pick a display name and scopes, save.
4. **Copy the client secret immediately — it is only shown once.**

The credential is a `(client_id, client_secret)` pair. Your application exchanges it at Cognito's `/oauth2/token` endpoint for a 1-hour bearer JWT (`grant_type=client_credentials`). The bearer JWT goes in the `Authorization` header on each Pryzma API call.

Token endpoint (sandbox):
```
https://pryzma-dev-client.auth.us-east-1.amazoncognito.com/oauth2/token
```

## Testing the API Explorer

The console's **API Explorer** at https://console.pryzma.global/api-explorer renders the Pryzma OpenAPI spec with [Scalar](https://github.com/scalar/scalar). It is the fastest way to learn the API surface and try requests interactively before writing code.

To test a request:

1. Open the API Explorer.
2. Pick an endpoint in the left navigation (e.g. **Accounts → Create or adopt an account**).
3. Click the **Test request** panel on the right.
4. Paste a bearer JWT into the **Authorization** field (`Bearer <jwt>`).
5. Edit the request body if needed; the explorer pre-fills a valid example from the schema.
6. Click **Send**. The response, headers, and timing show inline.

A few practical tips:

- The explorer also renders **auto-generated code snippets** in Java, curl, Go, Python, JavaScript, and others. Switch language with the dropdown above the request body. These are good starting points but not idiomatic — see this repo for hand-written, runnable examples.
- All mutating endpoints (`POST`, `PATCH`, `DELETE`) require a `Pryzma-Idempotency-Key` header. The explorer leaves it blank by default; **enter a UUID** or your call will return `422 idempotency_key_required`.
- Replays within 24h with the same key return the cached response. Use a fresh UUID per logical operation.

## Conventions

All examples in this repo follow the same patterns:

- **No third-party HTTP-client dependencies** unless they're idiomatic for the language. Java uses `java.net.http.HttpClient` (stdlib). Where third-party deps are unavoidable (TLS clients in some ecosystems) they are declared in the example's own build file.
- **No JSON-binding dependency** unless the example specifically demonstrates DTO modeling. The basic examples parse responses with minimal string operations so a developer reading the code sees the wire format directly.
- **Idempotency keys are fresh UUIDs per logical operation.** Retries should reuse the same key.
- **Token caching is left as an exercise** in the basic examples. Production code should cache the JWT until ~5 minutes before `expires_in`.
- **Examples target the dev/sandbox environment.** Production base URLs ship when prod is online.

## Contributing

Pull requests for new languages welcome — Python, Node.js, Go, Ruby, PHP, .NET, Kotlin, Swift, Rust, etc. Match the conventions above and include a per-language README with run instructions and required environment variables.

## License

MIT. See [LICENSE](./LICENSE).
