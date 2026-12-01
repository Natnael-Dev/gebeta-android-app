package app.gebeta.delivery.domain;

/** Port of CartTotals from src/domain/cart.ts. */
public final class CartTotals {
    public final int cartCount;
    public final double subtotal;
    public final double deliveryFee;
    public final double serviceFee;
    public final double tax;
    public final double discount;
    public final double total;

    public CartTotals(int cartCount, double subtotal, double deliveryFee, double serviceFee,
                      double tax, double discount, double total) {
        this.cartCount = cartCount;
        this.subtotal = subtotal;
        this.deliveryFee = deliveryFee;
        this.serviceFee = serviceFee;
        this.tax = tax;
        this.discount = discount;
        this.total = total;
    }
}
