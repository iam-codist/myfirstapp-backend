package com.myfirstapp.backend.service;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.net.http.HttpClient;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

final class ScorecardGoogleClient {
    private static final String TOKEN_URL = "https://oauth2.googleapis.com/token";
    private static final String SCOPE = "https://www.googleapis.com/auth/spreadsheets";
    private final RestClient http;
    private final String sheetUrl;
    private final String credentials;
    private final JsonMapper json;

    private String accessToken;
    private Instant tokenExpiresAt = Instant.EPOCH;

    ScorecardGoogleClient(String spreadsheetId, String credentials, JsonMapper json) {
        this.sheetUrl = "https://sheets.googleapis.com/v4/spreadsheets/" + spreadsheetId;
        this.credentials = credentials;
        this.json = json;
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(10));
        http = RestClient.builder().requestFactory(factory).build();
    }

    JsonNode roster() throws GeneralSecurityException, JOSEException {
        String token = accessToken();
        return http.get().uri(sheetUrl + "/values/{range}?valueRenderOption=FORMULA", "Scorecard!A5:M")
                .headers(headers -> headers.setBearerAuth(token))
                .retrieve().body(JsonNode.class).path("values");
    }

    void writeMarks(List<ScorecardSheetSync.ScoreWrite> writes) throws GeneralSecurityException, JOSEException {
        String token = accessToken();
        http.post().uri(sheetUrl + "/values:batchUpdate")
                .headers(headers -> headers.setBearerAuth(token))
                .body(Map.of("valueInputOption", "RAW", "data", writes))
                .retrieve().toBodilessEntity();
    }

    private String accessToken() throws GeneralSecurityException, JOSEException {
        Instant now = Instant.now();
        if (now.plusSeconds(60).isBefore(tokenExpiresAt)) {
            return accessToken;
        }

        JsonNode account = json.readTree(credentials);
        String keyText = account.path("private_key").asText()
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s+", "");
        var key = (RSAPrivateKey) KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(keyText)));
        var assertion = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256),
                new JWTClaimsSet.Builder()
                        .issuer(account.path("client_email").asText())
                        .audience(TOKEN_URL)
                        .claim("scope", SCOPE)
                        .issueTime(Date.from(now))
                        .expirationTime(Date.from(now.plusSeconds(300)))
                        .build());
        assertion.sign(new RSASSASigner(key));

        var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "urn:ietf:params:oauth:grant-type:jwt-bearer");
        form.add("assertion", assertion.serialize());
        JsonNode reply = http.post().uri(TOKEN_URL)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form)
                .retrieve().body(JsonNode.class);
        accessToken = reply.path("access_token").asText();
        if (accessToken.isBlank()) {
            throw new IllegalStateException("Google returned no access token");
        }
        tokenExpiresAt = now.plusSeconds(reply.path("expires_in").asLong(300));
        return accessToken;
    }
}
