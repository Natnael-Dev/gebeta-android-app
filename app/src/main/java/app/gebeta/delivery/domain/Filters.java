package app.gebeta.delivery.domain;

/** Port of the Filters type. price 0 means "any". */
public final class Filters {
    public final String sort;
    public final int price;
    public final boolean free;

    public Filters(String sort, int price, boolean free) {
        this.sort = sort;
        this.price = price;
        this.free = free;
    }
}
