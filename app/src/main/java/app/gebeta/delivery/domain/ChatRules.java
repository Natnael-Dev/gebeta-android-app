package app.gebeta.delivery.domain;

import java.util.Locale;

/**
 * Port of the reply-selection branch of sendMessage in src/store.ts (pure part only).
 * Returns the reply number 1..6, which maps to i18n key "chat.reply<N>".
 */
public final class ChatRules {

    private ChatRules() {
    }

    /**
     * @param m          the message the viewer just sent
     * @param chatTopic  "courier" or "general"
     * @param quickDoorLower the lower-cased text of the "chat.quick1" quick reply
     */
    public static int replyNumber(ChatMessage m, String chatTopic, String quickDoorLower) {
        String text = (m.text == null ? "" : m.text).toLowerCase(Locale.ROOT);
        if (m.file != null || m.imageUrl != null) return 1;
        if (m.intent == ChatIntent.DOOR) return 2;
        if (m.intent == ChatIntent.COMING || m.intent == ChatIntent.CALL) return 3;
        if (m.intent == ChatIntent.REFUND) return 4;
        if (m.intent == ChatIntent.LATE) return 5;
        if ("courier".equals(chatTopic)) {
            return text.contains("door") || text.contains("leave") || text.equals(quickDoorLower) ? 2 : 3;
        }
        if (text.contains("refund")) return 4;
        if (text.contains("late") || text.contains("where")) return 5;
        return 6;
    }
}
