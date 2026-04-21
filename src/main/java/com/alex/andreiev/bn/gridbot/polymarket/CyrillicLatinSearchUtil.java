package com.alex.andreiev.bn.gridbot.polymarket;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Поиск с кириллицей по англоязычным рынкам Polymarket: транслитерация, словарь спортивных терминов,
 * извлечение латинских имён команд из смешанного запроса, несколько вариантов для Gamma public-search.
 */
public final class CyrillicLatinSearchUtil {

    private static final Pattern ALPHA_NUM = Pattern.compile("[a-z0-9]+");
    private static final Pattern LATIN_TOKEN = Pattern.compile("[a-z]{2,}\\d*");

    private CyrillicLatinSearchUtil() {
    }

    public static boolean hasCyrillic(String s) {
        if (s == null || s.isEmpty()) {
            return false;
        }
        return s.codePoints().anyMatch(cp ->
            (cp >= 0x0400 && cp <= 0x04FF) || (cp >= 0x0500 && cp <= 0x052F));
    }

    /**
     * Запрос для HTTP public-search (одна строка): для латиницы — как есть; для кириллицы — гибрид
     * (словарь + транслит по словам). См. {@link #gammaDistinctQueries(String)} для полного поиска.
     */
    public static String effectiveLatinSearchQuery(String trimmedRaw) {
        if (trimmedRaw == null || trimmedRaw.isEmpty()) {
            return "";
        }
        String n = PolymarketMarketRow.normalizeForSearch(trimmedRaw);
        if (!hasCyrillic(n)) {
            return n;
        }
        String hybrid = hybridLatinForGammaSearch(trimmedRaw);
        if (hybrid.length() >= 2) {
            return hybrid;
        }
        return latinFromCyrillicLoose(n);
    }

    /**
     * Несколько запросов к Gamma (порядок важен: сначала самые информативные), без дубликатов.
     */
    public static List<String> gammaDistinctQueries(String trimmedRaw) {
        Set<String> seen = new LinkedHashSet<>();
        List<String> out = new ArrayList<>();
        if (trimmedRaw == null) {
            return out;
        }
        String q = trimmedRaw.trim();
        if (q.length() < 2) {
            return out;
        }
        String n = PolymarketMarketRow.normalizeForSearch(q);
        if (!hasCyrillic(n)) {
            addQuery(out, seen, n);
            return out;
        }
        String hybrid = hybridLatinForGammaSearch(q);
        addQuery(out, seen, hybrid);
        String latinTok = extractLatinSearchTokens(q);
        addQuery(out, seen, latinTok);
        int cyrillicWordQueries = 0;
        for (String w : n.split(" ")) {
            if (w.length() < 3 || !hasCyrillic(w)) {
                continue;
            }
            String tw = latinFromCyrillicLoose(w);
            if (tw.length() >= 3) {
                addQuery(out, seen, tw);
                if (++cyrillicWordQueries >= 5) {
                    break;
                }
            }
        }
        String trans = latinFromCyrillicLoose(n);
        addQuery(out, seen, trans);
        addQuery(out, seen, n);
        return out;
    }

    /** Есть ли хотя бы один запрос длиной ≥ 2 для удалённого поиска. */
    public static boolean gammaRemoteSearchEligible(String trimmedRaw) {
        for (String s : gammaDistinctQueries(trimmedRaw)) {
            if (s != null && s.length() >= 2) {
                return true;
            }
        }
        return false;
    }

    private static void addQuery(List<String> out, Set<String> seen, String candidate) {
        if (candidate == null || candidate.length() < 2) {
            return;
        }
        String t = candidate.trim();
        if (t.length() < 2) {
            return;
        }
        String key = PolymarketMarketRow.normalizeForSearch(t);
        if (key.isEmpty() || !seen.add(key)) {
            return;
        }
        out.add(t.length() > 200 ? t.substring(0, 200) : t);
        if (out.size() >= 10) {
            return;
        }
    }

