package app.gebeta.delivery.state;

import app.gebeta.delivery.domain.ChatMessage;

/**
 * One line in the support chat. Agent canned lines (greeting, replies) carry textKey, so the
 * screen translates them in the current language. Viewer lines use message.text.
 */
public final class ChatEntry {
    public final ChatMessage message;
    /** i18n key for canned agent text, or null when message.text is the content. */
    public final String textKey;

    public ChatEntry(ChatMessage message, String textKey) {
        this.message = message;
        this.textKey = textKey;
    }
}
