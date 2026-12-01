package app.gebeta.delivery.state;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;

import app.gebeta.delivery.data.Catalog;
import app.gebeta.delivery.domain.Address;
import app.gebeta.delivery.domain.Cart;
import app.gebeta.delivery.domain.CartItem;
import app.gebeta.delivery.domain.CartTotals;
import app.gebeta.delivery.domain.ChatMessage;
import app.gebeta.delivery.domain.ChatRules;
import app.gebeta.delivery.domain.ChatSender;
import app.gebeta.delivery.domain.ClubMetrics;
import app.gebeta.delivery.domain.Draft;
import app.gebeta.delivery.domain.Filters;
import app.gebeta.delivery.domain.Notices;
import app.gebeta.delivery.domain.Order;
import app.gebeta.delivery.domain.OrderStatus;
import app.gebeta.delivery.domain.Orders;
import app.gebeta.delivery.domain.PaymentMethod;
import app.gebeta.delivery.domain.Profile;
import app.gebeta.delivery.domain.Restaurant;
import app.gebeta.delivery.domain.Sanitize;
import app.gebeta.delivery.domain.Storage;
import app.gebeta.delivery.domain.Validation;
import app.gebeta.delivery.i18n.Languages;
import app.gebeta.delivery.i18n.T;

/**
 * Port of the state and actions of useGebeta() in src/store.ts.
 *
 * Replaces React state with plain fields. Every public mutator ends by calling the listeners
 * (onStateChanged) and scheduling a debounced save (250 ms, as in the TS). The UI calls flush()
 * from onPause/onStop so no pending write is lost.
 *
 * Toasts and dialogs are returned as i18n keys with args (never as text). The screen resolves
 * them with T.get. Runs on the main thread only.
 */
public final class AppStore {

    /** Called after every state change. Redraw from the getters. */
    public interface Listener {
        void onStateChanged();
    }

    /** Local notification sink for "order delivered" (port of sendLocalNotification). Optional. */
    public interface Notifier {
        void onOrderDelivered(String title, String body);
    }

    static final long SAVE_DEBOUNCE_MS = 250L;
    static final long TOAST_MS = 2400L;
    static final long TYPING_MS = 1300L;
    static final long BACK_EXIT_WINDOW_MS = 2000L;
    static final int HISTORY_MAX_BEFORE_PUSH = 24;
    static final String DEFAULT_SCHEDULE_TIME = "8:00 PM";
    static final String DEFAULT_DELIVERY_NOTE = "Leave at the door";
    static final String GREETING_GENERAL_LITERAL =
            "Selam! I’m Liya from Gebeta. What can I help you with?";

    private static final List<String> DEFAULT_FAV_R = Collections.unmodifiableList(
            new ArrayList<>(java.util.Arrays.asList("luna", "field")));
    private static final List<String> DEFAULT_FAV_D = Collections.unmodifiableList(
            new ArrayList<>(java.util.Arrays.asList("nami-ramen", "forno-margherita")));

    private final Context appContext;
    private final KeyValueStore kv;
    private final Handler handler;
    private final List<Listener> listeners = new ArrayList<>();
    private final Random random = new Random();

    private Notifier notifier;
    private Context localized;

    // ---- Persisted fields (port of PersistedState) ------------------------------------------
    private boolean hasOnboarded;
    private List<CartItem> cart;
    private List<String> favR;
    private List<String> favD;
    private String promo;
    private String deliveryNote;
    private List<Address> addresses;
    private String addressId;
    private List<PaymentMethod> payments;
    private String paymentId;
    private List<Order> orders;
    private Profile profile;
    private Notices notices;
    private String languageName;

    // ---- Transient fields -------------------------------------------------------------------
    private String screen;
    private final List<String> history = new ArrayList<>();
    private String sheet;
    private DialogSpec dialog;
    private Toast toast;
    private long toastSeq;
    private String restaurantId;
    private String dishId;
    private String editingKey;
    private String exploreCuisine = "All";
    private boolean exploreFocus;
    private Filters filters;
    private Draft draft;
    private int deliveryOption;
    private String scheduleTime;
    private boolean checkoutEditing;
    private String replayReturn;
    private String trackingId;
    private String detailId;
    private String otpPurpose = "signup";
    private String authEmail = "";
    private String chatTopic = "general";
    private List<ChatEntry> messages;
    private boolean typing;
    private int faqOpen;
    private int reviewRating;

    private long lastBackExitTap;
    private List<Order> prevOrders;
    private final Set<String> notifiedDelivered = new HashSet<>();
    private boolean saveDirty;

    private final Runnable saveRunnable = new Runnable() {
        @Override
        public void run() {
            saveNow();
        }
    };
    private final Runnable toastRunnable = new Runnable() {
        @Override
        public void run() {
            toast = null;
            changed();
        }
    };
    private final Runnable reconcileRunnable = new Runnable() {
        @Override
        public void run() {
            List<Order> next = Orders.reconcileActiveOrders(orders, System.currentTimeMillis());
            if (next != orders) applyOrders(next);
            changed();
        }
    };
    private Runnable typingRunnable;

    /** Production constructor. Uses SharedPreferences "gebeta_state". */
    public AppStore(Context context) {
        this(context, new SharedPrefsKeyValueStore(context));
    }

