package app.gebeta.delivery.domain;

/** Port of ChatMessage. Optional TS fields are null when absent. */
public final class ChatMessage {
    public final ChatSender from;
    public final String text;
    public final String file;
    public final String imageUrl;
    public final ChatIntent intent;

    public ChatMessage(ChatSender from, String text, String file, String imageUrl, ChatIntent intent) {
        this.from = from;
        this.text = text;
        this.file = file;
        this.imageUrl = imageUrl;
        this.intent = intent;
    }

    public static ChatMessage ofText(ChatSender from, String text) {
        return new ChatMessage(from, text, null, null, null);
    }
}
