package app.gebeta.delivery.domain;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Port of src/domain/orders.ts: stage logic, reconciliation, club metrics, rating, date label. */
public final class Orders {

    public static final long STAGE_MS = 12000L;

    public static final List<OrderStage> STAGES = Collections.unmodifiableList(Arrays.asList(
            new OrderStage("Order confirmed", "The kitchen has accepted your order"),
            new OrderStage("Preparing your food", "Chefs are cooking it right now"),
            new OrderStage("On the way", "Dawit picked up your order"),
            new OrderStage("Around the corner", "Less than three minutes away"),
            new OrderStage("Delivered", "Left at your door")));

    /** Fallback fee per restaurant id, used when no live fee map is supplied. */
    private static final Map<String, Double> DEFAULT_RESTAURANT_FEES;

    static {
        Map<String, Double> m = new HashMap<>();
        m.put("gursha", 0.0);
        m.put("nami", 0.0);
        m.put("luna", 45.0);
        m.put("forno", 0.0);
        m.put("field", 35.0);
        m.put("smoke", 60.0);
        m.put("petit", 0.0);
        DEFAULT_RESTAURANT_FEES = Collections.unmodifiableMap(m);
    }

    private static final double BASE_MEMBER_PERK_ETB = 50;

    private Orders() {
    }

    /** Resolves the 0..4 stage index, or -1 when canceled. */
    public static int resolveOrderStage(Order order, long now) {
        if (order.status == OrderStatus.DELIVERED) return 4;
        if (order.status == OrderStatus.CANCELED) return -1;
        long elapsed = Math.max(0L, now - order.placedAt);
        return (int) Math.min(4L, elapsed / STAGE_MS);
    }

    /** Elapsed stage-units (0..4+) for tracking animations and ETA estimates. */
    public static double resolveOrderElapsed(Order order, long now) {
        if (order.status == OrderStatus.DELIVERED) return 4;
        if (order.status == OrderStatus.CANCELED) return 0;
        return Math.max(0d, (double) (now - order.placedAt) / (double) STAGE_MS);
    }

    /**
     * Remaining ETA minutes. Priority (deliveryOption 1) uses a fixed 18 minutes. Otherwise the
     * rounded mean of the restaurant window is used.
     */
    public static int computeOrderEtaMinutes(Order order, int minuteMin, int minuteMax, double elapsed) {
        int baseMinutes = Integer.valueOf(1).equals(order.deliveryOption)
                ? 18
                : (int) Math.round((minuteMin + minuteMax) / 2.0);
        double fraction = 1 - Math.max(0d, elapsed) / 4d;
        return Math.max(1, (int) Math.ceil(baseMinutes * fraction));
    }

    /**
     * Port of reconcileActiveOrders. Active orders whose stage reached 4 become DELIVERED with
     * deliveredAt = placedAt + 4 * STAGE_MS. Returns the same list instance when nothing changed.
     */
    public static List<Order> reconcileActiveOrders(List<Order> orders, long now) {
        boolean changed = false;
        List<Order> next = new ArrayList<>(orders.size());
        for (Order order : orders) {
            if (order.status != OrderStatus.ACTIVE || resolveOrderStage(order, now) < 4) {
                next.add(order);
                continue;
            }
            changed = true;
            Order updated = order.copy();
            updated.status = OrderStatus.DELIVERED;
            updated.deliveredAt = order.placedAt + 4 * STAGE_MS;
            next.add(updated);
        }
        return changed ? next : orders;
    }

    /**
     * Port of computeClubMetrics. restaurantFeeById may be null. A null or missing entry falls back
     * to the built-in fee table, then to 45.
     */
    public static ClubMetrics computeClubMetrics(List<Order> orders, Map<String, Double> restaurantFeeById) {
        int deliveredCount = 0;
        double savedTotal = 0;
        for (Order order : orders) {
            if (order.status != OrderStatus.DELIVERED) continue;
            deliveredCount++;
            double subtotal = 0;
            for (CartItem item : order.items) {
                subtotal += item.getUnit() * item.getQty();
            }
            Double fee = restaurantFeeById == null ? null : restaurantFeeById.get(order.restaurantId);
            if (fee == null) fee = DEFAULT_RESTAURANT_FEES.get(order.restaurantId);
            if (fee == null) fee = 45.0;
            double freeDeliverySaving = subtotal >= Pricing.FREE_DELIVERY_OVER ? fee : 0;
            double promoSaving = Math.max(0, order.discount == null ? 0 : order.discount);
            savedTotal += freeDeliverySaving + promoSaving + BASE_MEMBER_PERK_ETB;
        }

        String tier = "Silver";
        String nextTier = "Gold";
        int targetOrders = 6;
        if (deliveredCount >= 12) {
            tier = "Platinum";
            nextTier = null;
            targetOrders = 12;
        } else if (deliveredCount >= 6) {
            tier = "Gold";
            nextTier = "Platinum";
            targetOrders = 12;
        }

        int remainingOrders = Math.max(0, targetOrders - deliveredCount);
        int progressPct = Math.min(100, (int) Math.round((deliveredCount / (double) targetOrders) * 100));

        return new ClubMetrics(deliveredCount, Pricing.round2(savedTotal), tier, nextTier,
                targetOrders, remainingOrders, progressPct);
    }

    /** Average of ratings in 1..5 rounded to one decimal, or null when there are none. */
    public static Double computeAverageRating(List<Order> orders) {
        double sum = 0;
        int count = 0;
        for (Order o : orders) {
            Double r = o.ratingGiven;
            if (r != null && !r.isNaN() && !r.isInfinite() && r >= 1 && r <= 5) {
                sum += r;
                count++;
            }
        }
        if (count == 0) return null;
        double avg = sum / count;
        return (double) Math.round(avg * 10) / 10.0;
    }

    /**
     * Port of formatOrderDate: month name and day, such as "June 22". Returns "" for a non-finite
     * timestamp. Unknown locale tags fall back to en-US.
     * Note: Intl puts the day first for some locales (e.g. fr: "22 juin"). Java uses the fixed
     * pattern "MMMM d", so the word order can differ for non-English locales.
     */
    public static String formatOrderDate(long ts, String localeTag) {
        Locale locale = localeTag == null || localeTag.trim().isEmpty()
                ? Locale.US
                : Locale.forLanguageTag(localeTag.trim());
        ZonedDateTime zdt = Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault());
        return DateTimeFormatter.ofPattern("MMMM d", locale).format(zdt);
    }

    public static String formatOrderDate(long ts) {
        return formatOrderDate(ts, "en-US");
    }
}
