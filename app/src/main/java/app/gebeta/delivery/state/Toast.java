package app.gebeta.delivery.state;

/**
 * Port of the toastState value. messageKey is an i18n key and args fill it (T.get). id changes on
 * every toast, so the UI can tell a new toast from a repeat.
 */
public final class Toast {

    public enum Tone { SUCCESS, ERROR, INFO }

    public final String messageKey;
    public final Object[] args;
    public final Tone tone;
    public final long id;

    public Toast(String messageKey, Object[] args, Tone tone, long id) {
        this.messageKey = messageKey;
        this.args = args == null ? new Object[0] : args;
        this.tone = tone;
        this.id = id;
    }
}
