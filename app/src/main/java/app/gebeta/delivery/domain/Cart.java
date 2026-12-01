package app.gebeta.delivery.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Port of src/domain/cart.ts: lineItem, isCrossRestaurantCart, calculateTotals. */
public final class Cart {

    private Cart() {
    }

    /**
     * Port of lineItem. qty is floored and clamped to at least 1 (Math.max(1, Math.floor(qty))).
     * Key format: dishId|choice|sortedExtrasJoinedByComma|trimmedNote.
     * Summary: non-empty parts of [choice, ...extras] joined with " \u00b7 ", plus " \u00b7 \u201cnote\u201d" when set.
     */
    public static CartItem lineItem(Dish d, int qty, String choice, List<String> extras, String note) {
        int safeQty = Math.max(1, qty);
        String normalizedNote = Sanitize.trim(note == null ? "" : note);

        double extrasSum = 0;
        for (Extra e : d.getExtras()) {
            if (extras.contains(e.getName())) {
                extrasSum += e.getPrice();
            }
        }
        double unit = d.getPrice() + extrasSum;

        List<String> sortedExtras = new ArrayList<>(extras);
        Collections.sort(sortedExtras);
        String keyExtras = String.join(",", sortedExtras);

        String key = d.getId() + "|" + choice + "|" + keyExtras + "|" + normalizedNote;

        List<String> parts = new ArrayList<>();
        addIfNonEmpty(parts, choice);
        for (String e : extras) {
            addIfNonEmpty(parts, e);
        }
        String summary = String.join(" \u00b7 ", parts)
                + (normalizedNote.isEmpty() ? "" : " \u00b7 \u201c" + normalizedNote + "\u201d");

        return new CartItem(
                key,
                d.getId(),
                d.getRestaurantId(),
                d.getName(),
                d.getImage(),
                d.getThumb(),
                unit,
                safeQty,
                choice,
                new ArrayList<>(extras),
                normalizedNote,
                summary);
    }

    private static void addIfNonEmpty(List<String> parts, String s) {
        if (s != null && !s.isEmpty()) parts.add(s);
    }

    /** True when the bag already holds items from a different restaurant. */
    public static boolean isCrossRestaurantCart(List<CartItem> cart, String restaurantId) {
        if (cart.isEmpty()) return false;
        for (CartItem item : cart) {
            if (!restaurantId.equals(item.getRestaurantId())) return true;
        }
        return false;
    }

    /** Overload taking a restaurant. Only its fee is used. Null restaurant means fee 0. */
    public static CartTotals calculateTotals(List<CartItem> cart, Restaurant cartRestaurant,
                                             int deliveryOption, String promo) {
        Double fee = cartRestaurant == null ? null : cartRestaurant.getFee();
        return calculateTotals(cart, fee, deliveryOption, promo);
    }

    /**
     * Port of calculateTotals. restaurantFee is the cart restaurant's fee (null means 0).
     * deliveryOption 1 is Priority (adds PRIORITY_FEE). promo is trimmed and upper-cased,
     * and only BITE20 applies a discount.
     */
    public static CartTotals calculateTotals(List<CartItem> cart, Double restaurantFee,
                                             int deliveryOption, String promo) {
        if (cart.isEmpty()) {
            return new CartTotals(0, 0, 0, 0, 0, 0, 0);
        }

        int cartCount = 0;
        double rawSubtotal = 0;
        for (CartItem item : cart) {
            cartCount += item.getQty();
        }
        for (CartItem item : cart) {
            rawSubtotal += item.getUnit() * item.getQty();
        }
        double subtotal = Pricing.round2(rawSubtotal);

        double baseDeliveryFee = subtotal >= Pricing.FREE_DELIVERY_OVER
                ? 0
                : (restaurantFee == null ? 0 : restaurantFee);
        double prioritySurcharge = deliveryOption == 1 ? Pricing.PRIORITY_FEE : 0;
        double deliveryFee = Pricing.round2(baseDeliveryFee + prioritySurcharge);
        double serviceFee = Pricing.round2(
                Math.min(subtotal * Pricing.SERVICE_RATE, Pricing.SERVICE_CAP));
        double tax = Pricing.round2(subtotal * Pricing.VAT_RATE);
        String normalizedPromo = Sanitize.trim(promo == null ? "" : promo).toUpperCase(java.util.Locale.ROOT);
        double discount = "BITE20".equals(normalizedPromo)
                ? Pricing.round2(Math.min(Pricing.PROMO_CAP, subtotal * Pricing.PROMO_RATE))
                : 0;
        double total = Math.max(0, Pricing.round2(subtotal + deliveryFee + serviceFee + tax - discount));

        return new CartTotals(cartCount, subtotal, deliveryFee, serviceFee, tax, discount, total);
    }
}
