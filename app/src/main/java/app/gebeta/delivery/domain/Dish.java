package app.gebeta.delivery.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Port of the Dish type. image and thumb hold drawable resource NAMES (see PORT_SPEC). */
public final class Dish {

    /** Port of Dish.option: { title, choices }. */
    public static final class Option {
        private final String title;
        private final List<String> choices;

        public Option(String title, List<String> choices) {
            this.title = title;
            this.choices = Collections.unmodifiableList(new ArrayList<>(choices));
        }

        public String getTitle() {
            return title;
        }

        public List<String> getChoices() {
            return choices;
        }
    }

    private final String id;
    private final String restaurantId;
    private final String name;
    /** Null when the TS field is undefined. */
    private final String local;
    private final String desc;
    private final double price;
    private final String image;
    /** Null when the TS field is undefined. */
    private final String thumb;
    private final int cal;
    /** Null when the TS field is undefined. */
    private final String tag;
    private final Option option;
    private final List<Extra> extras;

    public Dish(String id, String restaurantId, String name, String local, String desc,
                double price, String image, String thumb, int cal, String tag,
                Option option, List<Extra> extras) {
        this.id = id;
        this.restaurantId = restaurantId;
        this.name = name;
        this.local = local;
        this.desc = desc;
        this.price = price;
        this.image = image;
        this.thumb = thumb;
        this.cal = cal;
        this.tag = tag;
        this.option = option;
        this.extras = Collections.unmodifiableList(new ArrayList<>(extras));
    }

    public String getId() { return id; }
    public String getRestaurantId() { return restaurantId; }
    public String getName() { return name; }
    public String getLocal() { return local; }
    public String getDesc() { return desc; }
    public double getPrice() { return price; }
    public String getImage() { return image; }
    public String getThumb() { return thumb; }
    public int getCal() { return cal; }
    public String getTag() { return tag; }
    public Option getOption() { return option; }
    public List<Extra> getExtras() { return extras; }
}