    /** Constructor with an injected store (tests, previews). */
    public AppStore(Context context, KeyValueStore store) {
        this.appContext = context.getApplicationContext();
        this.kv = store;
        this.handler = new Handler(Looper.getMainLooper());

        PersistedState init = Persistence.load(store);
        long now = System.currentTimeMillis();

        List<Address> initAddresses = nonEmpty(init.addresses) ? init.addresses : Catalog.DEFAULT_ADDRESSES;
        addresses = new ArrayList<>(initAddresses);
        addressId = init.addressId != null && containsAddress(addresses, init.addressId)
                ? init.addressId
                : addresses.get(0).id;

        List<PaymentMethod> initPayments = nonEmpty(init.payments) ? init.payments : Catalog.DEFAULT_PAYMENTS;
        payments = new ArrayList<>();
        for (PaymentMethod pm : initPayments) payments.add(Catalog.hydratePaymentMethod(pm));
        paymentId = init.paymentId != null && containsPayment(payments, init.paymentId)
                ? init.paymentId
                : payments.get(0).id;

        cart = new ArrayList<>();
        if (init.cart != null) {
            for (CartItem item : init.cart) cart.add(Catalog.hydrateCartItem(item));
        }

        List<Order> baseOrders = nonEmpty(init.orders) ? init.orders : Catalog.SEED_ORDERS;
        List<Order> hydrated = new ArrayList<>();
        for (Order o : baseOrders) hydrated.add(Catalog.hydrateOrder(o));
        orders = new ArrayList<>(Orders.reconcileActiveOrders(hydrated, now));

        hasOnboarded = init.hasOnboarded != null && init.hasOnboarded;
        screen = hasOnboarded ? Screen.HOME : Screen.WELCOME;

        favR = init.favR != null ? new ArrayList<>(init.favR) : new ArrayList<>(DEFAULT_FAV_R);
        favD = init.favD != null ? new ArrayList<>(init.favD) : new ArrayList<>(DEFAULT_FAV_D);
        promo = init.promo != null ? init.promo : "";
        deliveryNote = init.deliveryNote != null ? init.deliveryNote : DEFAULT_DELIVERY_NOTE;

        restaurantId = "nami";
        dishId = Catalog.ALL_DISHES.get(0).getId();
        editingKey = null;
        filters = new Filters("Recommended", 0, false);
        deliveryOption = 0;
        List<String> slots = currentSlots();
        scheduleTime = slots.isEmpty() ? DEFAULT_SCHEDULE_TIME : slots.get(0);

        detailId = orders.get(0).id;
        trackingId = null;

        profile = init.profile != null ? init.profile : Storage.DEFAULT_PROFILE;
        notices = init.notices != null ? init.notices : Storage.DEFAULT_NOTICES;
        languageName = init.language != null ? init.language : Languages.NAME_ENGLISH;

        messages = greetingMessages();
        prevOrders = new ArrayList<>(orders);

        localized = buildLocalizedContext();
        applyAppLocale();
        scheduleReconcile();
    }

    // ==== Lifecycle and listeners ==========================================================

    public void addListener(Listener l) {
        if (l != null && !listeners.contains(l)) listeners.add(l);
    }

    public void removeListener(Listener l) {
        listeners.remove(l);
    }

    public void setNotifier(Notifier n) {
        this.notifier = n;
    }

    /** Writes any pending save now. Call from Activity.onPause or onStop. */
    public void flush() {
        handler.removeCallbacks(saveRunnable);
        if (saveDirty) saveNow();
    }

    private void changed() {
        scheduleSave();
        List<Listener> snapshot = new ArrayList<>(listeners);
        for (Listener l : snapshot) l.onStateChanged();
    }

    private void scheduleSave() {
        saveDirty = true;
        handler.removeCallbacks(saveRunnable);
        handler.postDelayed(saveRunnable, SAVE_DEBOUNCE_MS);
    }

    private void saveNow() {
        handler.removeCallbacks(saveRunnable);
        saveDirty = false;
        Persistence.save(kv, snapshot());
    }

    private PersistedState snapshot() {
        PersistedState s = new PersistedState();
        s.hasOnboarded = hasOnboarded;
        s.cart = cart;
        s.favR = favR;
        s.favD = favD;
        s.promo = promo;
        s.deliveryNote = deliveryNote;
        s.addresses = addresses;
        s.addressId = addressId;
        s.payments = payments;
        s.paymentId = paymentId;
        s.orders = orders;
        s.profile = profile;
        s.notices = notices;
        s.language = languageName;
        return s;
    }

    // ==== Language and i18n =================================================================

    public Languages.Meta getLanguageMeta() {
        return Languages.metaForName(languageName);
    }

    /** Short code: en, am, om, ti, fr or ar. */
    public String getLanguageCode() {
        return getLanguageMeta().code;
    }

    public boolean isRtl() {
        return getLanguageMeta().rtl;
    }

    /**
     * Sets the language by short code. Applies it with AppCompatDelegate.setApplicationLocales, so
     * the R.string lookup and RTL layout follow. Unknown codes fall back to English.
     */
    public void setLanguage(String code) {
        languageName = Languages.metaForCode(code).name;
        localized = buildLocalizedContext();
        applyAppLocale();
        changed();
    }

    /**
     * A Context in the chosen locale. Use it for text the store builds itself (chat quick reply,
     * notification body). Screens may use their own Activity context.
     */
    public Context localizedContext() {
        return localized;
    }

    /** Localized text for an i18n key. For store-internal use. */
    public String text(String key, Object... args) {
        return T.get(localized, key, args);
    }

