package com.alex.andreiev.bn.gridbot.polymarket;

import lombok.Builder;
import lombok.Value;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** One binary Polymarket market resolved from Gamma (YES + NO CLOB token ids). */
@Value
@Builder
public class PolymarketMarketRow {
    String slug;
    String question;
    String conditionId;
    String yesTokenId;
    String noTokenId;
    String tickSize;
    boolean negRisk;
    /** День начала по Gamma ({@code startDateIso}), {@code yyyy-MM-dd} или пусто. */
    @Builder.Default
    String startDateIso = "";
    /** День окончания / резолва по Gamma ({@code endDateIso} или из {@code endDate}), {@code yyyy-MM-dd} или пусто. */
    @Builder.Default
    String endDateIso = "";

    public String displayLabel() {
        String q = question == null ? "" : question;
        if (q.length() > 72) {
            q = q.substring(0, 69) + "...";
        }
        return slug + " | " + q;
    }

    /**
     * Поиск по вставленному с сайта тексту: полный вопрос и slug (без обрезки как в {@link #displayLabel()}).
     */
    public boolean matchesSearch(String rawQuery) {
        if (rawQuery == null || rawQuery.isBlank()) {
            return true;
        }
        String nq = normalizeForSearch(rawQuery);
        String hay = haystackForSearch();
        if (hay.contains(nq)) {
            return true;
        }
        if (CyrillicLatinSearchUtil.hasCyrillic(nq)) {
            String compact = nq.replace(" ", "");
            if (compact.length() >= 3 && compact.length() <= 32) {
                String tc = CyrillicLatinSearchUtil.latinFromCyrillicLoose(compact);
                if (tc.length() >= 3 && hay.contains(tc)) {
                    return true;
                }
            }
            for (String w : nq.split(" ")) {
                if (w.length() < 3 || !CyrillicLatinSearchUtil.hasCyrillic(w)) {
                    continue;
                }
                String tw = CyrillicLatinSearchUtil.latinFromCyrillicLoose(w);
                if (tw.length() >= 3 && hay.contains(tw)) {
                    return true;
                }
            }
        }
        if (!CyrillicLatinSearchUtil.hasCyrillic(nq)) {
            return false;
        }
        String lit = CyrillicLatinSearchUtil.latinFromCyrillicLoose(nq);
        if (lit.length() < 2) {
            return false;
        }
        if (hay.contains(lit)) {
            return true;
        }
        if (CyrillicLatinSearchUtil.latinPrefixMatchesToken(hay, lit)) {
            return true;
        }
        String hybrid = CyrillicLatinSearchUtil.hybridLatinForGammaSearch(rawQuery);
        if (hybrid.length() >= 2) {
            String hc = normalizeForSearch(hybrid).replace(" ", "");
            if (hc.length() >= 2 && hay.contains(hc)) {
                return true;
            }
        }
        String latinTok = CyrillicLatinSearchUtil.extractLatinSearchTokens(rawQuery);
        for (String piece : latinTok.split(" ")) {
            if (piece.length() >= 2 && hay.contains(piece)) {
                return true;
            }
        }
        return false;
    }

    private String haystackForSearch() {
        String q = question == null ? "" : question;
        String s = slug == null ? "" : slug;
        return normalizeForSearch(s + " " + q);
    }

    public static String normalizeForSearch(String s) {
        if (s == null) {
            return "";
        }
        String t = Normalizer.normalize(s, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        t = t.replace('\u2019', '\'')
            .replace('\u2018', '\'')
            .replace('\u201c', '"')
            .replace('\u201d', '"')
            .replace('\u00a0', ' ');
        t = t.replaceAll("\\s+", " ").trim();
        return t;
    }

    /**
     * Короткая подпись для UI: когда рынок «по календарю» Gamma (не гарантия ликвидности).
     */
    public String scheduleHintRu() {
        try {
            LocalDate end = parseDay(endDateIso);
            LocalDate start = parseDay(startDateIso);
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("ru"));
            if (start != null && end != null) {
                if (start.isAfter(end)) {
                    return "ориентир окончания: " + end.format(fmt) + " (Gamma)";
                }
                return "календарь Gamma: с " + start.format(fmt) + " по " + end.format(fmt);
            }
            if (end != null) {
                return "ориентир окончания: " + end.format(fmt) + " (Gamma)";
            }
            if (start != null) {
                return "старт по Gamma: " + start.format(fmt);
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    private static LocalDate parseDay(String isoDay) {
        if (isoDay == null || isoDay.isBlank()) {
            return null;
        }
        String s = isoDay.trim();
        if (s.length() >= 10) {
            s = s.substring(0, 10);
        }
        return LocalDate.parse(s);
    }
}
