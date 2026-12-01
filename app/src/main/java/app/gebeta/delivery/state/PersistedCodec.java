package app.gebeta.delivery.state;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import app.gebeta.delivery.domain.Address;
import app.gebeta.delivery.domain.CartItem;
import app.gebeta.delivery.domain.Notices;
import app.gebeta.delivery.domain.Order;
import app.gebeta.delivery.domain.OrderStatus;
import app.gebeta.delivery.domain.PaymentKind;
import app.gebeta.delivery.domain.PaymentMethod;
import app.gebeta.delivery.domain.Profile;
import app.gebeta.delivery.domain.Sanitize;
import app.gebeta.delivery.domain.Storage;
import app.gebeta.delivery.i18n.Languages;

/**
 * Port of sanitizePersistedState and the JSON side of storage.ts. Works on org.json, so it is
 * allowed only in the state package. Unknown or malformed input is dropped field by field, never
 * thrown. A bad payload comes back as an empty PersistedState.
 */
public final class PersistedCodec {

    private static final int MAX_MEDIA_URL = Sanitize.DEFAULT_MEDIA_URL_MAX_LEN;

    private PersistedCodec() {
    }

    /** Parses and sanitizes a raw JSON string. Returns an empty state when the text is not valid. */
    public static PersistedState parse(String raw) {
        if (raw == null) return new PersistedState();
        try {
            return sanitize(new JSONObject(raw));
        } catch (JSONException e) {
            return new PersistedState();
        }
    }

    /** Port of sanitizePersistedState. Accepts any parsed JSON value. Non-objects give an empty state. */
    public static PersistedState sanitize(Object raw) {
        PersistedState out = new PersistedState();
        if (!(raw instanceof JSONObject)) return out;
        JSONObject o = (JSONObject) raw;

        Object hasOnboarded = o.opt("hasOnboarded");
        if (hasOnboarded instanceof Boolean) out.hasOnboarded = (Boolean) hasOnboarded;

        JSONArray cartArr = optArray(o, "cart");
        if (cartArr != null) {
            List<CartItem> cart = new ArrayList<>();
            for (int i = 0; i < cartArr.length(); i++) {
                CartItem item = decodeCartItem(cartArr.opt(i));
                if (item != null) cart.add(item);
            }
            out.cart = cart;
        }

        out.favR = asStringArray(o, "favR");
        out.favD = asStringArray(o, "favD");

        Object promo = o.opt("promo");
        if (promo instanceof String) {
            out.promo = Sanitize.trim((String) promo).toUpperCase(Locale.ROOT).equals("BITE20") ? "BITE20" : "";
        }

        Object deliveryNote = o.opt("deliveryNote");
        if (deliveryNote instanceof String) out.deliveryNote = slice((String) deliveryNote, 300);

        JSONArray addrArr = optArray(o, "addresses");
        if (addrArr != null) {
            List<Address> addresses = new ArrayList<>();
            for (int i = 0; i < addrArr.length(); i++) {
                Address a = decodeAddress(addrArr.opt(i));
                if (a != null) addresses.add(a);
            }
            if (!addresses.isEmpty()) out.addresses = addresses;
        }

        out.addressId = asNonEmptyString(o, "addressId");

        JSONArray payArr = optArray(o, "payments");
        if (payArr != null) {
            List<PaymentMethod> payments = new ArrayList<>();
            for (int i = 0; i < payArr.length(); i++) {
                PaymentMethod pm = decodePayment(payArr.opt(i));
                if (pm != null) payments.add(pm);
            }
            if (!payments.isEmpty()) out.payments = payments;
        }

        out.paymentId = asNonEmptyString(o, "paymentId");

        JSONArray orderArr = optArray(o, "orders");
        if (orderArr != null) {
            List<Order> orders = new ArrayList<>();
            for (int i = 0; i < orderArr.length(); i++) {
                Order order = decodeOrder(orderArr.opt(i));
                if (order != null) orders.add(order);
            }
            if (!orders.isEmpty()) out.orders = orders;
        }

        Object profile = o.opt("profile");
        if (profile instanceof JSONObject) {
            JSONObject p = (JSONObject) profile;
            out.profile = Storage.sanitizeProfile(
                    stringOrEmpty(p.opt("name")),
                    stringOrEmpty(p.opt("email")),
                    stringOrEmpty(p.opt("phone")),
                    stringOrEmpty(p.opt("avatar")));
        }

        Object notices = o.opt("notices");
        if (notices instanceof JSONObject) {
            JSONObject n = (JSONObject) notices;
            Notices d = Storage.DEFAULT_NOTICES;
            out.notices = new Notices(
                    boolOr(n.opt("orders"), d.orders),
                    boolOr(n.opt("courier"), d.courier),
                    boolOr(n.opt("picks"), d.picks),
                    boolOr(n.opt("offers"), d.offers));
        }

        Object language = o.opt("language");
        if (language instanceof String && Languages.isValidName((String) language)) {
            out.language = (String) language;
        }

        return out;
    }

