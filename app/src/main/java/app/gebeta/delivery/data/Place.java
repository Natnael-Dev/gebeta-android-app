package app.gebeta.delivery.data;

/** One entry of the places list in src/data.ts: [line1, line2]. */
public final class Place {
    public final String line1;
    public final String line2;

    public Place(String line1, String line2) {
        this.line1 = line1;
        this.line2 = line2;
    }
}
