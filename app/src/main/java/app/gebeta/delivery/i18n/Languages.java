package app.gebeta.delivery.i18n;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Port of LANGUAGES and getLanguageMeta from src/i18n.ts. Pure Java (no android imports).
 *
 * The TS app stores the language by its native name (for example "العربية"). Screens and
 * AppStore use the short code (en, am, om, ti, fr, ar), which matches the values-* folders.
 */
public final class Languages {

    /** Port of LanguageMeta. */
    public static final class Meta {
        /** Persisted name, such as "العربية". */
        public final String name;
        /** English name, such as "Arabic". */
        public final String english;
        /** Short code, such as "ar". Matches the values-* folder suffix. */
        public final String code;
        public final boolean rtl;

        Meta(String name, String english, String code, boolean rtl) {
            this.name = name;
            this.english = english;
            this.code = code;
            this.rtl = rtl;
        }
    }

    public static final String NAME_ENGLISH = "English";
    public static final String NAME_AMHARIC = "አማርኛ";
    public static final String NAME_OROMO = "Afaan Oromoo";
    public static final String NAME_TIGRINYA = "ትግርኛ";
    public static final String NAME_FRENCH = "Français";
    public static final String NAME_ARABIC = "العربية";

    public static final List<Meta> ALL;

    static {
        List<Meta> list = new ArrayList<>();
        list.add(new Meta(NAME_ENGLISH, "English", "en", false));
        list.add(new Meta(NAME_AMHARIC, "Amharic", "am", false));
        list.add(new Meta(NAME_OROMO, "Oromo", "om", false));
        list.add(new Meta(NAME_TIGRINYA, "Tigrinya", "ti", false));
        list.add(new Meta(NAME_FRENCH, "French", "fr", false));
        list.add(new Meta(NAME_ARABIC, "Arabic", "ar", true));
        ALL = Collections.unmodifiableList(list);
    }

    private Languages() {
    }

    /** Port of getLanguageMeta(name). Unknown names fall back to English. */
    public static Meta metaForName(String name) {
        for (Meta m : ALL) {
            if (m.name.equals(name)) return m;
        }
        return ALL.get(0);
    }

    /** Looks up by short code (en, am, om, ti, fr, ar). Unknown codes fall back to English. */
    public static Meta metaForCode(String code) {
        for (Meta m : ALL) {
            if (m.code.equals(code)) return m;
        }
        return ALL.get(0);
    }

    /** True when name is one of the six persisted language names. */
    public static boolean isValidName(String name) {
        for (Meta m : ALL) {
            if (m.name.equals(name)) return true;
        }
        return false;
    }
}
