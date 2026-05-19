// PryzmaApiSample.java
//
// End-to-end sample exercising the Pryzma Gateway from a Java 17+ client.
// Requires no third-party dependencies — stdlib only.
//
//   $ export PRYZMA_CLIENT_ID=<from Console → Settings → API credentials>
//   $ export PRYZMA_CLIENT_SECRET=<one-time secret shown at creation>
//   $ java PryzmaApiSample.java
//
// What it does:
//   1. Exchanges client_id/secret for a bearer JWT at Cognito's
//      /oauth2/token endpoint (client_credentials grant).
//   2. Creates a program (idempotent on derivation_seed).
//   3. Creates an FBO Omnibus account under that program.
//   4. Lists accounts and prints each balance (live from TigerBeetle).
//
// Scopes required on the API credential:
//   pryzma:programs.write pryzma:accounts.write pryzma:accounts.read
//   (add pryzma:transfers.write if you also exercise POST /v1/transfers)
//
// See README.md for the full list of error codes and production tips.

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

public final class PryzmaApiSample {

    private static final String COGNITO_TOKEN_URL =
        "https://pryzma-dev-client.auth.us-east-1.amazoncognito.com/oauth2/token";

    private static final String API_BASE = "https://api-dev.pryzma.global";

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    public static void main(String[] args) throws Exception {
        String clientId     = requireEnv("PRYZMA_CLIENT_ID");
        String clientSecret = requireEnv("PRYZMA_CLIENT_SECRET");

        // ---- 1. Token ------------------------------------------------------
        String accessToken = fetchAccessToken(clientId, clientSecret);
        System.out.println("got bearer token (" + accessToken.length() + " chars)");

        // ---- 2. Create a program -------------------------------------------
        String programBody = """
            { "name": "Java SDK Smoke Program" }
            """;
        String programResp = post("/v1/programs", accessToken, programBody);
        System.out.println("program created: " + programResp);
        String programId = extractStringField(programResp, "id");

        // ---- 3. Create an FBO Omnibus account under the program ------------
        String accountBody = """
            {
              "type": "fbo_omnibus",
              "currency": "USD_GT",
              "program_id": "%s",
              "display_name": "Java smoke · FBO"
            }
            """.formatted(programId);
        String accountResp = post("/v1/accounts", accessToken, accountBody);
        System.out.println("account created: " + accountResp);

        // ---- 4. List accounts; balance_usd is live from TigerBeetle --------
        String listResp = get("/v1/accounts", accessToken);
        System.out.println("accounts list: " + listResp);
    }

    // ----------------------------------------------------------------------
    // HTTP helpers
    // ----------------------------------------------------------------------

    private static String fetchAccessToken(String clientId, String secret) throws Exception {
        String creds = Base64.getEncoder().encodeToString(
            (clientId + ":" + secret).getBytes(StandardCharsets.UTF_8));

        // Scope is optional for client_credentials when the app client has
        // only one allowed scope, but explicit is safer.
        String form = "grant_type=client_credentials"
            + "&scope=" + URLEncoder.encode(
                "pryzma:programs.write pryzma:accounts.write pryzma:accounts.read",
                StandardCharsets.UTF_8);

        HttpRequest req = HttpRequest.newBuilder(URI.create(COGNITO_TOKEN_URL))
            .header("Authorization", "Basic " + creds)
            .header("Content-Type",  "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(form))
            .build();

        HttpResponse<String> resp = HTTP.send(req, BodyHandlers.ofString());
        if (resp.statusCode() != 200) {
            throw new RuntimeException("token endpoint " + resp.statusCode()
                + ": " + resp.body());
        }
        return extractStringField(resp.body(), "access_token");
    }

    private static String post(String path, String bearer, String json) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(API_BASE + path))
            .header("Authorization",          "Bearer " + bearer)
            .header("Content-Type",           "application/json")
            .header("Pryzma-Idempotency-Key", UUID.randomUUID().toString())
            .POST(HttpRequest.BodyPublishers.ofString(json))
            .build();

        HttpResponse<String> resp = HTTP.send(req, BodyHandlers.ofString());
        if (resp.statusCode() / 100 != 2) {
            throw new RuntimeException("POST " + path + " → " + resp.statusCode()
                + ": " + resp.body());
        }
        return resp.body();
    }

    private static String get(String path, String bearer) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(API_BASE + path))
            .header("Authorization", "Bearer " + bearer)
            .GET()
            .build();

        HttpResponse<String> resp = HTTP.send(req, BodyHandlers.ofString());
        if (resp.statusCode() / 100 != 2) {
            throw new RuntimeException("GET " + path + " → " + resp.statusCode()
                + ": " + resp.body());
        }
        return resp.body();
    }

    // Tiny JSON field extractor — keeps the sample stdlib-only. For real
    // integrations use Jackson / Gson / your framework's JSON binding.
    private static String extractStringField(String json, String field) {
        String needle = "\"" + field + "\":";
        int i = json.indexOf(needle);
        if (i < 0) throw new RuntimeException("missing field " + field + " in " + json);
        int q1 = json.indexOf('"', i + needle.length());
        int q2 = json.indexOf('"', q1 + 1);
        return json.substring(q1 + 1, q2);
    }

    private static String requireEnv(String name) {
        String v = System.getenv(name);
        if (v == null || v.isBlank()) {
            throw new RuntimeException("missing env " + name);
        }
        return v;
    }
}
