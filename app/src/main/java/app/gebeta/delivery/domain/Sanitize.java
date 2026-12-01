package app.gebeta.delivery.domain;

import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Port of sanitizeMediaUrl, maskPanSequences and isUnsafeSvgContent from src/domain/storage.ts.
 *
 * Notes on JS parity:
 * - JS \s is Unicode-aware; the WS class below lists the same code points JS treats as whitespace.
 * - JS $ (no m flag) only matches at the very end, so the patterns use \z.
 * - JS decodeURIComponent does not map '+' to space, so decodeUriComponent is hand-written.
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
    private static final Pattern SVG_DATA_URI = Pattern.compile(
            "^data:image/svg\\+xml((?:;[a-z0-9=+.-]+)*),(.*)\\z", Pattern.CASE_INSENSITIVE);
    private static final Pattern BASE64_META = Pattern.compile(";base64(?:\\z|;)", Pattern.CASE_INSENSITIVE);
    private static final Pattern BASE64_PAYLOAD = Pattern.compile("^[A-Za-z0-9+/=" + WS + "]+\\z");
    private static final Pattern HTTPS_URL = Pattern.compile(
            "^https://[^" + WS + "]+\\z", Pattern.CASE_INSENSITIVE);
    private static final Pattern RELATIVE_PATH = Pattern.compile("^/(?!/)[^" + WS + "]*\\z");
    private static final Pattern NUMERIC_ENTITY = Pattern.compile("&#(\\d+);?");
    private static final Pattern HEX_ENTITY = Pattern.compile("&#x([0-9a-f]+);?", Pattern.CASE_INSENSITIVE);
    private static final Pattern SCRIPT_TAG = Pattern.compile("<script", Pattern.CASE_INSENSITIVE);
    private static final Pattern EVENT_HANDLER = Pattern.compile("\\bon\\w+[" + WS + "]*=", Pattern.CASE_INSENSITIVE);
    private static final Pattern JS_SCHEME = Pattern.compile("javascript:", Pattern.CASE_INSENSITIVE);
    private static final Pattern CONTROL_OR_WS = Pattern.compile("[" + WS + "\\u0000-\\u001f]+");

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
     * Port of sanitizeMediaUrl. Returns "" when the value is rejected.
     * Pass allowSvgData=true for payment logos and other inline brand SVGs.
     */
    public static String sanitizeMediaUrl(String value, boolean allowSvgData, int maxLen) {
        if (value == null) return "";
        String trimmed = trim(value);
        if (trimmed.isEmpty()) return "";

        if (trimmed.length() > maxLen) return "";

        if (RASTER_DATA_URI.matcher(trimmed).find()) {
            return trimmed;
        }

        if (allowSvgData) {
            Matcher svg = SVG_DATA_URI.matcher(trimmed);
            if (svg.find()) {
                String meta = svg.group(1) == null ? "" : svg.group(1);
                String payload = svg.group(2) == null ? "" : svg.group(2);
                boolean isBase64 = BASE64_META.matcher(meta).find();
                String decoded = payload;
                if (isBase64) {
                    if (!BASE64_PAYLOAD.matcher(payload).find()) return "";
                    try {
                        byte[] bytes = Base64.getDecoder().decode(payload.replaceAll("[" + WS + "]+", ""));
                        decoded = new String(bytes, StandardCharsets.ISO_8859_1);
                    } catch (IllegalArgumentException e) {
                        return "";
                    }
                } else {
                    try {
                        decoded = decodeUriComponent(payload);
                    } catch (IllegalArgumentException e) {
                        decoded = payload;
                    }
                }
                if (isUnsafeSvgContent(trimmed, decoded)) return "";
                return trimmed;
            }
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

    /** sanitizeMediaUrl with the default 250000-character limit. */
    public static String sanitizeMediaUrl(String value) {
        return sanitizeMediaUrl(value, false, DEFAULT_MEDIA_URL_MAX_LEN);
    }

    static boolean isUnsafeSvgContent(String raw, String decoded) {
        String[] samples = {raw, decoded, decodeNumericEntities(decoded)};
        for (String sample : samples) {
            if (SCRIPT_TAG.matcher(sample).find()) return true;
            if (EVENT_HANDLER.matcher(sample).find()) return true;
            String compact = CONTROL_OR_WS.matcher(sample).replaceAll("");
            if (JS_SCHEME.matcher(sample).find() || JS_SCHEME.matcher(compact).find()) return true;
        }
        return false;
    }

    /** Port of decodeNumericEntities inside isUnsafeSvgContent (invalid codes become ""). */
    static String decodeNumericEntities(String s) {
        Matcher dec = NUMERIC_ENTITY.matcher(s);
        StringBuffer first = new StringBuffer();
        while (dec.find()) {
            dec.appendReplacement(first, Matcher.quoteReplacement(codePointOrEmpty(dec.group(1), 10)));
        }
        dec.appendTail(first);
        Matcher hex = HEX_ENTITY.matcher(first.toString());
        StringBuffer second = new StringBuffer();
        while (hex.find()) {
            hex.appendReplacement(second, Matcher.quoteReplacement(codePointOrEmpty(hex.group(1), 16)));
        }
        hex.appendTail(second);
        return second.toString();
    }

    private static String codePointOrEmpty(String digits, int radix) {
        try {
            long code = Long.parseLong(digits, radix);
            if (code > 0 && code <= 0x10ffff) {
                return new String(Character.toChars((int) code));
            }
        } catch (NumberFormatException ignored) {
            // JS parseInt/Number would yield a non-finite or huge value here; the TS returns ''.
        }
        return "";
    }

    /**
     * Minimal decodeURIComponent: percent-decodes as UTF-8 and throws IllegalArgumentException
     * on malformed input, the same signal the TS uses to fall back to the raw payload.
     */
    static String decodeUriComponent(String s) {
        if (s.indexOf('%') < 0) return s;
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c == '%') {
                if (i + 2 >= s.length()) {
                    throw new IllegalArgumentException("URI malformed");
                }
                int hi = Character.digit(s.charAt(i + 1), 16);
                int lo = Character.digit(s.charAt(i + 2), 16);
                if (hi < 0 || lo < 0) throw new IllegalArgumentException("URI malformed");
                out.write((hi << 4) | lo);
                i += 3;
            } else {
                int end = i + 1;
                if (Character.isHighSurrogate(c) && end < s.length()
                        && Character.isLowSurrogate(s.charAt(end))) {
                    end++;
                }
                byte[] utf8 = s.substring(i, end).getBytes(StandardCharsets.UTF_8);
                out.write(utf8, 0, utf8.length);
                i = end;
            }
        }
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(out.toByteArray()))
                    .toString();
        } catch (java.nio.charset.CharacterCodingException e) {
            throw new IllegalArgumentException("URI malformed", e);
        }
    }
}
