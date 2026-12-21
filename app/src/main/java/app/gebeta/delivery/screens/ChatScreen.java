package app.gebeta.delivery.screens;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.LruCache;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.core.content.ContextCompat;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.res.ResourcesCompat;

import java.io.IOException;

import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.ChatIntent;
import app.gebeta.delivery.domain.ChatMessage;
import app.gebeta.delivery.domain.ChatSender;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.ChatEntry;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * React Chat: general (Liya) or courier (Dawit) topic, bubbles, typing dots, courier quick replies,
 * image or file attachment, and the composer. All replies are simulated by the store.
 */
public final class ChatScreen extends BaseScreen {

    private final AppStore.Listener listener = this::render;

    private final ActivityResultLauncher<String> picker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), this::onPicked);

    private ScrollView scroll;
    private EditText input;
    private TextView send;
    private boolean staticBound;

    private static final int THUMB_MAX_PX = 512;
    /** Decoded photo thumbnails by URI. Bounded: a few photos at 512 px each. */
    private final LruCache<String, Bitmap> thumbnails = new LruCache<>(4);

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_chat, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Context c = requireContext();

        TrackingGroupSupport.bindTopbar(view, "", () -> nav().back());

        LinearLayout online = TrackingGroupSupport.box(c, LinearLayout.HORIZONTAL);
        online.setGravity(Gravity.CENTER_VERTICAL);
        View dot = new View(c);
        dot.setBackground(TrackingGroupSupport.oval(TrackingGroupSupport.GREEN_INK, 0, 0));
        online.addView(dot, new LinearLayout.LayoutParams(BaseScreen.dp(c, 7),
                BaseScreen.dp(c, 7)));
        TextView onlineLabel = TrackingGroupSupport.text(c, t("chat_online"), 12,
                TrackingGroupSupport.GREEN_INK, R.font.space_grotesk_semibold);
        LinearLayout.LayoutParams ol = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ol.setMarginStart(BaseScreen.dp(c, 6));
        online.addView(onlineLabel, ol);
        TrackingGroupSupport.setTopbarAction(view, online);

        scroll = view.findViewById(R.id.chat_scroll);

        TextView attach = view.findViewById(R.id.chat_attach);
        attach.setText("");
        attach.setBackground(ContextCompat.getDrawable(c, R.drawable.tracking_attach_bg));
        attach.setContentDescription(t("chat_attach"));
        attach.setOnClickListener(v -> picker.launch("image/*"));

        input = view.findViewById(R.id.chat_input);
        input.setHint(t("chat_placeholder"));
        input.setContentDescription(t("chat_placeholder"));
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                send();
                return true;
            }
            return false;
        });
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateSendState();
            }
        });

        send = view.findViewById(R.id.chat_send);
        send.setText("");
        send.setBackground(ContextCompat.getDrawable(c, R.drawable.tracking_send_bg));
        send.setContentDescription(t("chat_send"));
        send.setOnClickListener(v -> send());
        updateSendState();

        staticBound = true;
    }

    @Override
    public void onStart() {
        super.onStart();
        store().addListener(listener);
        render();
    }

    @Override
    public void onStop() {
        store().removeListener(listener);
        super.onStop();
    }

    private void send() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        store().sendMessage(ChatMessage.ofText(ChatSender.ME, text));
        input.setText("");
    }

    private void updateSendState() {
        if (send == null || input == null) return;
        boolean has = !input.getText().toString().trim().isEmpty();
        send.setEnabled(has);
        send.setAlpha(has ? 1f : 0.32f);
    }

    private void onPicked(Uri uri) {
        if (uri == null || !isAdded()) return;
        store().sendMessage(new ChatMessage(ChatSender.ME, null, displayName(uri), uri.toString(), null));
    }

    private String displayName(Uri uri) {
        try (Cursor cursor = requireContext().getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    String name = cursor.getString(index);
                    if (name != null && !name.isEmpty()) return name;
                }
            }
        } catch (RuntimeException ignored) {
            // Fall back to the last path segment below.
        }
        String last = uri.getLastPathSegment();
        return last != null ? last : "image";
    }

    private void render() {
        View root = getView();
        if (root == null || !isAdded() || !staticBound) return;
        Context c = requireContext();
        AppStore s = store();
        boolean courier = "courier".equals(s.getChatTopic());
        boolean rtl = root.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;

        TextView avatar = root.findViewById(R.id.chat_avatar);
        if (courier) {
            avatar.setText("DM");
            avatar.setBackground(TrackingGroupSupport.oval(TrackingGroupSupport.BUTTER, 0, 0));
            avatar.setTextColor(TrackingGroupSupport.INK);
            avatar.setTypeface(ResourcesCompat.getFont(c, R.font.space_grotesk_bold));
        } else {
            avatar.setText("L");
            avatar.setBackground(TrackingGroupSupport.oval(TrackingGroupSupport.INK, 0, 0));
            avatar.setTextColor(TrackingGroupSupport.BUTTER);
            avatar.setTypeface(ResourcesCompat.getFont(c, R.font.syne_bold));
        }
        ((TextView) root.findViewById(R.id.chat_name)).setText(
                t(courier ? "chat_courierName" : "chat_supportName"));
        ((TextView) root.findViewById(R.id.chat_simulated)).setText(t("chat_simulated"));

        LinearLayout bubbles = root.findViewById(R.id.chat_bubbles);
        bubbles.removeAllViews();
        // React .bubble max-width: 78% of the content width (screen minus the 18dp gutters).
        int contentWidth = getResources().getDisplayMetrics().widthPixels
                - 2 * BaseScreen.dp(c, 18);
        int maxWidth = (int) (contentWidth * 0.78f) - 2 * BaseScreen.dp(c, 15);
        for (ChatEntry e : s.getMessages()) {
            boolean spaced = bubbles.getChildCount() > 0;
            bubbles.addView(buildBubble(c, e, rtl, maxWidth, spaced));
        }
        if (s.isTyping()) {
            boolean spaced = bubbles.getChildCount() > 0;
            bubbles.addView(buildTyping(c, rtl, spaced));
        }

        HorizontalScrollView quickScroll = root.findViewById(R.id.chat_quick_scroll);
        LinearLayout quick = root.findViewById(R.id.chat_quick);
        quick.removeAllViews();
        if (courier) {
            quickScroll.setVisibility(View.VISIBLE);
            addQuick(quick, t("chat_quick1"), ChatIntent.DOOR);
            addQuick(quick, t("chat_quick2"), ChatIntent.COMING);
            addQuick(quick, t("chat_quick3"), ChatIntent.CALL);
        } else {
            quickScroll.setVisibility(View.GONE);
        }

        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    /**
     * Downsampled thumbnail for an attached photo. render() rebuilds every bubble on each store
     * change, so decoded thumbnails are kept per URI in a small cache for this screen.
     * Null when the URI cannot be read.
     */
    private Bitmap thumbnailFor(Context c, String url) {
        Bitmap cached = thumbnails.get(url);
        if (cached != null) return cached;
        try {
            Bitmap decoded = AccountGroupSupport.decodeSampled(c, Uri.parse(url), THUMB_MAX_PX);
            if (decoded != null) thumbnails.put(url, decoded);
            return decoded;
        } catch (IOException | RuntimeException ignored) {
            return null;
        }
    }

    private void addQuick(LinearLayout quick, String text, ChatIntent intent) {
        Context c = quick.getContext();
        TextView chip = TrackingGroupSupport.chip(c, text, false);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMarginEnd(BaseScreen.dp(c, 8));
        chip.setLayoutParams(p);
        chip.setOnClickListener(v -> store().sendMessage(new ChatMessage(ChatSender.ME, text, null, null, intent)));
        quick.addView(chip);
    }

    private View buildBubble(Context c, ChatEntry e, boolean rtl, int maxWidth, boolean spaced) {
        ChatMessage m = e.message;
        boolean me = m.from == ChatSender.ME;

        LinearLayout row = TrackingGroupSupport.box(c, LinearLayout.HORIZONTAL);
        row.setGravity((me ? Gravity.END : Gravity.START) | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rp = TrackingGroupSupport.lp(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        if (spaced) rp.topMargin = BaseScreen.dp(c, 8);
        row.setLayoutParams(rp);

        LinearLayout bubble = TrackingGroupSupport.box(c, LinearLayout.VERTICAL);
        bubble.setBackground(TrackingGroupSupport.bubble(c,
                me ? TrackingGroupSupport.INK : TrackingGroupSupport.PAPER,
                me ? 0 : TrackingGroupSupport.CHIP_HAIR, me, rtl));
        int padH = BaseScreen.dp(c, 15);
        int padV = BaseScreen.dp(c, 11);
        bubble.setPadding(padH, padV, padH, padV);

        int textColor = me ? TrackingGroupSupport.PAPER : TrackingGroupSupport.INK;
        if (m.imageUrl != null) {
            ImageView img = new ImageView(c);
            LinearLayout.LayoutParams ip = TrackingGroupSupport.lp(
                    BaseScreen.dp(c, 210), BaseScreen.dp(c, 180));
            ip.bottomMargin = BaseScreen.dp(c, 6);
            img.setLayoutParams(ip);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setBackground(TrackingGroupSupport.rect(TrackingGroupSupport.IMAGE_PLACEHOLDER,
                    BaseScreen.dp(c, 14), 0, 0));
            TrackingGroupSupport.clipToBackground(img);
            Bitmap thumb = thumbnailFor(c, m.imageUrl);
            if (thumb != null) {
                img.setImageBitmap(thumb);
            } // else: unreadable URI after a restart, keep the placeholder
            bubble.addView(img);
        }
        if (m.file != null) {
            TextView file = TrackingGroupSupport.text(c, "+ " + m.file, 13, textColor,
                    R.font.space_grotesk_semibold);
            bubble.addView(file);
        }
        String body = e.textKey != null ? t(e.textKey) : m.text;
        if (body != null && !body.isEmpty()) {
            TextView tv = TrackingGroupSupport.text(c, body, 14.5f, textColor, R.font.space_grotesk_regular);
            tv.setMaxWidth(maxWidth);
            if (m.file != null) tv.setPadding(0, BaseScreen.dp(c, 4), 0, 0);
            bubble.addView(tv);
        }
        row.addView(bubble, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return row;
    }

    /** Agent typing indicator: three muted dots in an agent bubble. */
    private View buildTyping(Context c, boolean rtl, boolean spaced) {
        LinearLayout row = TrackingGroupSupport.box(c, LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rp = TrackingGroupSupport.lp(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        if (spaced) rp.topMargin = BaseScreen.dp(c, 8);
        row.setLayoutParams(rp);

        LinearLayout bubble = TrackingGroupSupport.box(c, LinearLayout.HORIZONTAL);
        bubble.setGravity(Gravity.CENTER_VERTICAL);
        bubble.setBackground(TrackingGroupSupport.bubble(c, TrackingGroupSupport.PAPER,
                TrackingGroupSupport.HAIR_STRONG, false, rtl));
        int pad = BaseScreen.dp(c, 16);
        bubble.setPadding(pad, BaseScreen.dp(c, 14), pad, BaseScreen.dp(c, 14));
        for (int i = 0; i < 3; i++) {
            View d = new View(c);
            d.setBackground(TrackingGroupSupport.oval(TrackingGroupSupport.MUTED, 0, 0));
            LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(
                    BaseScreen.dp(c, 7), BaseScreen.dp(c, 7));
            if (i > 0) dp.setMarginStart(BaseScreen.dp(c, 4));
            bubble.addView(d, dp);
        }
        row.addView(bubble, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return row;
    }
}
