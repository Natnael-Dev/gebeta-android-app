package app.gebeta.delivery.domain;

/** Port of ClubMetrics. tier is "Silver" | "Gold" | "Platinum"; nextTier is null at the top tier. */
public final class ClubMetrics {
    public final int deliveredCount;
    public final double savedTotal;
    public final String tier;
    public final String nextTier;
    public final int targetOrders;
    public final int remainingOrders;
    public final int progressPct;

    public ClubMetrics(int deliveredCount, double savedTotal, String tier, String nextTier,
                       int targetOrders, int remainingOrders, int progressPct) {
        this.deliveredCount = deliveredCount;
        this.savedTotal = savedTotal;
        this.tier = tier;
        this.nextTier = nextTier;
        this.targetOrders = targetOrders;
        this.remainingOrders = remainingOrders;
        this.progressPct = progressPct;
    }
}
