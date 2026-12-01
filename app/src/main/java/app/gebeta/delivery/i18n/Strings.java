package app.gebeta.delivery.i18n;

import java.util.Locale;

/**
 * Pure string helpers shared by T (Android) and the JVM tests.
 *
 * Key rule: dotted key -> underscores (home.morning -> home_morning). Placeholders are
 * positional (%1$s, %2$s). Literal percent signs are written as %% in the XML.
 */
public final class Strings {

    private Strings() {
    }

    /** Resource name for an i18n key: "review.starOne" -> "review_starOne". */
    public static String resourceName(String key) {
        return key.replace('.', '_');
    }

    /**
     * Formats a resource template. A template with no placeholders and no percent sign is returned
     * unchanged. Otherwise String.format runs, so %% becomes %.
     */
    public static String format(String template, Object... args) {
        if ((args == null || args.length == 0) && template.indexOf('%') < 0) {
            return template;
        }
        return String.format(Locale.ROOT, template, args == null ? new Object[0] : args);
    }

    /** Port of plural(): the singular key when count is 1, otherwise the plural key. */
    public static String pluralKey(String oneKey, String manyKey, int count) {
        return count == 1 ? oneKey : manyKey;
    }
}
