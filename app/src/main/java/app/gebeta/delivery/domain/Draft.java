package app.gebeta.delivery.domain;

/**
 * Port of Draft = Address & { returnTo, isNew }.
 * returnTo is the screen id string (the Java Screen type is owned by the navigation layer).
 */
public final class Draft {
    public final Address address;
    public final String returnTo;
    public final boolean isNew;

    public Draft(Address address, String returnTo, boolean isNew) {
        this.address = address;
        this.returnTo = returnTo;
        this.isNew = isNew;
    }
}
