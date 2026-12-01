package app.gebeta.delivery.state;

import java.util.List;

import app.gebeta.delivery.domain.Address;
import app.gebeta.delivery.domain.CartItem;
import app.gebeta.delivery.domain.Notices;
import app.gebeta.delivery.domain.Order;
import app.gebeta.delivery.domain.PaymentMethod;
import app.gebeta.delivery.domain.Profile;

/**
 * Port of PersistedState. Every field is nullable, which means "absent" as in the TS optional
 * fields. language holds the persisted name (for example the Arabic name), not the short code.
 */
public final class PersistedState {
    public Boolean hasOnboarded;
    public List<CartItem> cart;
    public List<String> favR;
    public List<String> favD;
    public String promo;
    public String deliveryNote;
    public List<Address> addresses;
    public String addressId;
    public List<PaymentMethod> payments;
    public String paymentId;
    public List<Order> orders;
    public Profile profile;
    public Notices notices;
    public String language;
}
