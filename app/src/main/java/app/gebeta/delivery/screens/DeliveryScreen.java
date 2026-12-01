package app.gebeta.delivery.screens;

import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.Pricing;
import app.gebeta.delivery.domain.Restaurant;
import app.gebeta.delivery.i18n.T;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

import static app.gebeta.delivery.screens.OrderingGroupSupport.addRow;
import static app.gebeta.delivery.screens.OrderingGroupSupport.back;
import static app.gebeta.delivery.screens.OrderingGroupSupport.bindSteps;
import static app.gebeta.delivery.screens.OrderingGroupSupport.bindTopbar;
import static app.gebeta.delivery.screens.OrderingGroupSupport.chip;
import static app.gebeta.delivery.screens.OrderingGroupSupport.color;
import static app.gebeta.delivery.screens.OrderingGroupSupport.dp;
import static app.gebeta.delivery.screens.OrderingGroupSupport.finishCheckoutEdit;
import static app.gebeta.delivery.screens.OrderingGroupSupport.lp;
import static app.gebeta.delivery.screens.OrderingGroupSupport.lpMargin;
import static app.gebeta.delivery.screens.OrderingGroupSupport.minutesWindow;
import static app.gebeta.delivery.screens.OrderingGroupSupport.money;
import static app.gebeta.delivery.screens.OrderingGroupSupport.row;
import static app.gebeta.delivery.screens.OrderingGroupSupport.shape;
import static app.gebeta.delivery.screens.OrderingGroupSupport.text;

/** React DeliveryStep (OrderingScreens.tsx): checkout step 1. */
public class DeliveryScreen extends BaseScreen implements AppStore.Listener {

    private LinearLayout stepsTrack;
    private TextView stepsCaption;
    private LinearLayout options;
    private LinearLayout slots;
    private LinearLayout instructions;
    private Button action;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_delivery, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bindTopbar(view, t("checkout.title"), v -> back(store(), nav()), null, null);
        // React Header: the title only fades in once the page has scrolled.
        TextView topbarTitle = view.findViewById(R.id.topbar_title);
        topbarTitle.setAlpha(0f);
        ScrollView scroll = view.findViewById(R.id.delivery_scroll);
        scroll.setOnScrollChangeListener((v, sx, sy, osx, osy) -> topbarTitle.setAlpha(sy > 0 ? 1f : 0f));
        stepsTrack = view.findViewById(R.id.steps_track);
        stepsCaption = view.findViewById(R.id.steps_caption);
        options = view.findViewById(R.id.delivery_options);
        slots = view.findViewById(R.id.delivery_slots);
        instructions = view.findViewById(R.id.delivery_instructions);
        action = view.findViewById(R.id.delivery_action);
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
        render();
    }

    private void render() {
        if (!isAdded() || getView() == null) return;
        Context c = requireContext();
        AppStore s = store();
        bindSteps(c, stepsTrack, stepsCaption, 1);

        Restaurant r = s.getCartRestaurant();
        String standardWindow = r != null ? minutesWindow(c, r) : T.get(c, "checkout.standardDesc");
        String[][] opts = {
                {T.get(c, "checkout.standard"), standardWindow, T.get(c, "checkout.included")},
                {T.get(c, "checkout.priority"), T.get(c, "checkout.priorityDesc"),
                        "+" + money(Pricing.PRIORITY_FEE)},
                {T.get(c, "checkout.schedule"), T.get(c, "checkout.scheduleDesc"), T.get(c, "common.free")}
        };
        int option = s.getDeliveryOption();

        options.removeAllViews();
        for (int i = 0; i < opts.length; i++) {
            final int index = i;
            options.addView(optionCard(c, i, opts[i], option == i, v -> s.setDeliveryOption(index)));
        }

        slots.removeAllViews();
        if (option == 2) {
            slots.setVisibility(View.VISIBLE);
            List<String> list = s.getScheduleSlots();
            String scheduled = s.getScheduleTime();
            String active = list.contains(scheduled) ? scheduled : (list.isEmpty() ? null : list.get(0));
            LinearLayout rowBox = null;
            for (int i = 0; i < list.size(); i++) {
                if (i % 3 == 0) {
                    rowBox = new LinearLayout(c);
                    rowBox.setOrientation(LinearLayout.HORIZONTAL);
                    slots.addView(rowBox, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                }
                final String slot = list.get(i);
                rowBox.addView(chip(c, slot, slot.equals(active), v -> s.setScheduleTime(slot)),
                        lpMargin(c, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                                0, 0, 8, 8));
            }
        } else {
            slots.setVisibility(View.GONE);
        }

        instructions.removeAllViews();
        String note = s.getDeliveryNote();
        addRow(c, instructions, row(c, "✎", R.color.gebeta_butter, T.get(c, "cart.deliveryInstructions"),
                note != null && !note.isEmpty() ? note : T.get(c, "cart.addCourierNote"), null,
                v -> InstructionsSheet.show(getParentFragmentManager())));

        boolean editing = s.isCheckoutEditing();
        action.setText(T.get(c, editing ? "checkout.doneEditing" : "checkout.continuePayment"));
        action.setOnClickListener(v -> {
            if (store().isCheckoutEditing()) {
                finishCheckoutEdit(store(), nav());
            } else {
                nav().go(Screen.PAYMENTS);
            }
        });
    }

    /** One delivery option card (React .option-card). */
    private View optionCard(Context c, int index, String[] parts, boolean on, View.OnClickListener click) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        int pad = dp(c, 16);
        card.setPadding(pad, pad, pad, pad);
        card.setBackground(shape(c, color(c, R.color.gebeta_paper), 22, color(c, R.color.gebeta_ink),
                on ? 1.5f : 0));
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(click);
        card.setLayoutParams(lpMargin(c, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                0, 0, 0, 10));

        FrameLayout icon = new FrameLayout(c);
        icon.setBackground(shape(c, on ? color(c, R.color.gebeta_tomato) : 0x0F15140F, 14, 0, 0));
        icon.setLayoutParams(lp(dp(c, 42), dp(c, 42)));
        // React icons: clock, sparkle, bell (vector drawables, tinted paper when selected).
        int iconRes = index == 0 ? R.drawable.ic_clock : index == 1 ? R.drawable.ic_sparkle : R.drawable.ic_bell;
        ImageView g = new ImageView(c);
        g.setImageResource(iconRes);
        g.setColorFilter(color(c, on ? R.color.gebeta_paper : R.color.gebeta_ink));
        g.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        icon.addView(g, new FrameLayout.LayoutParams(dp(c, 20), dp(c, 20), Gravity.CENTER));
        card.addView(icon);

        LinearLayout copy = new LinearLayout(c);
        copy.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams cl = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        cl.weight = 1;
        cl.setMargins(dp(c, 14), 0, dp(c, 8), 0);
        copy.setLayoutParams(cl);
        copy.addView(text(c, parts[0], 15.5f, R.color.gebeta_ink, R.font.space_grotesk_semibold));
        copy.addView(text(c, parts[1], 12.5f, R.color.gebeta_muted, R.font.space_grotesk_regular));
        card.addView(copy);

        card.addView(text(c, parts[2], 13, R.color.gebeta_ink, R.font.space_grotesk_semibold));
        return card;
    }
}
