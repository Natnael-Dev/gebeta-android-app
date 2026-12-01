package app.gebeta.delivery.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Port of the Restaurant type. minutes is [minuteMin, minuteMax]. */
public final class Restaurant {
    private final String id;
    private final String name;
    private final String cuisine;
    private final String type;
    private final int minuteMin;
    private final int minuteMax;
    private final double rating;
    private final String reviews;
    private final double fee;
    /** 1, 2 or 3. */
    private final int price;
    private final String image;
    private final String thumb;
    private final String blurb;
    private final String initial;
    private final List<Dish> menu;

    public Restaurant(String id, String name, String cuisine, String type, int minuteMin,
                      int minuteMax, double rating, String reviews, double fee, int price,
                      String image, String thumb, String blurb, String initial, List<Dish> menu) {
        this.id = id;
        this.name = name;
        this.cuisine = cuisine;
        this.type = type;
        this.minuteMin = minuteMin;
        this.minuteMax = minuteMax;
        this.rating = rating;
        this.reviews = reviews;
        this.fee = fee;
        this.price = price;
        this.image = image;
        this.thumb = thumb;
        this.blurb = blurb;
        this.initial = initial;
        this.menu = Collections.unmodifiableList(new ArrayList<>(menu));
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getCuisine() { return cuisine; }
    public String getType() { return type; }
    public int getMinuteMin() { return minuteMin; }
    public int getMinuteMax() { return minuteMax; }
    public double getRating() { return rating; }
    public String getReviews() { return reviews; }
    public double getFee() { return fee; }
    public int getPrice() { return price; }
    public String getImage() { return image; }
    public String getThumb() { return thumb; }
    public String getBlurb() { return blurb; }
    public String getInitial() { return initial; }
    public List<Dish> getMenu() { return menu; }
}
