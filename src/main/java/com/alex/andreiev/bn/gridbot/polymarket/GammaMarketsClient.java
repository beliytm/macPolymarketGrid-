package com.alex.andreiev.bn.gridbot.polymarket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

/** Gamma API — market discovery and public search. */
public final class GammaMarketsClient {
    private static final ObjectMapper JSON = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    private final String host;
    private final ClobPublicClient clob;

    public GammaMarketsClient(String gammaHost, String clobHost) {
        this.host = gammaHost.endsWith("/") ? gammaHost.substring(0, gammaHost.length() - 1) : gammaHost;
        this.clob = new ClobPublicClient(clobHost);
    }

    /**
     * Активные рынки в порядке как на polymarket.com: по убыванию объёма за 24ч (Gamma {@code order=volume24hr},
     * {@code ascending=false}). Запрашиваем с запасом, т.к. часть записей отбрасывается (нет CLOB / order book).
     */
    public List<PolymarketMarketRow> listActiveMarkets(int limitOut) throws Exception {
        int fetchLimit = Math.min(500, Math.max(120, limitOut * 3));
        String q = "/markets?active=true&closed=false"
            + "&limit=" + fetchLimit
            + "&order=volume24hr&ascending=false";
        var req = HttpRequest.newBuilder(URI.create(host + q))
            .GET()
            .timeout(Duration.ofSeconds(30))
            .build();
        var res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() / 100 != 2) {
            throw new RuntimeException("Gamma markets HTTP " + res.statusCode() + ": " + res.body());
        }
        JsonNode arr = JSON.readTree(res.body());
        List<PolymarketMarketRow> out = new ArrayList<>();
        if (!arr.isArray()) {
            return out;
        }
        for (JsonNode m : arr) {
            tryParseMarket(m).ifPresent(row -> {
                out.add(row);
            });
            if (out.size() >= limitOut) {
                break;
            }
        }
        return out;
    }

    /**
     * Полнотекстовый поиск по всему каталогу (как на сайте): {@code GET /public-search}.
     * Разбирает рынки внутри {@code events[].markets[]}.
     */
    public List<PolymarketMarketRow> searchPublic(String query, int limitPerType) throws Exception {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        String enc = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8);
        String path = "/public-search?q=" + enc
            + "&limit_per_type=" + Math.min(50, Math.max(5, limitPerType))
            + "&search_profiles=false&search_tags=true&optimized=true";
        var req = HttpRequest.newBuilder(URI.create(host + path))
            .GET()
            .timeout(Duration.ofSeconds(30))
            .build();
        var res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() / 100 != 2) {
            throw new RuntimeException("Gamma public-search HTTP " + res.statusCode() + ": " + res.body());
        }
        JsonNode root = JSON.readTree(res.body());
        LinkedHashMap<String, PolymarketMarketRow> bySlug = new LinkedHashMap<>();
        JsonNode events = root.path("events");
        int slugFetches = 0;
        final int maxSlugHydration = Math.min(80, Math.max(32, limitPerType + 30));
        if (events.isArray()) {
            for (JsonNode ev : events) {
                JsonNode markets = ev.path("markets");
                if (markets.isArray()) {
                    for (JsonNode m : markets) {
                        Optional<PolymarketMarketRow> row = tryParseMarket(m);
                        if (row.isEmpty()) {
                            String slug = m.path("slug").asText("").trim();
                            if (!slug.isEmpty() && slugFetches < maxSlugHydration) {
                                row = fetchMarketBySlug(slug);
                                slugFetches++;
                            }
                        }
                        row.ifPresent(r -> bySlug.putIfAbsent(r.getSlug(), r));
                    }
                }
            }
        }
        return new ArrayList<>(bySlug.values());
    }

    /** Полная карточка рынка по slug (в ответе public-search часто нет {@code clobTokenIds}). */
    private Optional<PolymarketMarketRow> fetchMarketBySlug(String slug) throws Exception {
        if (slug == null || slug.isBlank()) {
            return Optional.empty();
        }
        String enc = URLEncoder.encode(slug.trim(), StandardCharsets.UTF_8);
        String q = "/markets?slug=" + enc + "&limit=1";
        var req = HttpRequest.newBuilder(URI.create(host + q))
            .GET()
            .timeout(Duration.ofSeconds(25))
            .build();
        var res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() / 100 != 2) {
            return Optional.empty();
        }
        JsonNode arr = JSON.readTree(res.body());
        if (!arr.isArray() || arr.isEmpty()) {
            return Optional.empty();
        }
        return tryParseMarket(arr.get(0));
    }

    private Optional<PolymarketMarketRow> tryParseMarket(JsonNode m) {
        if (m.path("closed").asBoolean(false)) {
            return Optional.empty();
        }
        if (!m.path("enableOrderBook").asBoolean(true)) {
            return Optional.empty();
        }
        JsonNode rawTok = m.get("clobTokenIds");
        if (rawTok == null || rawTok.isNull()) {
            return Optional.empty();
        }
        JsonNode tokens;
        try {
            tokens = rawTok.isTextual() ? JSON.readTree(rawTok.asText()) : rawTok;
        } catch (Exception e) {
            return Optional.empty();
        }
        if (!tokens.isArray() || tokens.size() < 2) {
            return Optional.empty();
        }
        String yes = tokens.get(0).asText();
        String no = tokens.get(1).asText();
        String tick;
        try {
            if (m.hasNonNull("orderPriceMinTickSize")) {
                String t = m.get("orderPriceMinTickSize").asText("").trim();
                tick = t.isEmpty() ? clob.getTickSize(yes) : t;
            } else {
                tick = clob.getTickSize(yes);
            }
        } catch (Exception e) {
            tick = "0.01";
        }
        boolean neg;
        if (m.has("negRisk") && !m.path("negRisk").isNull()) {
            neg = m.get("negRisk").asBoolean(false);
        } else {
            try {
                neg = clob.getNegRisk(yes);
            } catch (Exception e) {
                neg = false;
            }
        }
        return Optional.of(PolymarketMarketRow.builder()
            .slug(m.path("slug").asText())
            .question(m.path("question").asText(""))
            .conditionId(m.path("conditionId").asText(""))
            .yesTokenId(yes)
            .noTokenId(no)
            .tickSize(tick)
            .negRisk(neg)
            .startDateIso(dayFromGamma(m, false))
            .endDateIso(dayFromGamma(m, true))
            .build());
    }

    /** {@code yyyy-MM-dd} из {@code *DateIso} или из полного {@code *Date} (UTC). */
    private static String dayFromGamma(JsonNode m, boolean end) {
        String isoKey = end ? "endDateIso" : "startDateIso";
        if (m.hasNonNull(isoKey)) {
            String s = m.get(isoKey).asText("").trim();
            if (!s.isEmpty()) {
                return s.length() >= 10 ? s.substring(0, 10) : s;
            }
        }
        String dtKey = end ? "endDate" : "startDate";
        if (m.hasNonNull(dtKey)) {
            try {
                return Instant.parse(m.get(dtKey).asText()).atZone(ZoneOffset.UTC).toLocalDate().toString();
            } catch (Exception ignored) {
                return "";
            }
        }
        return "";
    }
}
