package app.gebeta.delivery.domain;

/** Port of the Address type. */
public final class Address {
    public final String id;
    public final String label;
    public final String line1;
    public final String line2;
    public final String apt;
    public final String instructions;

    public Address(String id, String label, String line1, String line2, String apt, String instructions) {
        this.id = id;
        this.label = label;
        this.line1 = line1;
        this.line2 = line2;
        this.apt = apt;
        this.instructions = instructions;
    }

    /** Returns a copy with a different id (used when a duplicate address is merged). */
    public Address withId(String newId) {
        return new Address(newId, label, line1, line2, apt, instructions);
    }
}
