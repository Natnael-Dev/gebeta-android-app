package app.gebeta.delivery.domain;

/** Port of Order['status']. wire holds the persisted string value. */
public enum OrderStatus {
    ACTIVE("active"),
    DELIVERED("delivered"),
    CANCELED("canceled");

    private final String wire;

    OrderStatus(String wire) {
        this.wire = wire;
    }

    public String getWire() {
        return wire;
    }
}
