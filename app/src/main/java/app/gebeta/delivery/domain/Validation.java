package app.gebeta.delivery.domain;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Port of src/domain/validation.ts.
 *
 * Error messages: pass a Translator (for localized text, keys are the TS keys such as
 * "validation.cardNumber"). With a null Translator the English defaults are used.
 * Error maps use the field names "name", "number", "exp", "cvc" (card) and "name", "email",
 * "phone" (profile).
 */
public final class Validation {

    /** Port of CardBrand. label is the TS string. */
    public enum Brand {
        VISA("Visa"), MASTERCARD("Mastercard"), AMEX("Amex"), CARD("Card");

        private final String label;

        Brand(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    /** Port of ValidationTranslator: maps a validation key to display text. */
    public interface Translator {
        String translate(String key);
    }

    /** Port of CardInput. */
    public static final class CardInput {
        public final String name;
        public final String number;
        public final String exp;
        public final String cvc;

        public CardInput(String name, String number, String exp, String cvc) {
            this.name = name;
            this.number = number;
            this.exp = exp;
            this.cvc = cvc;
        }
    }

    /** Port of CardValidationResult. */
    public static final class CardResult {
        public final boolean valid;
        public final Map<String, String> errors;
        public final Brand brand;
        public final String last4;

        CardResult(Map<String, String> errors, Brand brand, String last4) {
            this.valid = errors.isEmpty();
            this.errors = Collections.unmodifiableMap(errors);
            this.brand = brand;
            this.last4 = last4;
        }
    }

    /** Port of ProfileValidationResult. */
    public static final class ProfileResult {
        public final boolean valid;
        public final Map<String, String> errors;

        ProfileResult(Map<String, String> errors) {
            this.valid = errors.isEmpty();
            this.errors = Collections.unmodifiableMap(errors);
        }
    }

    /** Port of PromoValidationResult. */
    public static final class PromoResult {
        public final boolean valid;
        public final String code;
        public final String error;

        PromoResult(boolean valid, String code, String error) {
            this.valid = valid;
            this.code = code;
            this.error = error;
        }
    }

    private static final Map<String, String> DEFAULT_MESSAGES;

    static {
        Map<String, String> m = new HashMap<>();
        m.put("validation.cardNumber", "Enter a valid card number.");
        m.put("validation.cardExp", "Use MM/YY in the future.");
        m.put("validation.cardCvc", "3\u20134 digits.");
        m.put("validation.cardName", "Name on card.");
        m.put("validation.profileName", "Enter your name.");
        m.put("validation.profileEmail", "Enter a valid email.");
        m.put("validation.profilePhone", "Enter a valid phone number.");
        m.put("validation.promoEmpty", "Add something to your bag first.");
        m.put("validation.promoInvalid", "That code isn\u2019t valid. Try BITE20.");
        DEFAULT_MESSAGES = Collections.unmodifiableMap(m);
    }

    private static final long STEP_MS = 30L * 60L * 1000L;
    private static final long MIN_LEAD_MS = 45L * 60L * 1000L;
    public static final int DEFAULT_SLOT_COUNT = 6;

    private static final Pattern DIGITS_ONLY = Pattern.compile("[^0-9]");
    private static final Pattern SEPARATORS = Pattern.compile("[\\s-]");
    private static final Pattern PAN_FORMAT = Pattern.compile("^[0-9]{15,19}\\z");
    private static final Pattern ALL_ZEROS = Pattern.compile("^0+\\z");
    private static final Pattern EXP_FORMAT = Pattern.compile("^(0[1-9]|1[0-2])/([0-9]{2})\\z");
    private static final Pattern CVC_FORMAT = Pattern.compile("^[0-9]{3,4}\\z");
    private static final Pattern EMAIL_FORMAT = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+\\z");

    private Validation() {
    }

    private static String msg(Translator t, String key) {
        if (t != null) return t.translate(key);
        return DEFAULT_MESSAGES.get(key);
    }

    /** Identifies the card network from the digits in cardNumber (non-digits are ignored). */
    public static Brand detectCardBrand(String cardNumber) {
        String digits = DIGITS_ONLY.matcher(cardNumber).replaceAll("");
        if (digits.isEmpty()) return Brand.CARD;
        if (digits.startsWith("4")) return Brand.VISA;
        if (digits.startsWith("3")) return Brand.AMEX; // covers 34 and 37 as in the TS
        if (digits.startsWith("5")) return Brand.MASTERCARD;
        if (digits.length() >= 4) {
            int first4 = Integer.parseInt(digits.substring(0, 4));
            if (first4 >= 2221 && first4 <= 2720) return Brand.MASTERCARD;
        }
        return Brand.CARD;
    }

    /** Length 15..19, not all zeros, Luhn checksum. Spaces and dashes are stripped first. */
    public static boolean isValidLuhn(String cardNumber) {
        String cleaned = SEPARATORS.matcher(cardNumber).replaceAll("");
        if (!PAN_FORMAT.matcher(cleaned).find() || ALL_ZEROS.matcher(cleaned).find()) {
            return false;
        }
        int sum = 0;
        boolean shouldDouble = false;
        for (int i = cleaned.length() - 1; i >= 0; i--) {
            int digit = cleaned.charAt(i) - '0';
            if (shouldDouble) {
                digit *= 2;
                if (digit > 9) digit -= 9;
            }
            sum += digit;
            shouldDouble = !shouldDouble;
        }
        return sum % 10 == 0;
    }

    /** Card number, MM/YY expiry against now (local time), CVC and cardholder name. */
    public static CardResult validateCard(CardInput input, Date now, Translator t) {
        Map<String, String> errors = new HashMap<>();
        String cleanedNumber = SEPARATORS.matcher(input.number).replaceAll("");

        if (!isValidLuhn(cleanedNumber)) {
            errors.put("number", msg(t, "validation.cardNumber"));
        }

        Matcher expMatch = EXP_FORMAT.matcher(Sanitize.trim(input.exp));
        if (!expMatch.find()) {
            errors.put("exp", msg(t, "validation.cardExp"));
        } else {
            int expMonth = Integer.parseInt(expMatch.group(1));
            int expYear = 2000 + Integer.parseInt(expMatch.group(2));
            Calendar cal = Calendar.getInstance();
            cal.setTime(now);
            int curYear = cal.get(Calendar.YEAR);
            int curMonth = cal.get(Calendar.MONTH) + 1;
            if (expYear < curYear || (expYear == curYear && expMonth < curMonth)) {
                errors.put("exp", msg(t, "validation.cardExp"));
            }
        }

        if (!CVC_FORMAT.matcher(Sanitize.trim(input.cvc)).find()) {
            errors.put("cvc", msg(t, "validation.cardCvc"));
        }

        if (Sanitize.trim(input.name).length() < 2) {
            errors.put("name", msg(t, "validation.cardName"));
        }

        return new CardResult(errors, detectCardBrand(cleanedNumber),
                cleanedNumber.substring(Math.max(0, cleanedNumber.length() - 4)));
    }

    /** Overload using the English defaults and the current time. */
    public static CardResult validateCard(CardInput input) {
        return validateCard(input, new Date(), null);
    }

    /** Name at least 2 characters, a plausible email, and at least 10 digits in the phone. */
    public static ProfileResult validateProfile(String name, String email, String phone, Translator t) {
        Map<String, String> errors = new HashMap<>();
        if (Sanitize.trim(name).length() < 2) {
            errors.put("name", msg(t, "validation.profileName"));
        }
        if (!EMAIL_FORMAT.matcher(Sanitize.trim(email)).find()) {
            errors.put("email", msg(t, "validation.profileEmail"));
        }
        if (DIGITS_ONLY.matcher(phone).replaceAll("").length() < 10) {
            errors.put("phone", msg(t, "validation.profilePhone"));
        }
        return new ProfileResult(errors);
    }

    /**
     * Promo check. Requires a non-empty cart. Code is trimmed and upper-cased. Only BITE20 is valid.
     */
    public static PromoResult validatePromo(String code, List<CartItem> cart, Translator t) {
        if (cart.isEmpty()) {
            return new PromoResult(false, "", msg(t, "validation.promoEmpty"));
        }
        String normalized = Sanitize.trim(code).toUpperCase(Locale.ROOT);
        if (!"BITE20".equals(normalized)) {
            return new PromoResult(false, "", msg(t, "validation.promoInvalid"));
        }
        return new PromoResult(true, "BITE20", "");
    }

    /** Formats a time as "h:mm AM" or "h:mm PM" (local time). */
    static String formatSlotTime(Calendar c) {
        int hours24 = c.get(Calendar.HOUR_OF_DAY);
        int minutes = c.get(Calendar.MINUTE);
        String period = hours24 >= 12 ? "PM" : "AM";
        int hours12 = hours24 % 12;
        if (hours12 == 0) hours12 = 12;
        return hours12 + ":" + (minutes < 10 ? "0" : "") + minutes + " " + period;
    }

    /**
     * Upcoming 30-minute delivery slots that start at least 45 minutes after now (local time).
     * The first slot rounds up to the next half hour, as in the TS.
     */
    public static List<String> getUpcomingScheduleSlots(Date now, int count) {
        List<String> slots = new ArrayList<>();
        if (count <= 0) return slots;

        long minTimeMs = now.getTime() + MIN_LEAD_MS;
        Calendar cursor = Calendar.getInstance();
        cursor.setTimeInMillis(minTimeMs);
        cursor.set(Calendar.SECOND, 0);
        cursor.set(Calendar.MILLISECOND, 0);
        if (minTimeMs > cursor.getTimeInMillis()) {
            cursor.add(Calendar.MINUTE, 1);
        }
        int remainder = cursor.get(Calendar.MINUTE) % 30;
        if (remainder != 0) {
            cursor.add(Calendar.MINUTE, 30 - remainder);
        }

        long base = cursor.getTimeInMillis();
        for (int i = 0; i < count; i++) {
            Calendar slot = Calendar.getInstance();
            slot.setTimeInMillis(base + i * STEP_MS);
            slots.add(formatSlotTime(slot));
        }
        return slots;
    }

    /** Overload with the TS default count (6). */
    public static List<String> getUpcomingScheduleSlots(Date now) {
        return getUpcomingScheduleSlots(now, DEFAULT_SLOT_COUNT);
    }
}