    /**
     * Serializes a state the way savePersistedState does: encode, sanitize, encode again. The
     * second pass applies the same rules as the TS save (PAN masking, length caps, media URLs).
     */
    public static String toJson(PersistedState state) {
        return encode(sanitize(encode(state))).toString();
    }

    // ---- Encoding (typed state -> JSON) -----------------------------------------------------

    /** Typed state to a JSON object. Null fields are left out. */
    static JSONObject encode(PersistedState s) {
        JSONObject o = new JSONObject();
        try {
            if (s.hasOnboarded != null) o.put("hasOnboarded", s.hasOnboarded.booleanValue());
            if (s.cart != null) {
                JSONArray a = new JSONArray();
                for (CartItem c : s.cart) a.put(encodeCartItem(c));
                o.put("cart", a);
            }
            if (s.favR != null) o.put("favR", new JSONArray(s.favR));
            if (s.favD != null) o.put("favD", new JSONArray(s.favD));
            if (s.promo != null) o.put("promo", s.promo);
            if (s.deliveryNote != null) o.put("deliveryNote", s.deliveryNote);
            if (s.addresses != null) {
                JSONArray a = new JSONArray();
                for (Address addr : s.addresses) a.put(encodeAddress(addr));
                o.put("addresses", a);
            }
            if (s.addressId != null) o.put("addressId", s.addressId);
            if (s.payments != null) {
                JSONArray a = new JSONArray();
                for (PaymentMethod pm : s.payments) a.put(encodePayment(pm));
                o.put("payments", a);
            }
            if (s.paymentId != null) o.put("paymentId", s.paymentId);
            if (s.orders != null) {
                JSONArray a = new JSONArray();
                for (Order order : s.orders) a.put(encodeOrder(order));
                o.put("orders", a);
            }
            if (s.profile != null) {
                JSONObject p = new JSONObject();
                p.put("name", s.profile.name);
                p.put("email", s.profile.email);
                p.put("phone", s.profile.phone);
                p.put("avatar", s.profile.avatar);
                o.put("profile", p);
            }
            if (s.notices != null) {
                JSONObject n = new JSONObject();
                n.put("orders", s.notices.orders);
                n.put("courier", s.notices.courier);
                n.put("picks", s.notices.picks);
                n.put("offers", s.notices.offers);
                o.put("notices", n);
            }
            if (s.language != null) o.put("language", s.language);
        } catch (JSONException e) {
            // Only thrown for NaN or infinite numbers, which typed state never holds.
            throw new IllegalStateException(e);
        }
        return o;
    }

