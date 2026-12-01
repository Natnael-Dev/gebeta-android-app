package app.gebeta.delivery.domain;

/** Port of PaymentMethod. logo is a drawable resource NAME or null. removable is null when absent. */
public final class PaymentMethod {
    public final String id;
    public final String label;
    public final String detail;
    public final PaymentKind kind;
    public final String logo;
    public final Boolean removable;

    public PaymentMethod(String id, String label, String detail, PaymentKind kind, String logo,
                         Boolean removable) {
        this.id = id;
        this.label = label;
        this.detail = detail;
        this.kind = kind;
        this.logo = logo;
        this.removable = removable;
    }

    public PaymentMethod withLogo(String newLogo) {
        return new PaymentMethod(id, label, detail, kind, newLogo, removable);
    }
}
