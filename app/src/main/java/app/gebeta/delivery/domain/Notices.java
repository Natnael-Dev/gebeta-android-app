package app.gebeta.delivery.domain;

/** Port of the Notices type. */
public final class Notices {
    public final boolean orders;
    public final boolean courier;
    public final boolean picks;
    public final boolean offers;

    public Notices(boolean orders, boolean courier, boolean picks, boolean offers) {
        this.orders = orders;
        this.courier = courier;
        this.picks = picks;
        this.offers = offers;
    }
}
