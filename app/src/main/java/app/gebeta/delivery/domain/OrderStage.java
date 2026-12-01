package app.gebeta.delivery.domain;

/** Port of OrderStage (title and detail are the English literals from src/domain/orders.ts). */
public final class OrderStage {
    public final String title;
    public final String detail;

    public OrderStage(String title, String detail) {
        this.title = title;
        this.detail = detail;
    }
}
