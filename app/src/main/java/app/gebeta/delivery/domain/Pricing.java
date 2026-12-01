package app.gebeta.delivery.domain;

/** Port of PRICING and round2 from src/domain/cart.ts. Prices are in ETB (Birr). */
public final class Pricing {

    public static final double FREE_DELIVERY_OVER = 1000;
    public static final double PRIORITY_FEE = 60;
    public static final double SERVICE_RATE = 0.05;
    public static final double SERVICE_CAP = 150;
    public static final double VAT_RATE = 0.15;
    public static final double PROMO_RATE = 0.2;
    public static final double PROMO_CAP = 300;

    private Pricing() {
    }

    /**
     * Same as JS Math.round(n * 100) / 100. Math.round(double) returns long, so the
     * division must be done in floating point.
     */
    public static double round2(double n) {
        return (double) Math.round(n * 100) / 100.0;
    }
}
