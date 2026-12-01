package app.gebeta.delivery.data;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import app.gebeta.delivery.domain.Address;
import app.gebeta.delivery.domain.Cart;
import app.gebeta.delivery.domain.CartItem;
import app.gebeta.delivery.domain.Dish;
import app.gebeta.delivery.domain.Extra;
import app.gebeta.delivery.domain.Order;
import app.gebeta.delivery.domain.OrderStatus;
import app.gebeta.delivery.domain.PaymentKind;
import app.gebeta.delivery.domain.PaymentMethod;
import app.gebeta.delivery.domain.Restaurant;
import app.gebeta.delivery.domain.Sanitize;

/**
 * Port of src/data.ts (catalog, restaurants, dishes, places, seed orders, lookups) and the
 * default addresses/payments from src/store.ts.
 *
 * Image and thumb fields are drawable RESOURCE NAMES (see PORT_SPEC). Resolve them at runtime
 * with getResources().getIdentifier(name, "drawable", packageName). Dish/restaurant thumb
 * and image names come from the TS import paths: root assets have no prefix, dishes/ becomes
 * "dish_", thumbs/ becomes "thumb_", brands/ becomes "brand_".
 */
public final class Catalog {

    // Brand logos (src/assets/brands/*.svg)
    public static final String BRAND_CBE = "brand_cbe";
    public static final String BRAND_GOOGLE = "brand_google";
    public static final String BRAND_MASTERCARD = "brand_mastercard";
    public static final String BRAND_TELEBIRR = "brand_telebirr";
    public static final String BRAND_VISA = "brand_visa";

    public static final String CAMPAIGN_ETHIOPIAN = "eth_campaign";
    public static final String CAMPAIGN_HEAT = "gebeta_campaign";

    public static final List<String> CUISINES = Collections.unmodifiableList(Arrays.asList(
            "All", "Ethiopian", "Japanese", "Italian", "Pizza", "Healthy", "Grill", "Bakery"));

    /** Greeting seeded into a new chat, same as the general greeting in store.ts. */
    public static final String CHAT_GREETING_GENERAL_EN =
            "Selam! I\u2019m Liya from Gebeta. What can I help you with?";

    /** Greeting seeded into a courier chat, same as the courier greeting in store.ts. */
    public static final String CHAT_GREETING_COURIER_EN =
            "Selam! Dawit here \u2014 I\u2019m on my way with your order.";

