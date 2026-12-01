package app.gebeta.delivery.screens;

import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import app.gebeta.delivery.R;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * Port of Faq (src/screens/AccountScreens.tsx): accordion with one open item. The open index lives
 * in the store (getFaqOpen / setFaqOpen), as in React.
 */
public final class FaqScreen extends BaseScreen implements AppStore.Listener {

    private View root;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.screen_faq, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle state) {
        super.onViewCreated(view, state);
        root = view;
        AccountGroupSupport.bindTopbar(view, t("help.faqTitle"), store().isRtl(), () -> nav().back());
        ((TextView) view.findViewById(R.id.screen_title)).setText(t("help.questionsTitle"));
        ((TextView) view.findViewById(R.id.faq_stuck)).setText(t("help.stillStuck"));

        TextView chat = view.findViewById(R.id.faq_chat);
        chat.setText(t("profile.chatWithUs"));
        chat.setOnClickListener(v -> {
            store().openChat("general", null);
            nav().go(app.gebeta.delivery.state.Screen.CHAT);
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        store().addListener(this);
        render();
    }

    @Override
    public void onStop() {
        store().removeListener(this);
        super.onStop();
    }

    @Override
    public void onStateChanged() {
        if (isAdded() && root != null) {
            render();
        }
    }

    private void render() {
        LinearLayout list = root.findViewById(R.id.faq_list);
        list.removeAllViews();
        String[][] faqs = AccountGroupSupport.faqs(requireContext());
        int open = store().getFaqOpen();
        for (int i = 0; i < faqs.length; i++) {
            list.addView(item(i, faqs[i][0], faqs[i][1], i == open));
        }
    }

    /** One accordion card: question row with a plus that turns into a cross, and the answer. */
    private View item(final int index, String question, String answer, boolean isOpen) {
        android.content.Context ctx = requireContext();
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(ContextCompat.getDrawable(ctx, R.drawable.bg_account_card));
        card.setClipToOutline(true);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cardLp.bottomMargin = AccountGroupSupport.dp(ctx, 10);
        card.setLayoutParams(cardLp);

        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setMinimumHeight(AccountGroupSupport.dp(ctx, 60));
        header.setPadding(AccountGroupSupport.dp(ctx, 18), AccountGroupSupport.dp(ctx, 18),
                AccountGroupSupport.dp(ctx, 18), AccountGroupSupport.dp(ctx, 18));
        header.setClickable(true);
        header.setFocusable(true);
        TypedValue ripple = new TypedValue();
        ctx.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        header.setBackgroundResource(ripple.resourceId);
        header.setOnClickListener(v -> store().setFaqOpen(isOpen ? -1 : index));

        TextView q = new TextView(ctx);
        q.setText(question);
        q.setTextSize(15);
        q.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.space_grotesk_semibold));
        q.setTextColor(AccountGroupSupport.color(ctx, R.color.gebeta_ink));
        header.addView(q, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        // React .acc svg: plus icon 17dp, turns 45 degrees and goes tomato when open.
        ImageView plus = new ImageView(ctx);
        plus.setImageDrawable(AccountGroupSupport.iconFor(ctx, AccountGroupSupport.G_PLUS,
                AccountGroupSupport.color(ctx, isOpen ? R.color.gebeta_tomato : R.color.gebeta_ink)));
        plus.setRotation(isOpen ? 45f : 0f);
        plus.setContentDescription(null);
        header.addView(plus, new LinearLayout.LayoutParams(
                AccountGroupSupport.dp(ctx, 17), AccountGroupSupport.dp(ctx, 17)));

        card.addView(header);

        if (isOpen) {
            TextView body = new TextView(ctx);
            body.setText(answer);
            body.setTextSize(14);
            body.setLineSpacing(AccountGroupSupport.dp(ctx, 3), 1f);
            body.setTextColor(AccountGroupSupport.color(ctx, R.color.gebeta_muted));
            body.setPadding(AccountGroupSupport.dp(ctx, 18), 0, AccountGroupSupport.dp(ctx, 18),
                    AccountGroupSupport.dp(ctx, 18));
            card.addView(body);
        }
        return card;
    }
}
