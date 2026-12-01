package app.gebeta.delivery.state;

/**
 * Port of DialogSpec. Texts are i18n keys with args, not translated strings. The screen resolves
 * them with T.get. onConfirm runs when the user confirms.
 */
public final class DialogSpec {
    public final String titleKey;
    public final String messageKey;
    public final Object[] messageArgs;
    public final String confirmKey;
    public final boolean destructive;
    public final Runnable onConfirm;

    public DialogSpec(String titleKey, String messageKey, Object[] messageArgs, String confirmKey,
                      boolean destructive, Runnable onConfirm) {
        this.titleKey = titleKey;
        this.messageKey = messageKey;
        this.messageArgs = messageArgs == null ? new Object[0] : messageArgs;
        this.confirmKey = confirmKey;
        this.destructive = destructive;
        this.onConfirm = onConfirm;
    }
}