    /**
     * Латинские токены из запроса (команды Suns, Thunder и т.д.) — отдельный запрос к Gamma.
     */
    public static String extractLatinSearchTokens(String trimmedRaw) {
        if (trimmedRaw == null || trimmedRaw.isBlank()) {
            return "";
        }
        String n = PolymarketMarketRow.normalizeForSearch(trimmedRaw);
        Matcher m = LATIN_TOKEN.matcher(n);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(m.group());
        }
        return sb.toString().trim();
    }

    /** Замена частых русских спортивных формулировок на англ. слова (до транслита). */
    static String applyRuSportsLexicon(String normalizedSingleSpaceLower) {
        String s = normalizedSingleSpaceLower;
        s = s.replaceAll("[?:.,!]", " ");
        s = PolymarketMarketRow.normalizeForSearch(s);
        s = s.replace("кто победит в серии", " ");
        s = s.replace("кто победит в сериях", " ");
        s = s.replace("кто выиграет в серии", " ");
        s = s.replace("кто победит", " ");
        s = s.replace("кто выиграет", " ");
        s = s.replace("плей-оффф", "playoff");
        s = s.replace("плейоффф", "playoff");
        s = s.replace("плей-офф", "playoff");
        s = s.replace("плейофф", "playoff");
        s = s.replace("плей офф", "playoff");
        s = s.replace("в серии", "series");
        s = s.replace("в сериях", "series");
        s = s.replace("серии", "series");
        s = s.replace("серия", "series");
        s = s.replace("нба", "nba");
        s = s.replace("млб", "mlb");
        s = s.replace("нхл", "nhl");
        s = s.replace("нфл", "nfl");
        s = s.replace("уефа", "uefa");
        return PolymarketMarketRow.normalizeForSearch(s);
    }

    /**
     * Подгонка под типичные заголовки Gamma (например «NBA Playoffs: Who Will Win Series? …»).
     */
    static String enrichGammaPlayoffQuery(String latinSpaceSeparated) {
        if (latinSpaceSeparated == null || latinSpaceSeparated.isBlank()) {
            return "";
        }
        String s = PolymarketMarketRow.normalizeForSearch(latinSpaceSeparated);
        if (s.contains("who will win")) {
            return s;
        }
        if (s.contains("nba") && (s.contains("playoff") || s.contains("series"))) {
            return PolymarketMarketRow.normalizeForSearch(s + " who will win series");
        }
        if (s.contains("nfl") && (s.contains("playoff") || s.contains("series"))) {
            return PolymarketMarketRow.normalizeForSearch(s + " who will win");
        }
        if (s.contains("nhl") && (s.contains("playoff") || s.contains("series"))) {
            return PolymarketMarketRow.normalizeForSearch(s + " who will win");
        }
        return s;
    }

    /**
     * Строка для Gamma: словарь + по словам — кириллица в латиницу, латиницу оставляем.
     */
    public static String hybridLatinForGammaSearch(String trimmedRaw) {
        if (trimmedRaw == null || trimmedRaw.isBlank()) {
            return "";
        }
        String n = PolymarketMarketRow.normalizeForSearch(trimmedRaw.trim());
        if (n.isEmpty()) {
            return "";
        }
        n = applyRuSportsLexicon(n);
        if (!hasCyrillic(n)) {
            return enrichGammaPlayoffQuery(n);
        }
        StringBuilder out = new StringBuilder();
        for (String tok : n.split(" ")) {
            if (tok.isEmpty()) {
                continue;
            }
            String part;
            if (hasCyrillic(tok)) {
                part = latinFromCyrillicLoose(tok);
            } else {
                part = tok;
            }
            if (part == null || part.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(part);
        }
        return enrichGammaPlayoffQuery(PolymarketMarketRow.normalizeForSearch(out.toString()));
    }

    /**
     * Транслитерация в латиницу (для префиксов и API). Уже в lower-case.
     */
    static String latinFromCyrillicLoose(String normalizedNfkcLower) {
        if (normalizedNfkcLower == null || normalizedNfkcLower.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        normalizedNfkcLower.codePoints().forEach(cp -> appendMapped(sb, cp));
        return PolymarketMarketRow.normalizeForSearch(sb.toString()).replace(" ", "");
    }

    private static void appendMapped(StringBuilder sb, int cp) {
        switch (cp) {
            case 'а' -> sb.append('a');
            case 'б' -> sb.append('b');
            case 'в' -> sb.append('v');
            case 'г' -> sb.append('g');
            case 'д' -> sb.append('d');
            case 'е', 'ё' -> sb.append('e');
            case 'ж' -> sb.append("zh");
            case 'з' -> sb.append('z');
            case 'и', 'й' -> sb.append('i');
            case 'к' -> sb.append('k');
            case 'л' -> sb.append('l');
            case 'м' -> sb.append('m');
            case 'н' -> sb.append('n');
            case 'о' -> sb.append('o');
            case 'п' -> sb.append('p');
            case 'р' -> sb.append('r');
            case 'с' -> sb.append('s');
            case 'т' -> sb.append('t');
            case 'у' -> sb.append('u');
            case 'ф' -> sb.append('f');
            case 'х' -> sb.append('h');
            case 'ц' -> sb.append("ts");
            case 'ч' -> sb.append("ch");
            case 'ш' -> sb.append("sh");
            case 'щ' -> sb.append("sch");
            case 'ъ', 'ь' -> { }
            case 'ы' -> sb.append('y');
            case 'э' -> sb.append('e');
            case 'ю' -> sb.append("yu");
            case 'я' -> sb.append("ya");
            case 'і', 'ї' -> sb.append('i');
            case 'є' -> sb.append("ye");
            case 'ґ' -> sb.append('g');
            default -> {
                if (cp >= 'a' && cp <= 'z' || cp >= '0' && cp <= '9') {
                    sb.appendCodePoint(cp);
                } else if (cp == ' ' || cp == '-' || cp == '_') {
                    sb.append(' ');
                }
            }
        }
    }

    static List<String> alphanumericTokens(String hayLowerAscii) {
        List<String> out = new ArrayList<>();
        Matcher m = ALPHA_NUM.matcher(hayLowerAscii);
        while (m.find()) {
            out.add(m.group());
        }
        return out;
    }

    /**
     * Латинский префикс транслита совпадает с началом любого токена (например bitk → bitcoin).
     */
    static boolean latinPrefixMatchesToken(String hayLowerAscii, String latinLower) {
        if (latinLower == null || latinLower.length() < 3) {
            return false;
        }
        List<String> toks = alphanumericTokens(hayLowerAscii);
        int max = Math.min(latinLower.length(), 10);
        for (int len = max; len >= 3; len--) {
            String pref = latinLower.substring(0, len);
            for (String w : toks) {
                if (w.startsWith(pref)) {
                    return true;
                }
            }
        }
        return false;
    }
}
