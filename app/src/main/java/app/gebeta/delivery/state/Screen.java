package app.gebeta.delivery.state;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Screen ids, the Java form of the TS Screen union. Values match the TS strings exactly, so a
 * persisted or logged id reads the same on both platforms.
 */
public final class Screen {

    public static final String SPLASH = "splash";
    public static final String WELCOME = "welcome";
    public static final String ONBOARDING = "onboarding";
    public static final String SIGNUP = "signup";
    public static final String LOGIN = "login";
    public static final String FORGOT = "forgot";
    public static final String OTP = "otp";
    public static final String RESET_PASSWORD = "reset-password";
    public static final String LOCATION = "location";

    public static final String HOME = "home";
    public static final String EXPLORE = "explore";
    public static final String ORDERS = "orders";
    public static final String FAVORITES = "favorites";
    public static final String PROFILE = "profile";

    public static final String RESTAURANT = "restaurant";
    public static final String FOOD = "food";
    public static final String CART = "cart";
    public static final String ADDRESSES = "addresses";
    public static final String DELIVERY = "delivery";
    public static final String PAYMENTS = "payments";
    public static final String CHECKOUT = "checkout";
    public static final String CONFIRMATION = "confirmation";
    public static final String TRACKING = "tracking";
    public static final String COMPLETED = "completed";
    public static final String HISTORY = "history";
    public static final String ORDER_DETAIL = "order-detail";
    public static final String SAVED_ADDRESSES = "saved-addresses";
    public static final String SAVED_PAYMENTS = "saved-payments";
    public static final String NOTIFICATIONS = "notifications";
    public static final String SETTINGS = "settings";
    public static final String LANGUAGE = "language";
    public static final String ADDRESS_SEARCH = "address-search";
    public static final String ADDRESS_MAP = "address-map";
    public static final String ADDRESS_EDIT = "address-edit";
    public static final String HELP = "help";
    public static final String FAQ = "faq";
    public static final String CHAT = "chat";
    public static final String REPORT = "report";
    public static final String REVIEW = "review";

    /** Port of tabScreens. */
    public static final List<String> TABS = Collections.unmodifiableList(
            Arrays.asList(HOME, EXPLORE, ORDERS, FAVORITES, PROFILE));

    /** Port of authScreens. */
    public static final List<String> AUTH = Collections.unmodifiableList(Arrays.asList(
            SPLASH, WELCOME, ONBOARDING, SIGNUP, LOGIN, FORGOT, OTP, RESET_PASSWORD, LOCATION));

    private Screen() {
    }
}