    private static final Pattern CBE_WORD = Pattern.compile("\\bcbe\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern TELEBIRR_WORD = Pattern.compile("\\btelebirr\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern VISA_START = Pattern.compile("^visa\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern MASTERCARD_START = Pattern.compile("^mastercard\\b", Pattern.CASE_INSENSITIVE);

    // ---- Restaurants and dishes ------------------------------------------------------------

    private static Dish dish(String restaurantId, String id, String name, String desc, double price,
                             String image, String thumb, int cal, Dish.Option option,
                             List<Extra> extras, String tag, String local) {
        return new Dish(id, restaurantId, name, local, desc, price, image, thumb, cal, tag,
                option, extras);
    }

    private static Dish.Option opt(String title, String... choices) {
        return new Dish.Option(title, Arrays.asList(choices));
    }

    private static List<Extra> ex(Extra... extras) {
        return Arrays.asList(extras);
    }

    private static Extra e(String name, double price) {
        return new Extra(name, price);
    }

    private static Restaurant restaurant(String id, String name, String cuisine, String type,
                                         int minMin, int minMax, double rating, String reviews,
                                         double fee, int price, String image, String thumb,
                                         String blurb, String initial, List<Dish> menu) {
        return new Restaurant(id, name, cuisine, type, minMin, minMax, rating, reviews, fee, price,
                image, thumb, blurb, initial, menu);
    }

    /** Port of the restaurants array in src/data.ts. Order matters: restaurants[0] is the fallback. */
    public static final List<Restaurant> RESTAURANTS = Collections.unmodifiableList(Arrays.asList(
            restaurant("gursha", "Gursha House", "Ethiopian", "Ethiopian \u00b7 Injera & wot",
                    20, 30, 4.9, "3.6k", 0, 2, "eth_campaign", "thumb_eth_campaign",
                    "Slow-simmered wot, fresh teff injera every morning, and a coffee ceremony to finish.",
                    "\u1309", Arrays.asList(
                    dish("gursha", "gursha-beyaynetu", "Beyaynetu",
                            "Misir wot, kik alicha, gomen, shiro and atkilt on fresh teff injera",
                            420, "eth_beyaynetu", "thumb_eth_beyaynetu", 640,
                            opt("Injera", "Teff injera", "Mixed grain injera"),
                            ex(e("Extra injera", 40), e("Ayib", 80), e("Awaze", 30)),
                            "Fasting friendly", "\u1260\u12eb\u12ed\u1290\u1271"),
                    dish("gursha", "gursha-doro", "Doro Wot",
                            "Berbere chicken stew slow-cooked in niter kibbeh with a boiled egg",
                            780, "eth_doro_wat", "thumb_eth_doro_wat", 820,
                            opt("Spice level", "Medium", "Hot", "Habesha hot"),
                            ex(e("Extra egg", 50), e("Ayib", 80), e("Extra injera", 40)),
                            "Most loved", "\u12f6\u122e \u12c8\u1325"),
                    dish("gursha", "gursha-kitfo", "Special Kitfo",
                            "Minced beef with mitmita and niter kibbeh, ayib, gomen and kocho",
                            850, "eth_kitfo", "thumb_eth_kitfo", 760,
                            opt("How it\u2019s cooked", "Tire (raw)", "Lebleb (rare)", "Yebesele (cooked)"),
                            ex(e("Kocho", 60), e("Extra ayib", 80)),
                            null, null),
                    dish("gursha", "gursha-tibs", "Derek Tibs",
                            "Seared beef with onion, jalape\u00f1o and rosemary, served sizzling in a shekla",
                            690, "eth_tibs", "thumb_eth_tibs", 710,
                            opt("Cut", "Beef", "Lamb"),
                            ex(e("Awaze", 30), e("Extra injera", 40)),
                            "Sizzling", "\u12f5\u122d\u1245 \u1325\u1265\u1235"),
                    dish("gursha", "gursha-shiro", "Shiro Tegabino",
                            "Thick chickpea stew bubbling in a clay pot, with injera",
                            320, "eth_shiro", "thumb_eth_shiro", 480,
                            opt("Spice level", "Mild", "Medium", "Hot"),
                            ex(e("Extra injera", 40), e("Green chili", 20)),
                            "Vegan", "\u123d\u122e"),
                    dish("gursha", "gursha-buna", "Buna Ceremony",
                            "Freshly roasted coffee brewed in a jebena, served with popcorn \u2014 for two",
                            250, "eth_buna", "thumb_eth_buna", 120,
                            opt("Roast", "Traditional", "Dark"),
                            ex(e("Kolo snack", 60), e("Extra round", 120)),
                            null, "\u1261\u1293"))),

            restaurant("nami", "Nami Kitchen", "Japanese", "Japanese \u00b7 Sushi & ramen",
                    20, 30, 4.8, "2.1k", 0, 3, "dish_nami_hero", "thumb_nami_hero",
                    "Season-led Japanese comfort food, cut and rolled to order every evening.",
                    "N", Arrays.asList(
                    dish("nami", "nami-poke", "Salmon Poke Bowl",
                            "Sushi rice, cured salmon, edamame, pickled cabbage, sesame",
                            980, "dish_nami_poke", "thumb_nami_poke", 620,
                            opt("Base", "Sushi rice", "Brown rice", "Greens"),
                            ex(e("Avocado", 90), e("Soft egg", 60), e("Extra salmon", 320)),
                            "Most loved", null),
                    dish("nami", "nami-ramen", "Shrimp Shoyu Ramen",
                            "Twelve-hour broth, tiger shrimp, ajitama egg, scallion",
                            920, "dish_nami_ramen", "thumb_nami_ramen", 710,
                            opt("Spice level", "Mild", "Medium", "Hot"),
                            ex(e("Extra noodles", 120), e("Chili crisp", 50), e("Extra egg", 60)),
                            null, null),
                    dish("nami", "nami-platter", "Omakase Sushi Platter",
                            "Twenty-four pieces chosen by the chef from today\u2019s market",
                            2400, "dish_nami_platter", "thumb_nami_platter", 840,
                            opt("Soy", "Classic", "Low sodium", "Gluten-free tamari"),
                            ex(e("Fresh wasabi", 90), e("Miso soup", 180)),
                            null, null),
                    dish("nami", "nami-gyoza", "Pan-Fried Gyoza",
                            "Six handmade dumplings with black vinegar",
                            540, "dish_nami_gyoza", "thumb_nami_gyoza", 380,
                            opt("Filling", "Chicken", "Vegetable"),
                            ex(e("Chili oil", 40), e("Six more", 420)),
                            null, null))),

            restaurant("luna", "Luna Trattoria", "Italian", "Italian \u00b7 Handmade pasta",
                    25, 35, 4.8, "1.8k", 45, 3, "dish_luna_gamberi", "thumb_luna_gamberi",
                    "Pasta rolled by hand each morning, sauces that take their time.",
                    "L", Arrays.asList(
                    dish("luna", "luna-gamberi", "Spaghetti ai Gamberi",
                            "Red Sea prawns, chili, cherry tomato, parsley",
                            1350, "dish_luna_gamberi", "thumb_luna_gamberi", 780,
                            opt("Pasta", "Spaghetti", "Linguine", "Gluten-free"),
                            ex(e("Extra prawns", 380), e("Pangrattato", 60)),
                            "Signature", null),
                    dish("luna", "luna-ragu", "Pappardelle Rag\u00f9",
                            "Slow-braised beef, Parmigiano Reggiano",
                            1150, "dish_luna_ragu", "thumb_luna_ragu", 820,
                            opt("Portion", "Regular", "Large"),
                            ex(e("Burrata", 320), e("Truffle oil", 150)),
                            null, null),
                    dish("luna", "luna-farfalle", "Farfalle Estate",
                            "Basil pesto, blistered tomatoes, rocket, pecorino",
                            890, "dish_luna_farfalle", "thumb_luna_farfalle", 590,
                            opt("Pesto", "Classic basil", "Nut-free"),
                            ex(e("Grilled chicken", 240), e("Extra pecorino", 80)),
                            null, null))),

            restaurant("forno", "Forno 22", "Pizza", "Neapolitan \u00b7 Wood-fired",
                    30, 40, 4.7, "3.1k", 0, 2, "dish_forno_hero", "thumb_forno_hero",
                    "Forty-eight-hour dough, blistered in ninety seconds at 480\u00b0C.",
                    "F", Arrays.asList(
                    dish("forno", "forno-margherita", "Margherita",
                            "Tomato, fior di latte, basil, olive oil",
                            750, "dish_forno_margherita", "thumb_forno_margherita", 890,
                            opt("Crust", "Classic", "Well done"),
                            ex(e("Buffalo mozzarella", 220), e("Hot honey", 90)),
                            "Bestseller", null),
                    dish("forno", "forno-rossa", "Rossa Piccante",
                            "Spicy beef salami, red onion, chili, oregano",
                            850, "dish_forno_rossa", "thumb_forno_rossa", 960,
                            opt("Heat", "Medium", "Hot", "Very hot"),
                            ex(e("Awaze drizzle", 40), e("Extra salami", 150)),
                            null, null),
                    dish("forno", "forno-bianca", "Bianca al Tartufo",
                            "Truffle cream, mushrooms, mozzarella, thyme",
                            980, "dish_forno_bianca", "thumb_forno_bianca", 920,
                            opt("Crust", "Classic", "Well done"),
                            ex(e("Shaved truffle", 450), e("Rocket", 60)),
                            null, null))),

            restaurant("field", "Field & Finch", "Healthy", "Healthy \u00b7 Bowls & salads",
                    15, 25, 4.8, "980", 35, 1, "dish_field_harvest", "thumb_field_harvest",
                    "Market produce from Shola, bright dressings, nothing you\u2019ll regret.",
                    "F", Arrays.asList(
                    dish("field", "field-harvest", "Rainbow Harvest Bowl",
                            "Avocado, chickpeas, roasted squash, radish",
                            620, "dish_field_harvest", "thumb_field_harvest", 540,
                            opt("Dressing", "Lemon tahini", "Green goddess", "Miso ginger"),
                            ex(e("Falafel", 120), e("Grilled chicken", 200)),
                            "Fan favorite", null),
                    dish("field", "field-grain", "Market Grain Bowl",
                            "Herbed couscous, green beans, heirloom tomato",
                            580, "dish_field_grain", "thumb_field_grain", 510,
                            opt("Grain", "Couscous", "Quinoa", "Teff"),
                            ex(e("Halloumi", 180), e("Soft egg", 60)),
                            null, null),
                    dish("field", "field-toast", "Smashed Avo & Egg",
                            "Sourdough, jammy eggs, chili flakes, microgreens",
                            450, "dish_field_toast", "thumb_field_toast", 470,
                            opt("Bread", "Sourdough", "Gluten-free"),
                            ex(e("Extra egg", 60), e("Smoked salmon", 280)),
                            null, null),
                    dish("field", "field-greens", "Charred Greens Salad",
                            "Kale, feta, pickled onion, toasted seeds",
                            520, "dish_field_greens", "thumb_field_greens", 390,
                            opt("Size", "Regular", "Large"),
                            ex(e("Grilled chicken", 200), e("Avocado", 90)),
                            null, null))),

            restaurant("smoke", "Smoke & Salt", "Grill", "Grill \u00b7 Fire-cooked",
                    30, 45, 4.6, "1.2k", 60, 3, "dish_smoke_platter", "thumb_smoke_platter",
                    "Wood-fired meats, smoky vegetables, and sauces with a kick.",
                    "S", Arrays.asList(
                    dish("smoke", "smoke-platter", "Mixed Grill Platter",
                            "Chicken, lamb kofta, charred peppers, garlic toum",
                            1650, "dish_smoke_platter", "thumb_smoke_platter", 1180,
                            opt("Sauce", "Garlic toum", "Awaze", "Chimichurri"),
                            ex(e("Flatbread", 90), e("Extra kofta", 320)),
                            "Built to share", null),
                    dish("smoke", "smoke-steak", "Steak Frites",
                            "Grass-fed sirloin, rosemary fries, caf\u00e9 de Paris butter",
                            1890, "dish_smoke_steak", "thumb_smoke_steak", 1050,
                            opt("Temperature", "Medium rare", "Medium", "Well done"),
                            ex(e("Peppercorn sauce", 120), e("Side salad", 180)),
                            null, null),
                    dish("smoke", "smoke-beef", "Seared Beef Salad",
                            "Flank steak, herbs, chili-lime dressing, cashews",
                            980, "dish_smoke_beef", "thumb_smoke_beef", 610,
                            opt("Spice", "Mild", "Medium", "Hot"),
                            ex(e("Sticky rice", 120), e("Extra beef", 320)),
                            null, null))),

            restaurant("petit", "Petit Four", "Bakery", "Bakery \u00b7 Cakes & bread",
                    15, 25, 4.9, "760", 0, 1, "dish_petit_cake", "thumb_petit_cake",
                    "Butter, flour, patience. Baked through the night in Bole.",
                    "P", Arrays.asList(
                    dish("petit", "petit-cake", "Raspberry Cream Cake",
                            "Vanilla sponge, raspberry jam, Chantilly cream",
                            280, "dish_petit_cake", "thumb_petit_cake", 430,
                            opt("Size", "Slice", "Double slice"),
                            ex(e("Fresh berries", 90), e("Candle", 20)),
                            "Sells out", null),
                    dish("petit", "petit-loaf", "Country Sourdough",
                            "Seeded, naturally leavened, baked this morning",
                            320, "dish_petit_loaf", "thumb_petit_loaf", 1200,
                            opt("Slicing", "Whole loaf", "Sliced"),
                            ex(e("Cultured butter", 120), e("Honey", 90)),
                            null, null)))));

    /** All dishes across restaurants, in menu order (allDishes in data.ts). */
    public static final List<Dish> ALL_DISHES;

    static {
        List<Dish> all = new ArrayList<>();
        for (Restaurant r : RESTAURANTS) {
            all.addAll(r.getMenu());
        }
        ALL_DISHES = Collections.unmodifiableList(all);
    }

    /** Port of findRestaurant: unknown id falls back to restaurants[0]. */
    public static Restaurant findRestaurant(String id) {
        for (Restaurant r : RESTAURANTS) {
            if (r.getId().equals(id)) return r;
        }
        return RESTAURANTS.get(0);
    }

    /** Port of findDish: unknown id falls back to allDishes[0]. */
    public static Dish findDish(String id) {
        for (Dish d : ALL_DISHES) {
            if (d.getId().equals(id)) return d;
        }
        return ALL_DISHES.get(0);
    }

    /**
     * Port of thumbOf: the first matching dish's thumb, else the restaurant's thumb with the same id.
     * Returns null when neither has one.
     */
    public static String thumbOf(String id) {
        for (Dish d : ALL_DISHES) {
            if (d.getId().equals(id)) {
                if (d.getThumb() != null) return d.getThumb();
                break;
            }
        }
        for (Restaurant r : RESTAURANTS) {
            if (r.getId().equals(id)) return r.getThumb();
        }
        return null;
    }

    /** Fee per restaurant id, the RESTAURANT_FEE_BY_ID map from store.ts. */
    public static Map<String, Double> restaurantFeeById() {
        Map<String, Double> m = new HashMap<>();
        for (Restaurant r : RESTAURANTS) {
            m.put(r.getId(), r.getFee());
        }
        return m;
    }

    /**
     * Port of filterRestaurants with the catalog list. See app.gebeta.delivery.domain.Discovery
     * for the pure function that takes any list.
     */
    public static List<Restaurant> filterRestaurants(String query, String cuisine,
                                                     app.gebeta.delivery.domain.Filters f) {
        return app.gebeta.delivery.domain.Discovery.filterRestaurants(RESTAURANTS, query, cuisine, f);
    }

    // ---- Places ------------------------------------------------------------------------------

    /** Port of the places list in src/data.ts. */
    public static final List<Place> PLACES = Collections.unmodifiableList(Arrays.asList(
            new Place("Bole Atlas, Building 14", "Bole, Addis Ababa"),
            new Place("Edna Mall area", "Bole Medhanialem, Addis Ababa"),
            new Place("Kazanchis Business District", "Kirkos, Addis Ababa"),
            new Place("Sarbet, Mekanisa Road", "Nifas Silk-Lafto, Addis Ababa"),
            new Place("CMC Michael", "Yeka, Addis Ababa"),
            new Place("Piassa, Churchill Avenue", "Arada, Addis Ababa"),
            new Place("Old Airport, Wello Sefer", "Kirkos, Addis Ababa"),
            new Place("Megenagna Square", "Yeka, Addis Ababa"),
            new Place("Arat Kilo, Sidist Kilo Road", "Arada, Addis Ababa")));

    // ---- Seed orders -------------------------------------------------------------------------

    private static Order seed(String id, String restaurantId, List<CartItem> items, String date,
                              Boolean reviewed) {
        double fee = findRestaurant(restaurantId).getFee();
        Order o = new Order();
        o.id = id;
        o.restaurantId = restaurantId;
        o.items = items;
        o.total = Cart.calculateTotals(items, fee, 0, "").total;
        o.placedAt = 0L;
        o.status = OrderStatus.DELIVERED;
        o.date = date;
        o.reviewed = reviewed;
        return o;
    }

    /** Port of seedOrders. Totals are computed with the same formula as checkout. */
    public static final List<Order> SEED_ORDERS = Collections.unmodifiableList(Arrays.asList(
            seed("GB-2902", "gursha", Arrays.asList(
                    Cart.lineItem(findDish("gursha-doro"), 1, "Hot", Arrays.asList("Extra egg"), null),
                    Cart.lineItem(findDish("gursha-beyaynetu"), 1, "Teff injera", Collections.<String>emptyList(), null)),
                    "June 22", Boolean.TRUE),
            seed("GB-2841", "nami", Arrays.asList(
                    Cart.lineItem(findDish("nami-poke"), 1, "Sushi rice", Arrays.asList("Avocado"), null),
                    Cart.lineItem(findDish("nami-gyoza"), 1, "Chicken", Collections.<String>emptyList(), null)),
                    "June 21", Boolean.TRUE),
            seed("LT-1839", "luna", Arrays.asList(
                    Cart.lineItem(findDish("luna-gamberi"), 1, "Spaghetti", Collections.<String>emptyList(), null),
                    Cart.lineItem(findDish("luna-farfalle"), 1, "Classic basil", Collections.<String>emptyList(), null)),
                    "June 18", Boolean.TRUE),
            seed("FF-1544", "field", Arrays.asList(
                    Cart.lineItem(findDish("field-harvest"), 1, "Lemon tahini", Collections.<String>emptyList(), null)),
                    "May 28", null)));

    // ---- Defaults from store.ts --------------------------------------------------------------

    /** DEFAULT_ADDRESSES from store.ts. */
    public static final List<Address> DEFAULT_ADDRESSES = Collections.unmodifiableList(Arrays.asList(
            new Address("home", "Home", "Bole Atlas, Building 14", "Bole, Addis Ababa",
                    "Apt 4B", "Leave at the door"),
            new Address("work", "Work", "Kazanchis Business District", "Kirkos, Addis Ababa",
                    "Floor 6", "Front desk")));

    /** DEFAULT_PAYMENTS from store.ts. */
    public static final List<PaymentMethod> DEFAULT_PAYMENTS = Collections.unmodifiableList(Arrays.asList(
            new PaymentMethod("cbe", "CBE Birr", "Wallet \u00b7 +251 91 \u2022\u2022 \u2022\u2022 48",
                    PaymentKind.WALLET, BRAND_CBE, Boolean.FALSE),
            new PaymentMethod("telebirr", "Telebirr", "+251 91 \u00b7\u2022\u2022\u2022 48",
                    PaymentKind.WALLET, BRAND_TELEBIRR, Boolean.FALSE),
            new PaymentMethod("visa", "Visa \u2022\u2022\u2022\u2022 4821", "Expires 09/28",
                    PaymentKind.CARD, BRAND_VISA, Boolean.FALSE),
            new PaymentMethod("cash", "Cash on delivery", "Pay the courier in Birr",
                    PaymentKind.CASH, null, Boolean.FALSE)));

    /**
     * Port of resolvePaymentLogo: known brand ids and labels map to brand logos. Other logos are
     * kept as given. The TS also sanitizes user-supplied logo URLs. That step belongs to the
     * state layer, because it works on persisted strings.
     */
    public static String resolvePaymentLogo(PaymentMethod pm) {
        String label = pm.label == null ? "" : pm.label;
        if ("cbe".equals(pm.id) || CBE_WORD.matcher(label).find()) return BRAND_CBE;
        if ("telebirr".equals(pm.id) || TELEBIRR_WORD.matcher(label).find()) return BRAND_TELEBIRR;
        if (pm.kind == PaymentKind.CARD) {
            if ("visa".equals(pm.id) || VISA_START.matcher(label).find()) return BRAND_VISA;
            if (MASTERCARD_START.matcher(label).find()) return BRAND_MASTERCARD;
        }
        if (pm.logo == null || Sanitize.trim(pm.logo).isEmpty()) return null;
        return pm.logo;
    }

    /** Port of hydratePaymentMethod: replaces the logo with the resolved one (null removes it). */
    public static PaymentMethod hydratePaymentMethod(PaymentMethod pm) {
        return pm.withLogo(resolvePaymentLogo(pm));
    }

    /** Port of hydrateCartItem media lookup: the catalog image and thumb for a dish id. */
    public static CartItem hydrateCartItem(CartItem item) {
        for (Dish d : ALL_DISHES) {
            if (d.getId().equals(item.getDishId())) {
                // TS spreads the old item first, so a missing media thumb keeps the item's thumb.
                String thumb = d.getThumb() != null ? d.getThumb() : item.getThumb();
                return new CartItem(item.getKey(), item.getDishId(), item.getRestaurantId(),
                        item.getName(), d.getImage(), thumb, item.getUnit(), item.getQty(),
                        item.getChoice(), item.getExtras(), item.getNote(), item.getSummary());
            }
        }
        return item;
    }

    /** Copy of an order with hydrated items (store.ts hydrateOrder). */
    public static Order hydrateOrder(Order order) {
        Order o = order.copy();
        List<CartItem> items = new ArrayList<>(order.items.size());
        for (CartItem i : order.items) items.add(hydrateCartItem(i));
        o.items = items;
        return o;
    }

    private Catalog() {
    }
}
