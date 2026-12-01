package app.gebeta.delivery.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Port of filterRestaurants from src/store.ts (pure part only). */
public final class Discovery {

    private Discovery() {
    }

    /**
     * Filters by cuisine, price tier, free delivery and a free-text query, then sorts.
     * Sorts: "Fastest delivery" (minuteMin asc), "Top rated" (rating desc), "Lowest fee" (fee asc).
     * Any other value keeps the input order. Sorting is stable, as in JS.
     */
    public static List<Restaurant> filterRestaurants(List<Restaurant> all, String query, String cuisine, Filters f) {
        String q = Sanitize.trim(query == null ? "" : query).toLowerCase(Locale.ROOT);
        List<Restaurant> list = new ArrayList<>();
        for (Restaurant r : all) {
            boolean cuisineOk = "All".equals(cuisine) || r.getCuisine().equals(cuisine);
            boolean priceOk = f.price == 0 || r.getPrice() == f.price;
            boolean freeOk = !f.free || r.getFee() == 0;
            if (cuisineOk && priceOk && freeOk && (q.isEmpty() || matchesQuery(r, q))) {
                list.add(r);
            }
        }

        if ("Fastest delivery".equals(f.sort)) {
            List<Restaurant> sorted = new ArrayList<>(list);
            sorted.sort((a, b) -> Integer.compare(a.getMinuteMin(), b.getMinuteMin()));
            return sorted;
        }
        if ("Top rated".equals(f.sort)) {
            List<Restaurant> sorted = new ArrayList<>(list);
            sorted.sort((a, b) -> Double.compare(b.getRating(), a.getRating()));
            return sorted;
        }
        if ("Lowest fee".equals(f.sort)) {
            List<Restaurant> sorted = new ArrayList<>(list);
            sorted.sort((a, b) -> Double.compare(a.getFee(), b.getFee()));
            return sorted;
        }
        return list;
    }

    private static boolean matchesQuery(Restaurant r, String q) {
        if (r.getName().toLowerCase(Locale.ROOT).contains(q)) return true;
        if (r.getType().toLowerCase(Locale.ROOT).contains(q)) return true;
        if (r.getCuisine().toLowerCase(Locale.ROOT).contains(q)) return true;
        for (Dish d : r.getMenu()) {
            if (d.getName().toLowerCase(Locale.ROOT).contains(q)) return true;
            if (d.getDesc().toLowerCase(Locale.ROOT).contains(q)) return true;
            if (d.getLocal() != null && d.getLocal().toLowerCase(Locale.ROOT).contains(q)) return true;
        }
        return false;
    }
}
