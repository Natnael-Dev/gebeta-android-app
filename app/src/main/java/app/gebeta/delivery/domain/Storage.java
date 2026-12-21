package app.gebeta.delivery.domain;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Port of the pure constants and typed sanitizers from src/domain/storage.ts.
 *
 * Not ported here: the JSON-shaped sanitizers (sanitizePersistedState and its helpers) and
 * load/save. Those take untyped JSON, so they belong in state/ with org.json.
 */
public final class Storage {

    public static final String STORAGE_KEY = "gebeta.state.v1";
    public static final String LEGACY_STORAGE_KEY = "morsel.state.v1";

    /**
     * Seeded default profile. Neutral placeholders on purpose: no personal data ships in the repo.
     * Keep the shape in sync with storage.ts DEFAULT_PROFILE, but not the values.
     */
    public static final Profile DEFAULT_PROFILE = new Profile(
            "Guest",
            "guest@example.com",
            "+251 00 000 0000",
            "");

    public static final Notices DEFAULT_NOTICES = new Notices(true, true, true, false);

    private static final Set<String> LEGACY_PROFILE_NAMES = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList("Selam Tadesse", "Selam Tesfaye")));

    private static final Set<String> LEGACY_PROFILE_EMAILS = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList("selam.tadesse@example.com", "selam.tesfaye@example.com")));

    private Storage() {
    }

    /**
     * Typed port of sanitizeProfile. Empty or legacy Morsel values fall back to DEFAULT_PROFILE.
     * Lengths are capped at name 120, email 160, phone 40. Avatar goes through sanitizeMediaUrl.
     */
    public static Profile sanitizeProfile(String rawName, String rawEmail, String rawPhone, String rawAvatar) {
        String name = Sanitize.trim(rawName);
        String email = Sanitize.trim(rawEmail);
        String phone = Sanitize.trim(rawPhone);

        String outName = name.isEmpty() || LEGACY_PROFILE_NAMES.contains(name)
                ? DEFAULT_PROFILE.name
                : slice(name, 120);

        String outEmail = email.isEmpty() || LEGACY_PROFILE_EMAILS.contains(email.toLowerCase(Locale.ROOT))
                ? DEFAULT_PROFILE.email
                : slice(email, 160);

        String outPhone = phone.isEmpty() ? DEFAULT_PROFILE.phone : slice(phone, 40);

        String avatar = Sanitize.sanitizeMediaUrl(rawAvatar);
        return new Profile(outName, outEmail, outPhone, avatar);
    }

    /**
     * Typed port of the payment label rule: slice to 80 characters, then mask PAN-like digit runs.
     * Returns "" when the raw label is blank (the TS drops the method in that case).
     */
    public static String sanitizePaymentLabel(String rawLabel) {
        if (rawLabel == null || Sanitize.trim(rawLabel).isEmpty()) return "";
        return Sanitize.maskPanSequences(slice(rawLabel, 80));
    }

    /** Typed port of the payment detail rule: slice to 120, trim, then mask PAN-like digit runs. */
    public static String sanitizePaymentDetail(String rawDetail) {
        if (rawDetail == null) return "";
        return Sanitize.maskPanSequences(Sanitize.trim(slice(rawDetail, 120)));
    }

    private static String slice(String s, int maxLen) {
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }
}
