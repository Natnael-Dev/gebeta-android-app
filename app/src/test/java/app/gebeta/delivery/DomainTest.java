package app.gebeta.delivery;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

import javax.xml.parsers.DocumentBuilderFactory;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.experimental.runners.Enclosed;
import org.junit.runner.RunWith;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import app.gebeta.delivery.domain.Cart;
import app.gebeta.delivery.domain.CartItem;
import app.gebeta.delivery.domain.CartTotals;
import app.gebeta.delivery.domain.ClubMetrics;
import app.gebeta.delivery.domain.Dish;
import app.gebeta.delivery.domain.Extra;
import app.gebeta.delivery.domain.Order;
import app.gebeta.delivery.domain.OrderStatus;
import app.gebeta.delivery.domain.Orders;
import app.gebeta.delivery.domain.Pricing;
import app.gebeta.delivery.domain.Profile;
import app.gebeta.delivery.domain.Sanitize;
import app.gebeta.delivery.domain.Storage;
import app.gebeta.delivery.domain.Validation;
import app.gebeta.delivery.i18n.Languages;
import app.gebeta.delivery.i18n.Strings;
import app.gebeta.delivery.state.KeyValueStore;
import app.gebeta.delivery.state.PersistedCodec;
import app.gebeta.delivery.state.PersistedState;
import app.gebeta.delivery.state.Persistence;

/**
 * JUnit 4 port of tests/domain.test.ts. Six suites (nested classes, run by Enclosed) with the
 * same names and the same 24 tests in the same order.
 *
 * The storage tests run PersistedCodec and Persistence (state/, org.json) against an in-memory
 * store. The i18n tests read app/src/main/res/values*&#47;strings.xml directly, because T.get needs
 * a Context. They use the same key rule and format code as T (i18n/Strings).
 */
@RunWith(Enclosed.class)
public class DomainTest {

    /** In-memory stand-in for SharedPreferences (the TS createMemoryStorage). */
    static final class MemoryStore implements KeyValueStore {
        final Map<String, String> data = new HashMap<>();

        @Override
        public String getString(String key) {
            return data.get(key);
        }

        @Override
        public void putString(String key, String value) {
            data.put(key, value);
        }
    }

    /**
     * Reads res/&lt;folder&gt;/strings.xml into a map from resource name to raw XML text.
     * Gradle runs unit tests from the module directory, so the path is relative to app/.
     */
    static Map<String, String> strings(String folder) {
        try {
            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                    .parse(new File("src/main/res/" + folder + "/strings.xml"));
            NodeList nodes = doc.getElementsByTagName("string");
            Map<String, String> out = new HashMap<>();
            for (int i = 0; i < nodes.getLength(); i++) {
                Element e = (Element) nodes.item(i);
                out.put(e.getAttribute("name"), e.getTextContent());
            }
            return out;
        } catch (Exception e) {
            throw new AssertionError("cannot read res/" + folder, e);
        }
    }

    // ---- Shared fixtures (same as the TS sampleDishA / sampleDishB / makeOrder) ---------------

    static Dish sampleDishA(String thumb) {
        return new Dish("luna-gamberi", "luna", "Spaghetti ai Gamberi", null, "Red Sea prawns",
                800, "/assets/gamberi.webp", thumb, 780,
                null,
                new Dish.Option("Pasta", Arrays.asList("Spaghetti", "Linguine")),
                Arrays.asList(new Extra("Extra prawns", 200), new Extra("Pangrattato", 60)));
    }

    static Dish sampleDishA() {
        return sampleDishA(null);
    }

    static Dish sampleDishB() {
        return new Dish("gursha-doro", "gursha", "Doro Wot", null, "Berbere chicken stew",
                780, "/assets/doro.webp", null, 820,
                null,
                new Dish.Option("Spice level", Arrays.asList("Medium", "Hot")),
                Arrays.asList(new Extra("Extra egg", 50)));
    }

    /** Default order from makeOrder() in the TS test. Callers change fields as needed. */
    static Order makeOrder() {
        Order o = new Order();
        o.id = "GB-1001";
        o.restaurantId = "luna";
        o.items = new ArrayList<>(Collections.singletonList(
                Cart.lineItem(sampleDishA(), 1, "Spaghetti", Collections.<String>emptyList(), null)));
        o.total = 1005;
        o.placedAt = 100_000L;
        o.status = OrderStatus.ACTIVE;
        o.date = "November 26";
        return o;
    }

    static List<CartItem> noExtras(Dish d, int qty, String choice) {
        return Collections.singletonList(
                Cart.lineItem(d, qty, choice, Collections.<String>emptyList(), null));
    }