    private Context buildLocalizedContext() {
        Languages.Meta meta = getLanguageMeta();
        Locale locale = new Locale(meta.code);
        Configuration config = new Configuration(appContext.getResources().getConfiguration());
        config.setLocale(locale);
        config.setLayoutDirection(locale);
        return appContext.createConfigurationContext(config);
    }

    private void applyAppLocale() {
        String tags = getLanguageCode();
        LocaleListCompat current = AppCompatDelegate.getApplicationLocales();
        if (!tags.equals(current.toLanguageTags())) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tags));
        }
    }

    // ==== Auth ==============================================================================

    public boolean hasOnboarded() {
        return hasOnboarded;
    }

    public String getAuthEmail() {
        return authEmail;
    }

    public void setAuthEmail(String email) {
        authEmail = email == null ? "" : email;
        changed();
    }

    /** "signup" or "forgot". */
    public String getOtpPurpose() {
        return otpPurpose;
    }

    public void setOtpPurpose(String purpose) {
        otpPurpose = purpose;
        changed();
    }

    /**
     * Port of signOut. Clears the bag and email, goes to welcome, and shows toast.signedOut.
     */
    public void signOut() {
        hasOnboarded = false;
        cart = new ArrayList<>();
        promo = "";
        authEmail = "";
        deliveryOption = 0;
        checkoutEditing = false;
        replayReturn = null;
        resetTo(Screen.WELCOME);
        showToast("toast.signedOut", Toast.Tone.INFO);
        changed();
    }

    // ==== Navigation (go, back, tabs, history) =============================================

    public String getScreen() {
        return screen;
    }

    public List<String> getHistory() {
        return Collections.unmodifiableList(new ArrayList<>(history));
    }

    public String getSheet() {
        return sheet;
    }

    public void setSheet(String s) {
        sheet = s;
        changed();
    }

    public DialogSpec getDialog() {
        return dialog;
    }

    public void setDialog(DialogSpec spec) {
        dialog = spec;
        changed();
    }

    /** Port of confirm(spec). Same as setDialog. */
    public void confirm(DialogSpec spec) {
        setDialog(spec);
    }

    /** Current toast, or null. Cleared after 2400 ms. */
    public Toast getToast() {
        return toast;
    }

    /** Port of go(next). Pushes the current screen onto history and closes the sheet. */
    public void go(String next) {
        sheet = null;
        markOnboardedFor(next);
        pushHistory(screen);
        screen = next;
        changed();
    }

    /** Port of goFromCheckout. Marks checkout edit mode, then goes to next. */
    public void goFromCheckout(String next) {
        checkoutEditing = true;
        go(next);
    }

    /** Port of finishCheckoutEdit. Returns to checkout and drops the screens above it. */
    public void finishCheckoutEdit() {
        checkoutEditing = false;
        sheet = null;
        truncateHistoryBefore(Screen.CHECKOUT);
        screen = Screen.CHECKOUT;
        changed();
    }

    public boolean isCheckoutEditing() {
        return checkoutEditing;
    }

    public void setCheckoutEditing(boolean editing) {
        checkoutEditing = editing;
        changed();
    }

    /** Port of openIntroReplay. A null returnTo means settings. */
    public void openIntroReplay(String returnTo) {
        replayReturn = returnTo == null ? Screen.SETTINGS : returnTo;
        go(Screen.ONBOARDING);
    }

    /** Port of finishIntroReplay. Returns to the replay origin, or goes to signup. */
    public void finishIntroReplay() {
        String target = replayReturn;
        replayReturn = null;
        if (target != null) {
            truncateHistoryBefore(target);
            screen = target;
            changed();
            return;
        }
        go(Screen.SIGNUP);
    }

    /** Port of replace(next). Changes the screen without adding history. */
    public void replace(String next) {
        markOnboardedFor(next);
        screen = next;
        changed();
    }

    /** Port of back(). Pops one screen, or goes home when the history is empty. */
    public void back() {
        checkoutEditing = false;
        String prev = history.isEmpty() ? Screen.HOME : history.remove(history.size() - 1);
        screen = prev;
        changed();
    }

    /** Port of tab(). Explore tab taps also clear the explore focus. */
    public void tab(String target) {
        if (Screen.EXPLORE.equals(target)) exploreFocus = false;
        switchTab(target);
    }

    /** Port of resetTo(s). Clears history and the edit and replay flags. */
    public void resetTo(String s) {
        checkoutEditing = false;
        replayReturn = null;
        markOnboardedFor(s);
        history.clear();
        screen = s;
        changed();
    }

    /**
     * Port of handleHardwareBack. Call from the back press handler. Returns true when the press
     * was handled. Returns false on the second press within 2 s on the home screen (exit the app).
     */
    public boolean handleHardwareBack() {
        if (dialog != null) {
            dialog = null;
            changed();
            return true;
        }
        if (sheet != null) {
            sheet = null;
            changed();
            return true;
        }
        if (!history.isEmpty()) {
            back();
            return true;
        }
        if (Screen.TABS.contains(screen) && !Screen.HOME.equals(screen)) {
            tab(Screen.HOME);
            return true;
        }
        if (!Screen.HOME.equals(screen) && !Screen.WELCOME.equals(screen) && !Screen.SPLASH.equals(screen)) {
            resetTo(Screen.HOME);
            return true;
        }
        long tapTime = System.currentTimeMillis();
        if (tapTime - lastBackExitTap < BACK_EXIT_WINDOW_MS) return false;
        lastBackExitTap = tapTime;
        showToast("toast.pressBackExit", Toast.Tone.INFO);
        changed();
        return true;
    }

    private void switchTab(String target) {
        if (target.equals(screen)) return;
        checkoutEditing = false;
        replayReturn = null;
        markOnboardedFor(target);
        history.clear();
        screen = target;
        changed();
    }

    private void markOnboardedFor(String s) {
        if (Screen.HOME.equals(s)) hasOnboarded = true;
    }

    private void pushHistory(String current) {
        while (history.size() > HISTORY_MAX_BEFORE_PUSH) history.remove(0);
        history.add(current);
    }

    /** Port of the lastIndexOf + slice used by finishCheckoutEdit, finishIntroReplay, saveAddress. */
    private void truncateHistoryBefore(String target) {
        int idx = history.lastIndexOf(target);
        if (idx >= 0) {
            while (history.size() > idx) history.remove(history.size() - 1);
        }
    }

    // ==== Toasts (keys, not text) ============================================================

    private void showToast(String key, Toast.Tone tone, Object... args) {
        handler.removeCallbacks(toastRunnable);
        toastSeq = Math.max(System.currentTimeMillis(), toastSeq + 1);
        toast = new Toast(key, args, tone, toastSeq);
        handler.postDelayed(toastRunnable, TOAST_MS);
    }

    /** Public toast entry point for screens (React toast(key, tone)). */
    public void toast(String key, Toast.Tone tone, Object... args) {
        showToast(key, tone, args);
    }

    /** Port of the toast shown by flyToCart. The screen runs the motion and calls this. */
    public void announceAddedToBag() {
        showToast("toast.addedToBag", Toast.Tone.SUCCESS);
        changed();
    }

    // ==== Catalog, favourites, explore ======================================================

    public String getRestaurantId() {
        return restaurantId;
    }

    public Restaurant getRestaurant() {
        return Catalog.findRestaurant(restaurantId);
    }

    public String getDishId() {
        return dishId;
    }

    /** Cart key of the line being edited, or null when adding a new dish. */
    public String getEditingKey() {
        return editingKey;
    }

    public void openRestaurant(String id) {
        restaurantId = id;
        go(Screen.RESTAURANT);
    }

    public void openDish(String id, String editKey) {
        dishId = id;
        editingKey = editKey;
        go(Screen.FOOD);
    }

    public List<String> getFavoriteRestaurantIds() {
        return Collections.unmodifiableList(new ArrayList<>(favR));
    }

    public List<String> getFavoriteDishIds() {
        return Collections.unmodifiableList(new ArrayList<>(favD));
    }

    /** Port of toggleFav('r', id). Toasts removedFavorite or savedFavorite. */
    public void toggleFavoriteRestaurant(String id) {
        boolean on = favR.contains(id);
        favR = toggled(favR, id, on);
        showToast(on ? "toast.removedFavorite" : "toast.savedFavorite",
                on ? Toast.Tone.INFO : Toast.Tone.SUCCESS);
        changed();
    }

    /** Port of toggleFav('d', id). Toasts removedFavorite or savedFavorite. */
    public void toggleFavoriteDish(String id) {
        boolean on = favD.contains(id);
        favD = toggled(favD, id, on);
        showToast(on ? "toast.removedFavorite" : "toast.savedFavorite",
                on ? Toast.Tone.INFO : Toast.Tone.SUCCESS);
        changed();
    }

    private static List<String> toggled(List<String> list, String id, boolean wasOn) {
        List<String> next = new ArrayList<>(list);
        if (wasOn) next.remove(id);
        else next.add(id);
        return next;
    }

    public String getExploreCuisine() {
        return exploreCuisine;
    }

    public void setExploreCuisine(String cuisine) {
        exploreCuisine = cuisine;
        changed();
    }

    public boolean isExploreFocus() {
        return exploreFocus;
    }

    /** Port of openExplore(opts). Null cuisine means All. */
    public void openExplore(String cuisine, boolean focus) {
        exploreCuisine = cuisine == null ? "All" : cuisine;
        exploreFocus = focus;
        switchTab(Screen.EXPLORE);
        changed();
    }

    public Filters getFilters() {
        return filters;
    }

    public void setFilters(Filters f) {
        filters = f;
        changed();
    }

    /** Port of filterRestaurants(query, exploreCuisine, filters). */
    public List<Restaurant> filterRestaurants(String query) {
        return Catalog.filterRestaurants(query, exploreCuisine, filters);
    }

    // ==== Bag / cart ========================================================================

    public List<CartItem> getCart() {
        return Collections.unmodifiableList(new ArrayList<>(cart));
    }

    public int getCartCount() {
        int n = 0;
        for (CartItem i : cart) n += i.getQty();
        return n;
    }

    /** Restaurant of the first bag line, or null when the bag is empty. */
    public Restaurant getCartRestaurant() {
        return cart.isEmpty() ? null : Catalog.findRestaurant(cart.get(0).getRestaurantId());
    }

    /** Port of calculateTotals(cart, cartRestaurant, deliveryOption, promo). */
    public CartTotals getTotals() {
        return Cart.calculateTotals(cart, getCartRestaurant(), deliveryOption, promo);
    }

    public String getPromo() {
        return promo;
    }

    /** Raw promo text. Validate with Validation.validatePromo first. */
    public void setPromo(String code) {
        promo = code == null ? "" : code;
        changed();
    }

    public String getDeliveryNote() {
        return deliveryNote;
    }

    public void setDeliveryNote(String note) {
        deliveryNote = note == null ? "" : note;
        changed();
    }

    /** 0 standard, 1 priority, 2 scheduled. */
    public int getDeliveryOption() {
        return deliveryOption;
    }

    public void setDeliveryOption(int option) {
        deliveryOption = option;
        changed();
    }

    /** Port of addToCart. Merges by key, no toast. */
    public void addToCart(CartItem item) {
        cart = addedTo(cart, item);
        changed();
    }

    private static List<CartItem> addedTo(List<CartItem> list, CartItem item) {
        List<CartItem> next = new ArrayList<>(list.size() + 1);
        boolean merged = false;
        for (CartItem i : list) {
            if (i.getKey().equals(item.getKey())) {
                next.add(i.withQty(i.getQty() + item.getQty()));
                merged = true;
            } else {
                next.add(i);
            }
        }
        if (!merged) next.add(item);
        return next;
    }

    /**
     * Port of tryAddToCart. If the bag holds another restaurant, a destructive dialog is set first.
     * On confirm the bag is replaced, the promo is cleared, and onAdded runs. onAdded may be null.
     */
    public void tryAddToCart(CartItem item, Runnable onAdded) {
        if (Cart.isCrossRestaurantCart(cart, item.getRestaurantId())) {
            String currentName = Catalog.findRestaurant(cart.get(0).getRestaurantId()).getName();
            String nextName = Catalog.findRestaurant(item.getRestaurantId()).getName();
            setDialog(newBagDialog(currentName, nextName, () -> {
                cart = new ArrayList<>(Collections.singletonList(item));
                promo = "";
                changed();
                if (onAdded != null) onAdded.run();
            }));
            return;
        }
        addToCart(item);
        if (onAdded != null) onAdded.run();
    }

    private static DialogSpec newBagDialog(String current, String next, Runnable onConfirm) {
        return new DialogSpec("dialog.newBagTitle", "dialog.newBagMessage",
                new Object[] {current, next}, "dialog.newBagConfirm", true, onConfirm);
    }

    /** Port of replaceCartItem(key, item). Used when editing a bag line. */
    public void replaceCartItem(String key, CartItem item) {
        List<CartItem> without = new ArrayList<>();
        for (CartItem i : cart) if (!i.getKey().equals(key)) without.add(i);
        cart = addedTo(without, item);
        changed();
    }

    /** Port of setQty. qty 0 or less removes the line and toasts removedFromBag. */
    public void setQty(String key, int qty) {
        if (qty <= 0) {
            List<CartItem> next = new ArrayList<>();
            for (CartItem i : cart) if (!i.getKey().equals(key)) next.add(i);
            cart = next;
            showToast("toast.removedFromBag", Toast.Tone.INFO);
        } else {
            List<CartItem> next = new ArrayList<>(cart.size());
            for (CartItem i : cart) next.add(i.getKey().equals(key) ? i.withQty(qty) : i);
            cart = next;
        }
        changed();
    }

    public void clearCart() {
        cart = new ArrayList<>();
        changed();
    }

    // ==== Checkout ==========================================================================

    /** Upcoming 30-minute slots from now. Recomputed on each call. */
    public List<String> getScheduleSlots() {
        return currentSlots();
    }

    private static List<String> currentSlots() {
        return Validation.getUpcomingScheduleSlots(new Date());
    }

    public String getScheduleTime() {
        return scheduleTime;
    }

    public void setScheduleTime(String time) {
        scheduleTime = time;
        changed();
    }

    /**
     * Port of placeOrder. Returns false when the bag is empty. On success the order is added at the
     * front, tracking and detail point at it, the bag and promo are cleared, and the screen goes to
     * confirmation.
     */
    public boolean placeOrder() {
        if (cart.isEmpty()) return false;
        long placedAt = System.currentTimeMillis();

        Set<String> existingIds = new HashSet<>();
        for (Order o : orders) existingIds.add(o.id);
        String id;
        do {
            id = "GB-" + (1000 + random.nextInt(9000));
        } while (existingIds.contains(id));

        int narrowed = deliveryOption == 1 ? 1 : deliveryOption == 2 ? 2 : 0;
        String effectiveSchedule = null;
        if (narrowed == 2) {
            List<String> slots = currentSlots();
            if (slots.contains(scheduleTime)) effectiveSchedule = scheduleTime;
            else if (!slots.isEmpty()) effectiveSchedule = slots.get(0);
            else effectiveSchedule = scheduleTime;
        }

        CartTotals totals = getTotals();
        Order o = new Order();
        o.id = id;
        o.restaurantId = cart.get(0).getRestaurantId();
        o.items = new ArrayList<>(cart);
        o.total = totals.total;
        o.placedAt = placedAt;
        o.status = OrderStatus.ACTIVE;
        o.date = Orders.formatOrderDate(placedAt, getLanguageCode());
        o.addressLine = getAddress().line1;
        o.deliveryOption = narrowed;
        String trimmedNote = Sanitize.trim(deliveryNote);
        if (!trimmedNote.isEmpty()) o.deliveryNote = trimmedNote;
        if (effectiveSchedule != null && !effectiveSchedule.isEmpty()) o.scheduleTime = effectiveSchedule;
        if (totals.discount > 0) o.discount = totals.discount;

        List<Order> next = new ArrayList<>(orders.size() + 1);
        next.add(o);
        next.addAll(orders);
        applyOrders(next);

        setTrackingIdInternal(id);
        setDetailIdInternal(id);
        cart = new ArrayList<>();
        promo = "";
        deliveryOption = 0;
        checkoutEditing = false;
        resetTo(Screen.CONFIRMATION);
        return true;
    }

    // ==== Addresses =========================================================================

    public List<Address> getAddresses() {
        return Collections.unmodifiableList(new ArrayList<>(addresses));
    }

    public String getAddressId() {
        return addressId;
    }

    /** Selected address. Falls back to the first one. */
    public Address getAddress() {
        for (Address a : addresses) {
            if (a.id.equals(addressId)) return a;
        }
        return addresses.get(0);
    }

    /** Port of setAddressId (raw). */
    public void setAddressId(String id) {
        addressId = id;
        changed();
    }

    /** Port of setDefaultAddress. Toasts defaultAddress with the label as %1$s. */
    public void setDefaultAddress(String id) {
        Address target = findAddress(id);
        if (target == null) return;
        addressId = id;
        showToast("toast.defaultAddress", Toast.Tone.SUCCESS, target.label);
        changed();
    }

    public Draft getDraft() {
        return draft;
    }

    public void setDraft(Draft d) {
        draft = d;
        changed();
    }

    /**
     * Port of startAddress. existing null means a new address (Home label, Addis Ababa line2).
     * Goes to address-edit for an existing one, otherwise to address-search.
     */
    public void startAddress(String returnTo, Address existing) {
        if (existing != null) {
            draft = new Draft(existing, returnTo, false);
            go(Screen.ADDRESS_EDIT);
            return;
        }
        Address fresh = new Address("a" + System.currentTimeMillis(), "Home", "", "Addis Ababa", "", "");
        draft = new Draft(fresh, returnTo, true);
        go(Screen.ADDRESS_SEARCH);
    }

    /**
     * Port of saveAddress. Trims the fields, and reuses an existing address with the same line1,
     * line2 and apt (case-insensitive) instead of adding a duplicate. Returns to returnTo. Returns
     * false when there is no draft.
     */
    public boolean saveAddress() {
        if (draft == null) return false;
        Address raw = draft.address;
        String label = Sanitize.trim(raw.label);
        Address addr = new Address(raw.id,
                label.isEmpty() ? "Home" : label,
                Sanitize.trim(raw.line1),
                Sanitize.trim(raw.line2),
                Sanitize.trim(raw.apt),
                Sanitize.trim(raw.instructions));
        String key = normalizeAddressKey(addr);
        Address duplicate = null;
        for (Address x : addresses) {
            if (!x.id.equals(addr.id) && normalizeAddressKey(x).equals(key)) {
                duplicate = x;
                break;
            }
        }

        String nextId = addr.id;
        List<Address> next = new ArrayList<>();
        if (duplicate != null) {
            nextId = duplicate.id;
            Address merged = addr.withId(duplicate.id);
            for (Address x : addresses) {
                if (x.id.equals(addr.id)) continue;
                next.add(x.id.equals(duplicate.id) ? merged : x);
            }
        } else if (draft.isNew) {
            next.addAll(addresses);
            next.add(addr);
        } else {
            for (Address x : addresses) next.add(x.id.equals(addr.id) ? addr : x);
        }
        addresses = next;

        addressId = nextId;
        boolean updated = duplicate != null || !draft.isNew;
        showToast(updated ? "toast.addressUpdated" : "toast.addressAdded", Toast.Tone.SUCCESS);
        truncateHistoryBefore(draft.returnTo);
        screen = draft.returnTo;
        changed();
        return true;
    }

    /**
     * Port of deleteAddress. Keeps at least one address. If the selected one is removed, the first
     * remaining address is selected. Toasts addressDeleted, then goes back.
     */
    public void deleteAddress(String id) {
        if (addresses.size() <= 1) return;
        List<Address> next = new ArrayList<>();
        for (Address x : addresses) if (!x.id.equals(id)) next.add(x);
        addresses = next;
        if (id.equals(addressId)) addressId = next.get(0).id;
        showToast("toast.addressDeleted", Toast.Tone.INFO);
        back();
    }

    private static String normalizeAddressKey(Address a) {
        return Sanitize.trim(a.line1).toLowerCase(Locale.ROOT) + "|"
                + Sanitize.trim(a.line2).toLowerCase(Locale.ROOT) + "|"
                + Sanitize.trim(a.apt).toLowerCase(Locale.ROOT);
    }

    private Address findAddress(String id) {
        for (Address a : addresses) if (a.id.equals(id)) return a;
        return null;
    }

    // ==== Payments ==========================================================================

    public List<PaymentMethod> getPayments() {
        return Collections.unmodifiableList(new ArrayList<>(payments));
    }

    public String getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(String id) {
        paymentId = id;
        changed();
    }

    /** Port of addPaymentMethod. Replaces the same id, then selects it. */
    public void addPaymentMethod(PaymentMethod method) {
        PaymentMethod hydrated = Catalog.hydratePaymentMethod(method);
        List<PaymentMethod> next = new ArrayList<>();
        for (PaymentMethod p : payments) if (!p.id.equals(hydrated.id)) next.add(p);
        next.add(hydrated);
        payments = next;
        paymentId = hydrated.id;
        changed();
    }

    /**
     * Port of deletePayment. Only methods with removable == TRUE can be deleted. If the selected
     * one is removed, the first remaining one is selected. Toasts cardRemoved.
     */
    public void deletePayment(String id) {
        PaymentMethod target = null;
        for (PaymentMethod p : payments) if (p.id.equals(id)) target = p;
        if (target == null || !Boolean.TRUE.equals(target.removable)) return;
        List<PaymentMethod> next = new ArrayList<>();
        for (PaymentMethod p : payments) if (!p.id.equals(id)) next.add(p);
        payments = next;
        if (id.equals(paymentId)) {
            paymentId = next.isEmpty() ? Catalog.DEFAULT_PAYMENTS.get(0).id : next.get(0).id;
        }
        showToast("toast.cardRemoved", Toast.Tone.INFO);
        changed();
    }

    // ==== Orders, tracking, reviews, club ===================================================

    public List<Order> getOrders() {
        return Collections.unmodifiableList(new ArrayList<>(orders));
    }

    /** First active order, or null. */
    public Order getActiveOrder() {
        for (Order o : orders) if (o.status == OrderStatus.ACTIVE) return o;
        return null;
    }

    public Order getOrderById(String id) {
        for (Order o : orders) if (o.id.equals(id)) return o;
        return null;
    }

    public String getTrackingId() {
        return trackingId;
    }

    /** Port of setTrackingId. Also resets the pending review rating. */
    public void setTrackingId(String id) {
        setTrackingIdInternal(id);
        changed();
    }

    private void setTrackingIdInternal(String id) {
        trackingId = id;
        reviewRating = 0;
    }

    public String getDetailId() {
        return detailId;
    }

    /** Port of setDetailId. Also resets the pending review rating. */
    public void setDetailId(String id) {
        setDetailIdInternal(id);
        changed();
    }

    private void setDetailIdInternal(String id) {
        detailId = id;
        reviewRating = 0;
    }

    public int getReviewRating() {
        return reviewRating;
    }

    public void setReviewRating(int rating) {
        reviewRating = rating;
        changed();
    }

    /** Port of stageOf. Returns -1 when canceled. */
    public int stageOf(Order o) {
        return Orders.resolveOrderStage(o, System.currentTimeMillis());
    }

    /** Port of elapsedOf. */
    public double elapsedOf(Order o) {
        return Orders.resolveOrderElapsed(o, System.currentTimeMillis());
    }

    public ClubMetrics getClubMetrics() {
        return Orders.computeClubMetrics(orders, Catalog.restaurantFeeById());
    }

    /** Average user rating (one decimal), or null when none. */
    public Double getAverageRating() {
        return Orders.computeAverageRating(orders);
    }

    /** Port of cancelOrder. Toasts orderCanceled and goes to orders. */
    public void cancelOrder(String id) {
        updateOrder(id, o -> o.status = OrderStatus.CANCELED);
        showToast("toast.orderCanceled", Toast.Tone.INFO);
        resetTo(Screen.ORDERS);
    }

    /** Port of completeOrder. Only active orders change. Keeps an existing deliveredAt. */
    public void completeOrder(String id) {
        updateOrder(id, o -> {
            if (o.status == OrderStatus.ACTIVE) {
                o.status = OrderStatus.DELIVERED;
                if (o.deliveredAt == null) o.deliveredAt = System.currentTimeMillis();
            }
        });
    }

    /**
     * Port of markReviewed. rating null uses the pending reviewRating. A rating outside 1..5 is
     * ignored. The order is marked reviewed either way.
     */
    public void markReviewed(String id, Integer rating) {
        Integer resolved = null;
        if (rating != null && rating >= 1 && rating <= 5) resolved = rating;
        else if (reviewRating >= 1 && reviewRating <= 5) resolved = reviewRating;
        final Integer finalRating = resolved;
        updateOrder(id, o -> {
            o.reviewed = Boolean.TRUE;
            if (finalRating != null) o.ratingGiven = finalRating.doubleValue();
        });
    }

    /**
     * Port of reorder. A different restaurant in the bag asks first (replace or cancel). Otherwise
     * the items merge into the bag. Toasts reordered with the item count, then goes to cart.
     */
    public void reorder(Order o) {
        List<CartItem> nextItems = new ArrayList<>(o.items);
        int totalCount = 0;
        for (CartItem i : o.items) totalCount += i.getQty();
        final int count = totalCount;
        if (Cart.isCrossRestaurantCart(cart, o.restaurantId)) {
            String currentName = Catalog.findRestaurant(cart.get(0).getRestaurantId()).getName();
            String nextName = Catalog.findRestaurant(o.restaurantId).getName();
            setDialog(newBagDialog(currentName, nextName, () -> applyReorder(nextItems, count, true)));
            return;
        }
        applyReorder(nextItems, count, false);
    }

    private void applyReorder(List<CartItem> items, int count, boolean replaceBag) {
        if (replaceBag || cart.isEmpty()) {
            cart = new ArrayList<>(items);
        } else {
            List<CartItem> merged = new ArrayList<>(cart);
            for (CartItem incoming : items) {
                boolean found = false;
                for (int k = 0; k < merged.size(); k++) {
                    CartItem existing = merged.get(k);
                    if (existing.getKey().equals(incoming.getKey())) {
                        merged.set(k, existing.withQty(existing.getQty() + incoming.getQty()));
                        found = true;
                        break;
                    }
                }
                if (!found) merged.add(incoming);
            }
            cart = merged;
        }
        showToast("toast.reordered", Toast.Tone.SUCCESS, count);
        go(Screen.CART);
    }

    /** Applies a copy-on-write change to one order. Orders are mutable, so never edit a shared one. */
    private void updateOrder(String id, Consumer<Order> change) {
        List<Order> next = new ArrayList<>(orders.size());
        for (Order o : orders) {
            if (o.id.equals(id)) {
                Order copy = o.copy();
                change.accept(copy);
                next.add(copy);
            } else {
                next.add(o);
            }
        }
        applyOrders(next);
        changed();
    }

    /**
     * Replaces the order list. Fires the "delivered" notification once per order when the status
     * goes active to delivered and the orders notice is on. Reschedules the stage-4 timer.
     */
    private void applyOrders(List<Order> next) {
        Map<String, Order> prevById = new HashMap<>();
        for (Order o : prevOrders) prevById.put(o.id, o);
        for (Order o : next) {
            Order prev = prevById.get(o.id);
            if (prev != null && prev.status == OrderStatus.ACTIVE && o.status == OrderStatus.DELIVERED
                    && !notifiedDelivered.contains(o.id)) {
                notifiedDelivered.add(o.id);
                if (notices.orders && notifier != null) {
                    String name = Catalog.findRestaurant(o.restaurantId).getName();
                    notifier.onOrderDelivered("Gebeta", text("chat.deliveredBody", name));
                }
            }
        }
        prevOrders = new ArrayList<>(next);
        orders = new ArrayList<>(next);
        scheduleReconcile();
    }

    /** Single timer for the earliest active order that reaches stage 4 (delivered). */
    private void scheduleReconcile() {
        handler.removeCallbacks(reconcileRunnable);
        long dueAt = Long.MAX_VALUE;
        boolean any = false;
        for (Order o : orders) {
            if (o.status == OrderStatus.ACTIVE) {
                any = true;
                dueAt = Math.min(dueAt, o.placedAt + 4 * Orders.STAGE_MS);
            }
        }
        if (!any) return;
        long delay = Math.max(0L, dueAt - System.currentTimeMillis());
        handler.postDelayed(reconcileRunnable, delay);
    }

    // ==== Profile, notices ==================================================================

    public Profile getProfile() {
        return profile;
    }

    public void setProfile(Profile p) {
        profile = p;
        changed();
    }

    public Notices getNotices() {
        return notices;
    }

    public void setNotices(Notices n) {
        notices = n;
        changed();
    }

    // ==== Support chat ======================================================================

    public String getChatTopic() {
        return chatTopic;
    }

    public List<ChatEntry> getMessages() {
        return Collections.unmodifiableList(new ArrayList<>(messages));
    }

    public boolean isTyping() {
        return typing;
    }

    /**
     * Port of openChat(topic, firstMessage). topic "courier" or "general". A non-empty firstMessage
     * is added with the canned intro reply. Goes to the chat screen.
     */
    public void openChat(String topic, String firstMessage) {
        if (typingRunnable != null) handler.removeCallbacks(typingRunnable);
        typing = false;
        chatTopic = topic;
        List<ChatEntry> seed = new ArrayList<>();
        seed.add(agentKey("courier".equals(topic) ? "chat.greetingCourier" : "chat.greetingGeneral"));
        if (firstMessage != null && !firstMessage.isEmpty()) {
            seed.add(new ChatEntry(ChatMessage.ofText(ChatSender.ME, firstMessage), null));
            seed.add(agentKey("chat.introReply"));
        }
        messages = seed;
        go(Screen.CHAT);
    }

    /**
     * Port of sendMessage. Adds the viewer line, then after 1300 ms adds the canned agent reply.
     * The reply is chosen by ChatRules, the same rules as the TS.
     */
    public void sendMessage(ChatMessage m) {
        List<ChatEntry> next = new ArrayList<>(messages);
        next.add(new ChatEntry(m, null));
        messages = next;
        typing = true;

        String quickDoorLower = text("chat.quick1").toLowerCase(Locale.ROOT);
        final String replyKey = "chat.reply" + ChatRules.replyNumber(m, chatTopic, quickDoorLower);

        if (typingRunnable != null) handler.removeCallbacks(typingRunnable);
        typingRunnable = () -> {
            typing = false;
            List<ChatEntry> after = new ArrayList<>(messages);
            after.add(agentKey(replyKey));
            messages = after;
            changed();
        };
        handler.postDelayed(typingRunnable, TYPING_MS);
        changed();
    }

    private static ChatEntry agentKey(String key) {
        return new ChatEntry(ChatMessage.ofText(ChatSender.AGENT, null), key);
    }

    /** Initial chat state. The TS seeds this English literal until the chat is opened. */
    private static List<ChatEntry> greetingMessages() {
        List<ChatEntry> list = new ArrayList<>();
        list.add(new ChatEntry(ChatMessage.ofText(ChatSender.AGENT, GREETING_GENERAL_LITERAL), null));
        return list;
    }

    public int getFaqOpen() {
        return faqOpen;
    }

    /** Index of the open FAQ item (0 is the first). */
    public void setFaqOpen(int index) {
        faqOpen = index;
        changed();
    }

    // ==== Helpers ===========================================================================

    private static <T> boolean nonEmpty(List<T> list) {
        return list != null && !list.isEmpty();
    }

    private static boolean containsAddress(List<Address> list, String id) {
        for (Address a : list) if (a.id.equals(id)) return true;
        return false;
    }

    private static boolean containsPayment(List<PaymentMethod> list, String id) {
        for (PaymentMethod p : list) if (p.id.equals(id)) return true;
        return false;
    }
}
