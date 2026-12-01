package app.gebeta.delivery.domain;

/** Port of the Extra type in src/domain/types.ts. */
public final class Extra {
    private final String name;
    private final double price;

    public Extra(String name, double price) {
        this.name = name;
        this.price = price;
    }

    public String getName() {
        return name;
    }

    public double getPrice() {
        return price;
    }
}
