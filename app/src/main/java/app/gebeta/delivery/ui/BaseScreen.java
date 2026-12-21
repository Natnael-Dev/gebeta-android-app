package app.gebeta.delivery.ui;

import android.content.Context;

import androidx.fragment.app.Fragment;

import java.util.List;
import java.util.Locale;

import app.gebeta.delivery.GebetaApp;
import app.gebeta.delivery.MainActivity;
import app.gebeta.delivery.domain.CartItem;
import app.gebeta.delivery.i18n.T;
import app.gebeta.delivery.nav.Navigator;
import app.gebeta.delivery.state.AppStore;

/**
 * Common access for every screen fragment: the store, navigation and localised text. The static
 * helpers below are the one copy of the formatting and sizing rules the screens and the
 * *GroupSupport classes share.
 */
public abstract class BaseScreen extends Fragment {

    protected AppStore store() {
        return ((GebetaApp) requireActivity().getApplication()).store();
    }

    protected MainActivity main() {
        return (MainActivity) requireActivity();
    }

    protected Navigator nav() {
        return main().nav();
    }

    protected String t(String key, Object... args) {
        return T.get(requireContext(), key, args);
    }

    /** React money(): "Br 1,250" for whole amounts, two decimals otherwise. */
    public static String money(double n) {
        // String.format rounds the shortest decimal form of n, matching the Ordering/Tracking helpers
        // that this replaced (DecimalFormat on the exact binary value could round half-cents differently).
        boolean whole = n == Math.floor(n);
        return "Br\u00A0" + String.format(Locale.US, whole ? "%,.0f" : "%,.2f", n); // no-break space
    }

    /** Density-independent pixels to whole pixels. */
    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** Up to two initials from the first letters of the first two words, code-point safe. */
    public static String initials(String name) {
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty()) {
            return "G";
        }
        StringBuilder sb = new StringBuilder();
        for (String part : clean.split("\\s+")) {
            if (!part.isEmpty()) {
                sb.appendCodePoint(part.codePointAt(0));
            }
        }
        String s = sb.toString();
        int end = s.offsetByCodePoints(0, Math.min(2, s.codePointCount(0, s.length())));
        return s.substring(0, end).toUpperCase(Locale.ROOT);
    }

    /** Home, Work and Other are localised; any other label passes through. */
    public static String addressLabel(Context c, String label) {
        if ("Home".equals(label)) return T.get(c, "addresses.home");
        if ("Work".equals(label)) return T.get(c, "addresses.work");
        if ("Other".equals(label)) return T.get(c, "addresses.other");
        return label == null ? "" : label;
    }

    /** Budget, midrange or premium label for a price tier 1 to 3; empty otherwise. */
    public static String priceTierLabel(Context c, int price) {
        if (price == 1) return T.get(c, "price.budget");
        if (price == 2) return T.get(c, "price.midrange");
        if (price == 3) return T.get(c, "price.premium");
        return "";
    }

    /** Sum of quantities across the items. Null-safe. */
    public static int itemCount(List<CartItem> items) {
        int total = 0;
        if (items != null) for (CartItem i : items) total += i.getQty();
        return total;
    }
}
