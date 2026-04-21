package com.alex.andreiev.bn.gridbot.polymarket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Public CLOB HTTP endpoints (no auth). */
public final class ClobPublicClient {
    private static final ObjectMapper JSON = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    private final String host;

    public ClobPublicClient(String host) {
        this.host = host.endsWith("/") ? host.substring(0, host.length() - 1) : host;
    }

    public double getMidpoint(String tokenId) throws Exception {
        String enc = URLEncoder.encode(tokenId, StandardCharsets.UTF_8);
        var req = HttpRequest.newBuilder(URI.create(host + "/midpoint?token_id=" + enc))
            .GET()
            .timeout(Duration.ofSeconds(20))
            .build();
        var res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() / 100 != 2) {
            throw new RuntimeException("CLOB midpoint HTTP " + res.statusCode() + ": " + res.body());
        }
        JsonNode n = JSON.readTree(res.body());
        if (n.has("mid") && !n.get("mid").isNull()) {
            JsonNode m = n.get("mid");
            // CLOB отдаёт mid строкой ("0.275") — через BigDecimal без потери точности на границах уровней.
            if (m.isTextual()) {
                String s = m.asText().trim();
                if (!s.isEmpty()) {
                    return new BigDecimal(s).doubleValue();
                }
            }
            return m.asDouble();
        }
        return Double.parseDouble(res.body().trim());
    }

    public String getTickSize(String tokenId) throws Exception {
        String enc = URLEncoder.encode(tokenId, StandardCharsets.UTF_8);
        var req = HttpRequest.newBuilder(URI.create(host + "/tick-size?token_id=" + enc))
            .GET()
            .timeout(Duration.ofSeconds(20))
            .build();
        var res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() / 100 != 2) {
            throw new RuntimeException("CLOB tick-size HTTP " + res.statusCode() + ": " + res.body());
        }
        JsonNode n = JSON.readTree(res.body());
        return n.get("minimum_tick_size").asText();
    }

    public boolean getNegRisk(String tokenId) throws Exception {
        String enc = URLEncoder.encode(tokenId, StandardCharsets.UTF_8);
        var req = HttpRequest.newBuilder(URI.create(host + "/neg-risk?token_id=" + enc))
            .GET()
            .timeout(Duration.ofSeconds(20))
            .build();
        var res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() / 100 != 2) {
            throw new RuntimeException("CLOB neg-risk HTTP " + res.statusCode() + ": " + res.body());
        }
        JsonNode n = JSON.readTree(res.body());
        return n.path("neg_risk").asBoolean(false);
    }
}