    /** Local-time Date, like new Date(y, m, d, h, min) in JS (month is 0-based). */
    static Date localDate(int y, int month0, int d, int h, int min) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, month0, d, h, min, 0);
        return c.getTime();
    }

    static final Validation.Translator NONE = null;

    // -----------------------------------------------------------------------------------------

    public static class CartDomain {

        @Test
        public void computesUnitPriceExtrasSortedDeterministicKeyAndSummaryInLineItem() {
            CartItem item = Cart.lineItem(
                    sampleDishA(), 2, "Linguine",
                    Arrays.asList("Pangrattato", "Extra prawns"), "  no chili  ");
            assertEquals(1060.0, item.getUnit(), 0.0);
            assertEquals(2, item.getQty());
            assertEquals("no chili", item.getNote());
            assertEquals("luna-gamberi|Linguine|Extra prawns,Pangrattato|no chili", item.getKey());
            assertEquals("Linguine \u00b7 Pangrattato \u00b7 Extra prawns \u00b7 \u201cno chili\u201d",
                    item.getSummary());
            assertNull(item.getThumb());

            CartItem withThumb = Cart.lineItem(
                    sampleDishA("/assets/thumbs/gamberi.webp"), 1, "Spaghetti",
                    Collections.<String>emptyList(), null);
            assertEquals("/assets/thumbs/gamberi.webp", withThumb.getThumb());
        }

        @Test
        public void returnsZeroedTotalsForEmptyCart() {
            CartTotals t = Cart.calculateTotals(Collections.<CartItem>emptyList(), 45.0, 1, "BITE20");
            assertEquals(0, t.cartCount);
            assertEquals(0.0, t.subtotal, 0.0);
            assertEquals(0.0, t.deliveryFee, 0.0);
            assertEquals(0.0, t.serviceFee, 0.0);
            assertEquals(0.0, t.tax, 0.0);
            assertEquals(0.0, t.discount, 0.0);
            assertEquals(0.0, t.total, 0.0);
        }

        @Test
        public void calculatesDeliveryFeeServiceFeeVatAndFreeDeliveryThreshold() {
            List<CartItem> belowFree = noExtras(sampleDishA(), 1, "Spaghetti"); // 800 ETB < 1000
            CartTotals resBelow = Cart.calculateTotals(belowFree, 45.0, 0, "");
            assertEquals(1, resBelow.cartCount);
            assertEquals(800.0, resBelow.subtotal, 0.0);
            assertEquals(45.0, resBelow.deliveryFee, 0.0);
            assertEquals(40.0, resBelow.serviceFee, 0.0); // 5% of 800
            assertEquals(120.0, resBelow.tax, 0.0);       // 15% of 800
            assertEquals(0.0, resBelow.discount, 0.0);
            assertEquals(1005.0, resBelow.total, 0.0);

            // Above freeDeliveryOver (1000): base delivery fee waived, priority fee still applies
            List<CartItem> aboveFree = Collections.singletonList(
                    Cart.lineItem(sampleDishA(), 2, "Spaghetti", Arrays.asList("Extra prawns"), null));
            CartTotals resPriority = Cart.calculateTotals(aboveFree, 45.0, 1, "");
            assertEquals(2000.0, resPriority.subtotal, 0.0);
            assertEquals(Pricing.PRIORITY_FEE, resPriority.deliveryFee, 0.0);
            assertEquals(100.0, resPriority.serviceFee, 0.0);
            assertEquals(300.0, resPriority.tax, 0.0);
            assertEquals(2460.0, resPriority.total, 0.0);
        }

        @Test
        public void capsServiceFeeAt150AndPromoDiscountAt300() {
            List<CartItem> highValue = Collections.singletonList(
                    Cart.lineItem(sampleDishA(), 4, "Spaghetti", Arrays.asList("Extra prawns"), null)); // 4000
            CartTotals totals = Cart.calculateTotals(highValue, 45.0, 0, "BITE20");
            assertEquals(4000.0, totals.subtotal, 0.0);
            assertEquals(0.0, totals.deliveryFee, 0.0);
            assertEquals(Pricing.SERVICE_CAP, totals.serviceFee, 0.0); // 150
            assertEquals(600.0, totals.tax, 0.0);
            assertEquals(Pricing.PROMO_CAP, totals.discount, 0.0);     // 300 (capped from 800)
            assertEquals(4000 + 0 + 150 + 600 - 300, totals.total, 0.0);
        }

        @Test
        public void ignoresUnknownPromoCodesInCalculateTotals() {
            List<CartItem> items = noExtras(sampleDishA(), 1, "Spaghetti");
            CartTotals totals = Cart.calculateTotals(items, 45.0, 0, "NOTREAL");
            assertEquals(0.0, totals.discount, 0.0);
        }

        @Test
        public void detectsCrossRestaurantBagsCleanly() {
            List<CartItem> empty = Collections.emptyList();
            assertFalse(Cart.isCrossRestaurantCart(empty, "luna"));

            List<CartItem> lunaCart = noExtras(sampleDishA(), 1, "Spaghetti");
            assertFalse(Cart.isCrossRestaurantCart(lunaCart, "luna"));
            assertTrue(Cart.isCrossRestaurantCart(lunaCart, "gursha"));
        }
    }

    // -----------------------------------------------------------------------------------------

    public static class PromoValidation {

        @Test
        public void requiresNonEmptyCartAndValidatesBite20CaseInsensitively() {
            assertFalse(Validation.validatePromo("BITE20", Collections.<CartItem>emptyList(), NONE).valid);

            List<CartItem> cart = noExtras(sampleDishB(), 1, "Hot");
            Validation.PromoResult invalid = Validation.validatePromo("SAVE50", cart, NONE);
            assertFalse(invalid.valid);
            assertEquals("", invalid.code);

            Validation.PromoResult valid = Validation.validatePromo("  bite20 ", cart, NONE);
            assertTrue(valid.valid);
            assertEquals("BITE20", valid.code);
            assertEquals("", valid.error);
        }
    }

    // -----------------------------------------------------------------------------------------

    public static class OrdersDomain {

        @Test
        public void usesStageIntervalsAndResolvesOrderStagesAccurately() {
            assertEquals(12000L, Orders.STAGE_MS);

            Order active = makeOrder();
            active.placedAt = 1000;
            active.status = OrderStatus.ACTIVE;
            assertEquals(0, Orders.resolveOrderStage(active, 500));  // clock skew safe
            assertEquals(0, Orders.resolveOrderStage(active, 1000));
            assertEquals(1, Orders.resolveOrderStage(active, 1000 + Orders.STAGE_MS));
            assertEquals(2, Orders.resolveOrderStage(active, 1000 + 2 * Orders.STAGE_MS));
            assertEquals(3, Orders.resolveOrderStage(active, 1000 + 3 * Orders.STAGE_MS));
            assertEquals(4, Orders.resolveOrderStage(active, 1000 + 4 * Orders.STAGE_MS));
            assertEquals(4, Orders.resolveOrderStage(active, 1000 + 10 * Orders.STAGE_MS));

            Order delivered = makeOrder();
            delivered.status = OrderStatus.DELIVERED;
            assertEquals(4, Orders.resolveOrderStage(delivered, 0));
            Order canceled = makeOrder();
            canceled.status = OrderStatus.CANCELED;
            assertEquals(-1, Orders.resolveOrderStage(canceled, 0));
        }

        @Test
        public void autoTransitionsElapsedActiveOrdersToDeliveredWithExactDeliveredAt() {
            Order activeEarly = makeOrder();
            activeEarly.id = "A1";
            activeEarly.placedAt = 10_000;
            activeEarly.status = OrderStatus.ACTIVE;

            Order activeDone = makeOrder();
            activeDone.id = "A2";
            activeDone.placedAt = 10_000;
            activeDone.status = OrderStatus.ACTIVE;

            Order canceled = makeOrder();
            canceled.id = "C1";
            canceled.placedAt = 10_000;
            canceled.status = OrderStatus.CANCELED;

            long beforeDone = 10_000 + 3 * Orders.STAGE_MS + 5000;
            List<Order> sameRef = new ArrayList<>(Arrays.asList(activeEarly, canceled));
            List<Order> unchanged = Orders.reconcileActiveOrders(sameRef, beforeDone);
            assertEquals(OrderStatus.ACTIVE, unchanged.get(0).status);
            assertEquals(OrderStatus.CANCELED, unchanged.get(1).status);
            assertEquals(2, unchanged.size());

            // Same reference when nothing transitions
            assertSame(sameRef, Orders.reconcileActiveOrders(sameRef, beforeDone));

            long atDone = 10_000 + 4 * Orders.STAGE_MS;
            List<Order> reconciled = Orders.reconcileActiveOrders(
                    new ArrayList<>(Arrays.asList(activeDone, canceled)), atDone);
            assertEquals(OrderStatus.DELIVERED, reconciled.get(0).status);
            assertEquals(Long.valueOf(10_000 + 4 * Orders.STAGE_MS), reconciled.get(0).deliveredAt);
            assertEquals(OrderStatus.CANCELED, reconciled.get(1).status);
        }

        @Test
        public void computesRealGebetaClubMetricsAcrossSilverGoldAndPlatinumTiers() {
            ClubMetrics empty = Orders.computeClubMetrics(Collections.<Order>emptyList(), null);
            assertEquals(0, empty.deliveredCount);
            assertEquals(0.0, empty.savedTotal, 0.0);
            assertEquals("Silver", empty.tier);
            assertEquals("Gold", empty.nextTier);
            assertEquals(6, empty.targetOrders);
            assertEquals(6, empty.remainingOrders);
            assertEquals(0, empty.progressPct);

            // Luna subtotal 1000 >= freeDeliveryOver -> saves fee (45) + discount (200) + base perk (50) = 295
            Order o1 = makeOrder();
            o1.id = "1";
            o1.restaurantId = "luna";
            o1.items = Collections.singletonList(
                    Cart.lineItem(sampleDishA(), 1, "Spaghetti", Arrays.asList("Extra prawns"), null));
            o1.status = OrderStatus.DELIVERED;
            o1.discount = 200.0;

            // Gursha fee 0, discount 0 -> base perk (50)
            Order o2 = makeOrder();
            o2.id = "2";
            o2.restaurantId = "gursha";
            o2.items = noExtras(sampleDishB(), 1, "Hot");
            o2.status = OrderStatus.DELIVERED;

            Order o3 = makeOrder();
            o3.id = "3";
            o3.restaurantId = "gursha";
            o3.status = OrderStatus.DELIVERED;

            Order o4 = makeOrder();
            o4.id = "4";
            o4.restaurantId = "gursha";
            o4.status = OrderStatus.DELIVERED;

            // Active & canceled orders must not count
            Order o5 = makeOrder();
            o5.id = "5";
            o5.status = OrderStatus.ACTIVE;
            o5.discount = 100.0;
            Order o6 = makeOrder();
            o6.id = "6";
            o6.status = OrderStatus.CANCELED;
            o6.discount = 100.0;

            List<Order> fourOrders = Arrays.asList(o1, o2, o3, o4, o5, o6);
            Map<String, Double> fees = new HashMap<>();
            fees.put("luna", 45.0);
            fees.put("gursha", 0.0);

            ClubMetrics silver = Orders.computeClubMetrics(fourOrders, fees);
            assertEquals(4, silver.deliveredCount);
            assertEquals("Silver", silver.tier);
            assertEquals("Gold", silver.nextTier);
            assertEquals(6, silver.targetOrders);
            assertEquals(2, silver.remainingOrders);
            assertEquals(67, silver.progressPct);
            // Order 1 (45 + 200 + 50) + Order 2 (50) + Order 3 (50) + Order 4 (50) = 445
            assertEquals(445.0, silver.savedTotal, 0.0);

            List<Order> sixDelivered = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                Order o = makeOrder();
                o.id = "g-" + i;
                o.status = OrderStatus.DELIVERED;
                sixDelivered.add(o);
            }
            ClubMetrics gold = Orders.computeClubMetrics(sixDelivered, null);
            assertEquals("Gold", gold.tier);
            assertEquals("Platinum", gold.nextTier);
            assertEquals(12, gold.targetOrders);
            assertEquals(6, gold.remainingOrders);
            assertEquals(50, gold.progressPct);

            List<Order> fifteenDelivered = new ArrayList<>();
            for (int i = 0; i < 15; i++) {
                Order o = makeOrder();
                o.id = "p-" + i;
                o.status = OrderStatus.DELIVERED;
                fifteenDelivered.add(o);
            }
            ClubMetrics platinum = Orders.computeClubMetrics(fifteenDelivered, null);
            assertEquals("Platinum", platinum.tier);
            assertNull(platinum.nextTier);
            assertEquals(0, platinum.remainingOrders);
            assertEquals(100, platinum.progressPct);
        }

        @Test
        public void computesAverageUserRatingAndFormatsOrderDates() {
            assertNull(Orders.computeAverageRating(Collections.<Order>emptyList()));

            Order r5 = makeOrder();
            r5.id = "1";
            r5.reviewed = true;
            r5.ratingGiven = 5.0;
            Order r4 = makeOrder();
            r4.id = "2";
            r4.reviewed = true;
            r4.ratingGiven = 4.0;
            Order unrated = makeOrder();
            unrated.id = "3";
            unrated.reviewed = true;
            assertEquals(4.5, Orders.computeAverageRating(Arrays.asList(r5, r4, unrated)), 0.0);

            long sampleTs = java.time.Instant.parse("2026-06-22T12:00:00Z").toEpochMilli();
            assertEquals("June 22", Orders.formatOrderDate(sampleTs, "en-US"));
            String formattedFr = Orders.formatOrderDate(sampleTs, "fr");
            assertTrue(formattedFr.contains("22"));
            assertNotEquals("June 22", formattedFr);
        }

        @Test
        public void computesOrderEtaMinutesUsingRestaurantWindowAndPriorityOverride() {
            Order standardOrder = makeOrder();
            standardOrder.deliveryOption = 0;
            assertEquals(25, Orders.computeOrderEtaMinutes(standardOrder, 20, 30, 0));
            assertEquals(13, Orders.computeOrderEtaMinutes(standardOrder, 20, 30, 2));
            assertEquals(1, Orders.computeOrderEtaMinutes(standardOrder, 20, 30, 4));

            Order priorityOrder = makeOrder();
            priorityOrder.deliveryOption = 1;
            assertEquals(18, Orders.computeOrderEtaMinutes(priorityOrder, 30, 45, 0));
            assertEquals(9, Orders.computeOrderEtaMinutes(priorityOrder, 30, 45, 2));
            assertEquals(1, Orders.computeOrderEtaMinutes(priorityOrder, 30, 45, 5));
        }
    }

    // -----------------------------------------------------------------------------------------

    public static class ValidationDomain {

        @Test
        public void rejectsAllZeroPanShortLongPansAndInvalidLuhnChecksums() {
            assertFalse(Validation.isValidLuhn("0000 0000 0000 0000"));
            assertFalse(Validation.isValidLuhn("000000000000000"));
            assertFalse(Validation.isValidLuhn("4242 4242 4242 42"));   // 14 digits
            assertFalse(Validation.isValidLuhn("42424242424242424242")); // 20 digits
            assertFalse(Validation.isValidLuhn("4242 4242 4242 4241")); // bad Luhn
            assertTrue(Validation.isValidLuhn("4242 4242 4242 4242"));
            assertTrue(Validation.isValidLuhn("3782 8224 6310 005"));   // Amex 15 digits
        }

        @Test
        public void detectsCardBrandsAndValidatesCardFieldsAgainstReferenceDate() {
            assertEquals(Validation.Brand.VISA, Validation.detectCardBrand("4242 4242"));
            assertEquals(Validation.Brand.MASTERCARD, Validation.detectCardBrand("5555 5555"));
            assertEquals(Validation.Brand.MASTERCARD, Validation.detectCardBrand("2221 0000"));
            assertEquals(Validation.Brand.AMEX, Validation.detectCardBrand("3782 8224"));
            assertEquals(Validation.Brand.CARD, Validation.detectCardBrand("6011 0000"));

            Date refNow = localDate(2026, 10, 26, 12, 0); // Nov 26, 2026

            Validation.CardResult zeroCard = Validation.validateCard(
                    new Validation.CardInput("Test Holder", "0000 0000 0000 0000", "12/28", "123"),
                    refNow, NONE);
            assertFalse(zeroCard.valid);
            assertNotNull(zeroCard.errors.get("number"));

            Validation.CardResult expiredCard = Validation.validateCard(
                    new Validation.CardInput("Test Holder", "4242 4242 4242 4242", "10/26", "123"),
                    refNow, NONE);
            assertFalse(expiredCard.valid);
            assertNotNull(expiredCard.errors.get("exp"));

            Validation.CardResult sameMonthCard = Validation.validateCard(
                    new Validation.CardInput("Test Holder", "4242 4242 4242 4242", "11/26", "123"),
                    refNow, NONE);
            assertTrue(sameMonthCard.valid);
            assertEquals(Validation.Brand.VISA, sameMonthCard.brand);
            assertEquals("4242", sameMonthCard.last4);
        }

        @Test
        public void validatesProfileFieldsProperly() {
            Validation.ProfileResult bad = Validation.validateProfile("A", "bad-email", "123", NONE);
            assertFalse(bad.valid);
            assertNotNull(bad.errors.get("name"));
            assertNotNull(bad.errors.get("email"));
            assertNotNull(bad.errors.get("phone"));

            Validation.ProfileResult good = Validation.validateProfile(
                    Storage.DEFAULT_PROFILE.name, Storage.DEFAULT_PROFILE.email,
                    Storage.DEFAULT_PROFILE.phone, NONE);
            assertTrue(good.valid);
        }

        @Test
        public void supportsLocalizedValidationErrorsWhenOptionalTranslatorIsProvided() {
            Map<String, String> am = strings("values-am");
            Map<String, String> en = strings("values");
            Validation.Translator tAm = key -> am.get(Strings.resourceName(key));

            Validation.CardResult cardRes = Validation.validateCard(
                    new Validation.CardInput("", "0000", "bad", "1"), localDate(2026, 10, 26, 0, 0), tAm);
            assertFalse(cardRes.valid);
            assertEquals(tAm.translate("validation.cardNumber"), cardRes.errors.get("number"));
            assertNotEquals(en.get("validation_cardNumber"), cardRes.errors.get("number"));
            assertEquals(tAm.translate("validation.cardExp"), cardRes.errors.get("exp"));
            assertEquals(tAm.translate("validation.cardCvc"), cardRes.errors.get("cvc"));
            assertEquals(tAm.translate("validation.cardName"), cardRes.errors.get("name"));

            Validation.ProfileResult profileRes = Validation.validateProfile("A", "x", "1", tAm);
            assertEquals(tAm.translate("validation.profileName"), profileRes.errors.get("name"));
            assertEquals(tAm.translate("validation.profileEmail"), profileRes.errors.get("email"));
            assertEquals(tAm.translate("validation.profilePhone"), profileRes.errors.get("phone"));

            Validation.PromoResult promoRes = Validation.validatePromo("NOPE",
                    Collections.singletonList(Cart.lineItem(sampleDishA(), 1, "Spaghetti",
                            Collections.<String>emptyList(), null)), tAm);
            assertFalse(promoRes.valid);
            assertEquals(tAm.translate("validation.promoInvalid"), promoRes.error);
        }

        @Test
        public void generatesUpcomingThirtyMinuteScheduleSlotsAtLeast45MinInTheFuture() {
            // 2:00 PM + 45m = 2:45 PM -> first slot 3:00 PM
            Date at2pm = localDate(2026, 10, 26, 14, 0);
            assertEquals(Arrays.asList("3:00 PM", "3:30 PM", "4:00 PM", "4:30 PM"),
                    Validation.getUpcomingScheduleSlots(at2pm, 4));

            // 2:15 PM + 45m = 3:00 PM exact -> first slot 3:00 PM
            Date at215pm = localDate(2026, 10, 26, 14, 15);
            assertEquals("3:00 PM", Validation.getUpcomingScheduleSlots(at215pm, 1).get(0));

            // 2:16 PM + 45m = 3:01 PM -> rounds up to 3:30 PM (never in the past)
            Date at216pm = localDate(2026, 10, 26, 14, 16);
            assertEquals("3:30 PM", Validation.getUpcomingScheduleSlots(at216pm, 1).get(0));

            // Late night rollover across midnight: 11:30 PM + 45m = 12:15 AM -> 12:30 AM
            Date atLate = localDate(2026, 10, 26, 23, 30);
            assertEquals(Arrays.asList("12:30 AM", "1:00 AM", "1:30 AM"),
                    Validation.getUpcomingScheduleSlots(atLate, 3));
        }
    }

    // -----------------------------------------------------------------------------------------

    public static class StorageDomain {

        @Test
        public void migratesLegacyMorselProfileNamesAndEmailToTheDefaultProfile() {
            // Typed port of sanitizeProfile. The TS test feeds the same values as JSON.
            Profile migratedA = Storage.sanitizeProfile(
                    "Selam Tadesse", "selam.tadesse@example.com", "+251 91 123 4548", "");
            assertEquals(Storage.DEFAULT_PROFILE.name, migratedA.name);
            assertEquals(Storage.DEFAULT_PROFILE.email, migratedA.email);

            Profile migratedB = Storage.sanitizeProfile(
                    "Selam Tesfaye", "selam.tesfaye@example.com", "+251 91 123 4548", "javascript:alert(1)");
            assertEquals(Storage.DEFAULT_PROFILE.name, migratedB.name);
            assertEquals(Storage.DEFAULT_PROFILE.email, migratedB.email);
            assertEquals("", migratedB.avatar);

            // Custom user profile is preserved untouched
            Profile custom = Storage.sanitizeProfile(
                    "Abebe Bikila", "abebe@addis.et", "+251 91 555 0000", "");
            assertEquals("Abebe Bikila", custom.name);
            assertEquals("abebe@addis.et", custom.email);
        }

        @Test
        public void stripsSensitiveCardCvcPanFieldsAndMasksAccidentalPanStrings() {
            // Typed port: the Java payment input has no cvc/number/pan fields, so only the
            // label masking is checked here. The TS key-stripping assertions do not apply.
            assertEquals("Visa \u2022\u2022\u2022\u2022 4821",
                    Storage.sanitizePaymentLabel("Visa 4242 4242 4242 4821"));
        }

        @Test
        public void rejectsCorruptPersistedPayloadsSafelyWithoutThrowing() {
            PersistedState none = PersistedCodec.sanitize(null);
            assertNull(none.cart);
            assertNull(none.orders);
            assertNull(PersistedCodec.parse("corrupt").hasOnboarded);

            PersistedState cleaned = PersistedCodec.parse(
                    "{\"hasOnboarded\":\"yes\",\"promo\":\"INVALID\",\"language\":\"Klingon\","
                            + "\"cart\":[{\"bad\":true}],\"orders\":[{\"id\":\"bad\",\"items\":[]}],"
                            + "\"notices\":{\"orders\":false}}");
            assertNull(cleaned.hasOnboarded);
            assertEquals("", cleaned.promo);
            assertNull(cleaned.language);
            assertEquals(Collections.emptyList(), cleaned.cart);
            assertNull(cleaned.orders);
            assertFalse(cleaned.notices.orders);
            assertEquals(Storage.DEFAULT_NOTICES.courier, cleaned.notices.courier);
            assertEquals(Storage.DEFAULT_NOTICES.picks, cleaned.notices.picks);
            assertEquals(Storage.DEFAULT_NOTICES.offers, cleaned.notices.offers);
        }

        @Test
        public void fallsBackOnceFromGebetaStateV1ToLegacyMorselStateV1AndWritesMigratedState() throws Exception {
            MemoryStore store = new MemoryStore();
            store.data.put(Storage.LEGACY_STORAGE_KEY,
                    "{\"hasOnboarded\":true,\"profile\":{\"name\":\"Selam Tadesse\","
                            + "\"email\":\"selam.tadesse@example.com\",\"phone\":\"+251 91 123 4548\","
                            + "\"avatar\":\"\"},\"language\":\"" + Languages.NAME_AMHARIC + "\"}");

            PersistedState loaded = Persistence.load(store);
            assertEquals(Boolean.TRUE, loaded.hasOnboarded);
            assertEquals(Storage.DEFAULT_PROFILE.name, loaded.profile.name);
            assertEquals(Languages.NAME_AMHARIC, loaded.language);

            String persistedNow = store.data.get(Storage.STORAGE_KEY);
            assertNotNull(persistedNow);
            assertEquals(Storage.DEFAULT_PROFILE.name,
                    new JSONObject(persistedNow).getJSONObject("profile").getString("name"));

            PersistedState next = new PersistedState();
            next.promo = "BITE20";
            Persistence.save(store, next);
            assertEquals("BITE20", new JSONObject(store.data.get(Storage.STORAGE_KEY)).getString("promo"));
        }

        @Test
        public void keepsCorruptSavedPayloadAsBackupBeforeTheNextSaveOverwritesIt() throws Exception {
            MemoryStore store = new MemoryStore();
            String corrupt = "{\"hasOnboarded\": tru";
            store.data.put(Storage.STORAGE_KEY, corrupt);

            PersistedState loaded = Persistence.load(store);
            assertNull(loaded.hasOnboarded);
            assertEquals(corrupt, store.data.get(Storage.STORAGE_KEY + ".corrupt"));

            PersistedState next = new PersistedState();
            next.promo = "BITE20";
            Persistence.save(store, next);
            assertEquals(corrupt, store.data.get(Storage.STORAGE_KEY + ".corrupt"));
            assertEquals("BITE20", new JSONObject(store.data.get(Storage.STORAGE_KEY)).getString("promo"));
        }

        @Test
        public void sanitizesMediaUrlsAcrossAvatarsCartItemsOrderItemsAndPaymentLogos() {
            // Rejects unsafe schemes, http://, protocol-relative, stale /src/ dev URLs, SVG scripts/handlers, oversized payloads
            assertEquals("", Sanitize.sanitizeMediaUrl("/src/assets/brands/cbe.png"));
            assertEquals("", Sanitize.sanitizeMediaUrl("/src/assets/eth-doro-wat.jpg"));
            assertEquals("", Sanitize.sanitizeMediaUrl("javascript:alert(1)"));
            assertEquals("", Sanitize.sanitizeMediaUrl("http://example.com/photo.png"));
            assertEquals("", Sanitize.sanitizeMediaUrl("//evil.example/photo.png"));
            assertEquals("", Sanitize.sanitizeMediaUrl("data:text/html,<script>alert(1)</script>"));
            assertEquals("", Sanitize.sanitizeMediaUrl(
                    "data:image/svg+xml,<svg xmlns=\"http://www.w3.org/2000/svg\"></svg>"));
            // SVG is rejected everywhere now, including clean SVG and base64 SVG (no SVG path is ported).
            assertEquals("", Sanitize.sanitizeMediaUrl(
                    "data:image/svg+xml,<svg onload=\"alert(1)\"><script>alert(1)</script></svg>"));
            assertEquals("", Sanitize.sanitizeMediaUrl(
                    "data:image/svg+xml;base64," + java.util.Base64.getEncoder().encodeToString(
                            "<svg onclick=\"alert(1)\"></svg>".getBytes(java.nio.charset.StandardCharsets.UTF_8))));
            assertEquals("", Sanitize.sanitizeMediaUrl(
                    "data:image/svg+xml,%3Csvg%20xmlns=%22http://www.w3.org/2000/svg%22%3E%3Ca%20href=%22JAVASCRIPT:alert(1)%22%3E%3C/a%3E%3C/svg%3E"));
            assertEquals("", Sanitize.sanitizeMediaUrl(
                    "data:image/png;base64," + "A".repeat(250_005)));

            // Preserves valid relative, https, raster data URIs, and clean brand SVG data URIs
            assertEquals("/assets/eth-doro-wat.webp", Sanitize.sanitizeMediaUrl("/assets/eth-doro-wat.webp"));
            assertEquals("https://cdn.gebeta.et/img/logo.webp",
                    Sanitize.sanitizeMediaUrl("https://cdn.gebeta.et/img/logo.webp"));
            assertEquals("data:image/webp;base64,UklGRh4AAABXRUJQVlA4",
                    Sanitize.sanitizeMediaUrl("data:image/webp;base64,UklGRh4AAABXRUJQVlA4"));
            String cleanSvgLogo = "data:image/svg+xml,%3Csvg%20xmlns=%22http://www.w3.org/2000/svg%22%20viewBox=%220%200%2024%2024%22%3E%3Ccircle%20r=%2210%22/%3E%3C/svg%3E";
            assertEquals("", Sanitize.sanitizeMediaUrl(cleanSvgLogo));

            // Not ported here: the TS integration check runs sanitizePersistedState over cart,
            // order and payment JSON. That belongs to the state/ port.
        }
    }

    // -----------------------------------------------------------------------------------------

    public static class I18nDictionary {

        @Test
        public void exposesAll6LanguagesWithArabicMarkedRtlAndOthersLtr() {
            assertEquals(6, Languages.ALL.size());
            Languages.Meta ar = Languages.metaForName(Languages.NAME_ARABIC);
            assertTrue(ar.rtl);
            assertEquals("ar", ar.code);
            assertEquals("Arabic", ar.english);

            for (Languages.Meta meta : Languages.ALL) {
                if (!Languages.NAME_ARABIC.equals(meta.name)) {
                    assertFalse(meta.name, meta.rtl);
                }
                assertEquals(meta.code, Languages.metaForName(meta.name).code);
            }
        }

        @Test
        public void maintainsStrictKeyParityAndCleanCopyAcrossAll6Languages() {
            // Dictionaries are the values*/strings.xml files. They are compiled in, so there is no
            // lazy chunk loading to test on Android (the TS loadLocale import is not needed).
            String[] folders = {"values", "values-am", "values-om", "values-ti", "values-fr", "values-ar"};
            Map<String, Map<String, String>> dicts = new HashMap<>();
            for (String folder : folders) dicts.put(folder, strings(folder));

            Map<String, String> en = dicts.get("values");
            TreeSet<String> enKeys = new TreeSet<>(en.keySet());
            assertTrue(enKeys.size() > 220);

            for (String folder : folders) {
                Map<String, String> dict = dicts.get(folder);
                assertEquals("Key mismatch in " + folder, enKeys, new TreeSet<>(dict.keySet()));
                for (String key : enKeys) {
                    String raw = dict.get(key);
                    assertTrue("Empty translation for " + folder + ":" + key, raw.trim().length() > 0);
                    // Every template must format with positional args (no stray single %).
                    Strings.format(raw, "x", "x", "x");
                }
            }

            assertEquals("1 item", Strings.format(en.get("order_item"), 1));
            assertEquals("3 items", Strings.format(en.get("order_items"), 3));
            assertEquals("Silver", en.get("club_silver"));
            assertEquals("Gold", en.get("club_gold"));
            assertEquals("Platinum", en.get("club_platinum"));
            assertEquals("Scheduled · 8:00 PM", Strings.format(en.get("tracking_scheduledFor"), "8:00 PM"));
            assertEquals("Move delivery pin", en.get("addresses_nudgeLabel"));

            assertTrue(Strings.format(en.get("checkout_prototypeFine")).contains("15%"));
            assertFalse(Strings.format(en.get("checkout_prototypeFine")).toLowerCase(Locale.ROOT)
                    .contains("vat included"));
            for (String demoKey : new String[] {"auth_otpHint", "tracking_protoHint", "chat_simulated",
                    "card_note", "card_prototypeNote", "tracking_callMessage", "tracking_callToast"}) {
                assertFalse("prototype wording in " + demoKey,
                        en.get(demoKey).toLowerCase(Locale.ROOT).contains("prototype"));
            }

            assertEquals("Save Kategna", Strings.format(en.get("favorites_save"), "Kategna"));
            assertEquals("Remove Kategna from saved", Strings.format(en.get("favorites_remove"), "Kategna"));
            assertEquals("1 star", Strings.format(en.get("review_starOne"), 1));
            assertEquals("5 stars", Strings.format(en.get("review_starMany"), 5));
            assertEquals("No Active orders yet", Strings.format(en.get("history_emptyFiltered"), "Active"));
            assertEquals("Digit 2", Strings.format(en.get("auth_digitLabel"), 2));
            assertEquals("Step 2 of 3", Strings.format(en.get("checkout_stepOf"), 2, 3));
            assertEquals("Up to Br 300", Strings.format(en.get("promo_upTo"), "Br 300"));
            assertFalse(en.get("checkout_doneEditing").isEmpty());
            assertEquals("Telebirr", en.get("payment_telebirrLabel"));
            assertFalse(en.get("ui_mainNav").isEmpty());

            assertEquals("ገበታ", dicts.get("values-am").get("app_name"));
            assertEquals("መነሻ", dicts.get("values-am").get("nav_home"));
            assertEquals("الطلبات", dicts.get("values-ar").get("nav_orders"));
            assertTrue(Strings.format(dicts.get("values-ar").get("auth_otpSub"), "guest@example.com")
                    .contains("guest@example.com"));
            assertEquals("Boorsaa", dicts.get("values-om").get("nav_bag"));
            assertEquals("ገበታ", dicts.get("values-ti").get("app_name"));
            assertEquals("Passer la commande", dicts.get("values-fr").get("checkout_placeOrder"));
        }
    }

    // -----------------------------------------------------------------------------------------

}
