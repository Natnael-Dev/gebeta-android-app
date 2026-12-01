package app.gebeta.delivery.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Port of the Order type. Mutable plain class so the screen layer can update status and rating
 * in place. Optional TS fields are null when absent. Use copy() before changing a shared order.
 */
public final class Order {
    public String id;
    public String restaurantId;
    public List<CartItem> items;
    public double total;
    public long placedAt;
    public OrderStatus status;
    public String date;
    public Boolean reviewed;
    public String deliveryNote;
    public String scheduleTime;
    public Long deliveredAt;
    public Double discount;
    public Double ratingGiven;
    public String addressLine;
    /** 0 = standard, 1 = priority, 2 = scheduled. Null when absent. */
    public Integer deliveryOption;

    public Order() {
        this.items = new ArrayList<>();
    }

    /** Port of the TS spread {...order}. The items list is copied, the items themselves are shared. */
    public Order copy() {
        Order o = new Order();
        o.id = id;
        o.restaurantId = restaurantId;
        o.items = new ArrayList<>(items);
        o.total = total;
        o.placedAt = placedAt;
        o.status = status;
        o.date = date;
        o.reviewed = reviewed;
        o.deliveryNote = deliveryNote;
        o.scheduleTime = scheduleTime;
        o.deliveredAt = deliveredAt;
        o.discount = discount;
        o.ratingGiven = ratingGiven;
        o.addressLine = addressLine;
        o.deliveryOption = deliveryOption;
        return o;
    }
}
