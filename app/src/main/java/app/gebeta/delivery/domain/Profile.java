package app.gebeta.delivery.domain;

/** Port of the Profile type. */
public final class Profile {
    public final String name;
    public final String email;
    public final String phone;
    public final String avatar;

    public Profile(String name, String email, String phone, String avatar) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.avatar = avatar;
    }
}
