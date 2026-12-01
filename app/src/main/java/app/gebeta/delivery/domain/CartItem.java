package app.gebeta.delivery.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Port of the CartItem type. image and thumb are drawable resource NAMES; thumb may be null. */
public final class CartItem {
    private final String key;
    private final String dishId;
    private final String restaurantId;
    private final String name;
    private final String image;
    private final String thumb;
    private final double unit;
    private final int qty;
    private final String choice;
    private final List<String> extras;
    private final String note;
    private final String summary;

    public CartItem(String key, String dishId, String restaurantId, String name, String image,
                    String thumb, double unit, int qty, String choice, List<String> extras,
                    String note, String summary) {
        this.key = key;
        this.dishId = dishId;
        this.restaurantId = restaurantId;
        this.name = name;
        this.image = image;
        this.thumb = thumb;
        this.unit = unit;
        this.qty = qty;
        this.choice = choice;
        this.extras = Collections.unmodifiableList(new ArrayList<>(extras));
        this.note = note;
        this.summary = summary;
    }

    /** Copy with a new quantity (for setQty / merge logic). */
    public CartItem withQty(int newQty) {
        return new CartItem(key, dishId, restaurantId, name, image, thumb, unit, newQty, choice,
                extras, note, summary);
    }

    public String getKey() { return key; }
    public String getDishId() { return dishId; }
    public String getRestaurantId() { return restaurantId; }
    public String getName() { return name; }
    public String getImage() { return image; }
    public String getThumb() { return thumb; }
    public double getUnit() { return unit; }
    public int getQty() { return qty; }
    public String getChoice() { return choice; }
    public List<String> getExtras() { return extras; }
    public String getNote() { return note; }
    public String getSummary() { return summary; }
}