    private static JSONObject encodeCartItem(CartItem c) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("key", c.getKey());
        o.put("dishId", c.getDishId());
        o.put("restaurantId", c.getRestaurantId());
        o.put("name", c.getName());
        o.put("image", c.getImage() == null ? "" : c.getImage());
        if (c.getThumb() != null) o.put("thumb", c.getThumb());
        o.put("unit", c.getUnit());
        o.put("qty", c.getQty());
        o.put("choice", c.getChoice() == null ? "" : c.getChoice());
        o.put("extras", new JSONArray(c.getExtras()));
        o.put("note", c.getNote() == null ? "" : c.getNote());
        o.put("summary", c.getSummary() == null ? "" : c.getSummary());
        return o;
    }

    private static JSONObject encodeAddress(Address a) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", a.id);
        o.put("label", a.label);
        o.put("line1", a.line1);
        o.put("line2", a.line2);
        o.put("apt", a.apt);
        o.put("instructions", a.instructions);
        return o;
    }

    private static JSONObject encodePayment(PaymentMethod pm) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", pm.id);
        o.put("label", pm.label);
        o.put("detail", pm.detail == null ? "" : pm.detail);
        o.put("kind", pm.kind.name().toLowerCase(Locale.ROOT));
        if (pm.logo != null) o.put("logo", pm.logo);
        if (pm.removable != null) o.put("removable", pm.removable.booleanValue());
        return o;
    }

    private static JSONObject encodeOrder(Order order) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", order.id);
        o.put("restaurantId", order.restaurantId);
        JSONArray items = new JSONArray();
        for (CartItem i : order.items) items.put(encodeCartItem(i));
        o.put("items", items);
        o.put("total", order.total);
        o.put("placedAt", order.placedAt);
        o.put("status", order.status.getWire());
        o.put("date", order.date == null ? "" : order.date);
        if (order.reviewed != null) o.put("reviewed", order.reviewed.booleanValue());
        if (order.deliveryNote != null) o.put("deliveryNote", order.deliveryNote);
        if (order.scheduleTime != null) o.put("scheduleTime", order.scheduleTime);
        if (order.deliveredAt != null) o.put("deliveredAt", order.deliveredAt.longValue());
        if (order.discount != null) o.put("discount", order.discount.doubleValue());
        if (order.ratingGiven != null) o.put("ratingGiven", order.ratingGiven.doubleValue());
        if (order.addressLine != null) o.put("addressLine", order.addressLine);
        if (order.deliveryOption != null) o.put("deliveryOption", order.deliveryOption.intValue());
        return o;
    }

    // ---- Decoding (JSON -> typed, with the TS rules) ----------------------------------------

    private static CartItem decodeCartItem(Object raw) {
        if (!(raw instanceof JSONObject)) return null;
        JSONObject o = (JSONObject) raw;
        String key = asNonEmptyString(o, "key");
        String dishId = asNonEmptyString(o, "dishId");
        String restaurantId = asNonEmptyString(o, "restaurantId");
        String name = asNonEmptyString(o, "name");
        Object image = o.opt("image");
        Double unit = asFiniteNonNegative(o, "unit");
        Double qty = asFiniteNonNegative(o, "qty");
        if (key == null || dishId == null || restaurantId == null || name == null
                || !(image instanceof String) || unit == null || qty == null || qty < 1) {
            return null;
        }

        String safeImage = Sanitize.sanitizeMediaUrl((String) image);
        String thumb = Sanitize.sanitizeMediaUrl(stringOrEmpty(o.opt("thumb")));
        String choice = stringOrEmpty(o.opt("choice"));
        List<String> extras = new ArrayList<>();
        JSONArray extraArr = optArray(o, "extras");
        if (extraArr != null) {
            for (int i = 0; i < extraArr.length(); i++) {
                Object e = extraArr.opt(i);
                if (e instanceof String) extras.add((String) e);
            }
        }
        String note = slice(stringOrEmpty(o.opt("note")), 300);
        String summary;
        Object rawSummary = o.opt("summary");
        if (rawSummary instanceof String) {
            summary = (String) rawSummary;
        } else {
            StringBuilder sb = new StringBuilder();
            List<String> parts = new ArrayList<>();
            if (!choice.isEmpty()) parts.add(choice);
            parts.addAll(extras);
            for (int i = 0; i < parts.size(); i++) {
                if (i > 0) sb.append(" · ");
                sb.append(parts.get(i));
            }
            if (!note.isEmpty()) sb.append(" · “").append(note).append("”");
            summary = sb.toString();
        }

        int safeQty = Math.max(1, (int) Math.floor(qty));
        return new CartItem(key, dishId, restaurantId, name, safeImage,
                thumb.isEmpty() ? null : thumb, unit, safeQty, choice, extras, note, summary);
    }

    private static Address decodeAddress(Object raw) {
        if (!(raw instanceof JSONObject)) return null;
        JSONObject o = (JSONObject) raw;
        String id = asNonEmptyString(o, "id");
        String line1 = asNonEmptyString(o, "line1");
        if (id == null || line1 == null) return null;
        String label = asNonEmptyString(o, "label");
        return new Address(
                id,
                label == null ? "Home" : label,
                slice(line1, 200),
                Sanitize.trim(slice(stringOrEmpty(o.opt("line2")), 200)),
                Sanitize.trim(slice(stringOrEmpty(o.opt("apt")), 100)),
                Sanitize.trim(slice(stringOrEmpty(o.opt("instructions")), 300)));
    }

    private static PaymentMethod decodePayment(Object raw) {
        if (!(raw instanceof JSONObject)) return null;
        JSONObject o = (JSONObject) raw;
        String id = asNonEmptyString(o, "id");
        String rawLabel = asNonEmptyString(o, "label");
        Object rawKind = o.opt("kind");
        PaymentKind kind = null;
        if (rawKind instanceof String) {
            for (PaymentKind k : PaymentKind.values()) {
                if (k.name().toLowerCase(Locale.ROOT).equals(rawKind)) kind = k;
            }
        }
        if (id == null || rawLabel == null || kind == null) return null;

        String label = Storage.sanitizePaymentLabel(rawLabel);
        String detail = Storage.sanitizePaymentDetail(stringOrEmpty(o.opt("detail")));
        String logo = Sanitize.sanitizeMediaUrl(stringOrEmpty(o.opt("logo")), true, MAX_MEDIA_URL);
        Object removable = o.opt("removable");
        Boolean removableFlag = removable instanceof Boolean ? (Boolean) removable : null;
        return new PaymentMethod(id, label, detail, kind, logo.isEmpty() ? null : logo, removableFlag);
    }

    private static Order decodeOrder(Object raw) {
        if (!(raw instanceof JSONObject)) return null;
        JSONObject o = (JSONObject) raw;
        String id = asNonEmptyString(o, "id");
        String restaurantId = asNonEmptyString(o, "restaurantId");
        Double total = asFiniteNonNegative(o, "total");
        Double placedAt = asFiniteNonNegative(o, "placedAt");
        Object rawStatus = o.opt("status");
        OrderStatus status = null;
        if (rawStatus instanceof String) {
            for (OrderStatus s : OrderStatus.values()) {
                if (s.getWire().equals(rawStatus)) status = s;
            }
        }
        JSONArray itemArr = optArray(o, "items");
        if (id == null || restaurantId == null || total == null || placedAt == null
                || status == null || itemArr == null) {
            return null;
        }

        List<CartItem> items = new ArrayList<>();
        for (int i = 0; i < itemArr.length(); i++) {
            CartItem item = decodeCartItem(itemArr.opt(i));
            if (item != null) items.add(item);
        }
        if (items.isEmpty()) return null;

        Order order = new Order();
        order.id = id;
        order.restaurantId = restaurantId;
        order.items = items;
        order.total = total;
        order.placedAt = placedAt.longValue();
        order.status = status;
        Object date = o.opt("date");
        order.date = date instanceof String ? (String) date : "";

        Object reviewed = o.opt("reviewed");
        if (reviewed instanceof Boolean) order.reviewed = (Boolean) reviewed;
        Object note = o.opt("deliveryNote");
        if (note instanceof String && !Sanitize.trim((String) note).isEmpty()) {
            order.deliveryNote = slice((String) note, 300);
        }
        Object schedule = o.opt("scheduleTime");
        if (schedule instanceof String && !Sanitize.trim((String) schedule).isEmpty()) {
            order.scheduleTime = slice((String) schedule, 40);
        }
        Double deliveredAt = asFiniteNonNegative(o, "deliveredAt");
        if (deliveredAt != null) order.deliveredAt = deliveredAt.longValue();
        Double discount = asFiniteNonNegative(o, "discount");
        if (discount != null) order.discount = discount;
        Object rating = o.opt("ratingGiven");
        if (rating instanceof Number) {
            double r = ((Number) rating).doubleValue();
            if (!Double.isNaN(r) && !Double.isInfinite(r) && r >= 1 && r <= 5) order.ratingGiven = r;
        }
        String addressLine = asString(o, "addressLine", 200);
        if (addressLine != null && !Sanitize.trim(addressLine).isEmpty()) {
            order.addressLine = Sanitize.trim(addressLine);
        }
        Object option = o.opt("deliveryOption");
        if (option instanceof Number) {
            int opt = ((Number) option).intValue();
            if (((Number) option).doubleValue() == opt && opt >= 0 && opt <= 2) order.deliveryOption = opt;
        }
        return order;
    }

    // ---- Small helpers ----------------------------------------------------------------------

    private static JSONArray optArray(JSONObject o, String key) {
        Object v = o.opt(key);
        return v instanceof JSONArray ? (JSONArray) v : null;
    }

    private static String asNonEmptyString(JSONObject o, String key) {
        Object v = o.opt(key);
        if (v instanceof String && !Sanitize.trim((String) v).isEmpty()) return (String) v;
        return null;
    }

    private static String asString(JSONObject o, String key, int maxLen) {
        Object v = o.opt(key);
        return v instanceof String ? slice((String) v, maxLen) : null;
    }

    private static Double asFiniteNonNegative(JSONObject o, String key) {
        Object v = o.opt(key);
        if (!(v instanceof Number)) return null;
        double d = ((Number) v).doubleValue();
        if (Double.isNaN(d) || Double.isInfinite(d) || d < 0) return null;
        return d;
    }

    private static List<String> asStringArray(JSONObject o, String key) {
        JSONArray arr = optArray(o, key);
        if (arr == null) return null;
        List<String> out = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            Object v = arr.opt(i);
            if (v instanceof String && !Sanitize.trim((String) v).isEmpty()) out.add((String) v);
        }
        return out;
    }

    private static String stringOrEmpty(Object v) {
        return v instanceof String ? (String) v : "";
    }

    private static boolean boolOr(Object v, boolean fallback) {
        return v instanceof Boolean ? (Boolean) v : fallback;
    }

    private static String slice(String s, int maxLen) {
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }
}
