package app.gebeta.delivery.domain;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Port of sanitizeMediaUrl and maskPanSequences from src/domain/storage.ts.
 *
 * SVG data URIs are rejected. The app never creates SVG media, and a regex denylist is not a safe
 * SVG sanitizer, so the TS branch for SVG is not ported.
 *
 * Notes on JS parity:
 * - JS \s is Unicode-aware; the WS class below lists the same code points JS treats as whitespace.
 * - JS $ (no m flag) only matches at the very end, so the patterns use \z.
 */
public final class Sanitize {

    public static final int DEFAULT_MEDIA_URL_MAX_LEN = 250000;

    /** Code points matched by JS \s (plus NUL..US handled separately where the TS does). */
    private static final String WS =
            "\\s\\u00a0\\u1680\\u2000-\\u200a\\u2028\\u2029\\u202f\\u205f\\u3000\\ufeff";

    private static final Pattern PAN_RUN = Pattern.compile("(?:[0-9][" + WS + "-]*){12,19}");
    private static final Pattern RASTER_DATA_URI = Pattern.compile(
            "^data:image/(?:png|jpeg|jpg|webp|gif|avif|bmp);base64,[A-Za-z0-9+/=]+\\z",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern HTTPS_URL = Pattern.compile(
            "^https://[^" + WS + "]+\\z", Pattern.CASE_INSENSITIVE);
    private static final Pattern RELATIVE_PATH = Pattern.compile("^/(?!/)[^" + WS + "]*\\z");

    private Sanitize() {
    }

    /** JS String.prototype.trim equivalent (strips the same set as WS plus nothing else). */
    public static String trim(String s) {
        if (s == null) return "";
        int start = 0;
        int end = s.length();
        while (start < end && isJsWhitespace(s.charAt(start))) start++;
        while (end > start && isJsWhitespace(s.charAt(end - 1))) end--;
        return s.substring(start, end);
    }

    private static boolean isJsWhitespace(char c) {
        switch (c) {
            case ' ': case '\t': case '\n': case '\r': case '\u000b': case '\f':
            case '\u00a0': case '\u1680': case '\u2028': case '\u2029':
            case '\u202f': case '\u205f': case '\u3000': case '\ufeff':
                return true;
            default:
                return c >= '\u2000' && c <= '\u200a';
        }
    }

    /** Port of maskPanSequences: 12..19 digit runs become "\u2022\u2022\u2022\u2022 last4". */
    public static String maskPanSequences(String value) {
        Matcher m = PAN_RUN.matcher(value);
        StringBuffer out = new StringBuffer();
        while (m.find()) {
            String match = m.group();
            String digits = match.replaceAll("[^0-9]", "");
            String replacement = digits.length() >= 12
                    ? "\u2022\u2022\u2022\u2022 " + digits.substring(digits.length() - 4)
                    : match;
            m.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(out);
        return out.toString();
    }

    /**
     * Port of sanitizeMediaUrl. Accepts raster data URIs (png, jpeg, webp, gif, avif, bmp), https
     * URLs and root-relative paths. Returns "" when the value is rejected or longer than
     * DEFAULT_MEDIA_URL_MAX_LEN.
     */
    public static String sanitizeMediaUrl(String value) {
        if (value == null) return "";
        String trimmed = trim(value);
        if (trimmed.isEmpty()) return "";

        if (trimmed.length() > DEFAULT_MEDIA_URL_MAX_LEN) return "";

        if (RASTER_DATA_URI.matcher(trimmed).find()) {
            return trimmed;
        }
        if (HTTPS_URL.matcher(trimmed).find()) {
            return trimmed;
        }
        if (trimmed.startsWith("/src/")) {
            return "";
        }
        if (RELATIVE_PATH.matcher(trimmed).find()) {
            return trimmed;
        }
        return "";
    }
}
