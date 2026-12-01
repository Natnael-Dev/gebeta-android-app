package app.gebeta.delivery.screens;

import app.gebeta.delivery.i18n.T;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.Address;
import app.gebeta.delivery.domain.CartItem;
import app.gebeta.delivery.domain.PaymentKind;
import app.gebeta.delivery.domain.PaymentMethod;
import app.gebeta.delivery.domain.Restaurant;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

import static app.gebeta.delivery.screens.OrderingGroupSupport.addRow;
import static app.gebeta.delivery.screens.OrderingGroupSupport.back;
import static app.gebeta.delivery.screens.OrderingGroupSupport.bindCosts;
import static app.gebeta.delivery.screens.OrderingGroupSupport.bindEmpty;
import static app.gebeta.delivery.screens.OrderingGroupSupport.bindSteps;
import static app.gebeta.delivery.screens.OrderingGroupSupport.bindTopbar;
import static app.gebeta.delivery.screens.OrderingGroupSupport.dp;
import static app.gebeta.delivery.screens.OrderingGroupSupport.goFromCheckout;
import static app.gebeta.delivery.screens.OrderingGroupSupport.lp;
import static app.gebeta.delivery.screens.OrderingGroupSupport.minutesWindow;
import static app.gebeta.delivery.screens.OrderingGroupSupport.money;
import static app.gebeta.delivery.screens.OrderingGroupSupport.openExplore;
import static app.gebeta.delivery.screens.OrderingGroupSupport.paymentDetail;
import static app.gebeta.delivery.screens.OrderingGroupSupport.paymentLabel;
import static app.gebeta.delivery.screens.OrderingGroupSupport.row;
import static app.gebeta.delivery.screens.OrderingGroupSupport.splitButton;
import static app.gebeta.delivery.screens.OrderingGroupSupport.text;

/** React Checkout (OrderingScreens.tsx): checkout step 3, summary and place order. */
public class CheckoutScreen extends BaseScreen implements AppStore.Listener {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean placing;

    private View empty;
    private View main;
    private View sticky;
    private LinearLayout stepsTrack;
    private TextView stepsCaption;
    private TextView etaKicker;
    private TextView etaTime;
    private TextView etaRestaurant;
    private LinearLayout rows;
    private LinearLayout summary;
    private LinearLayout costs;
    private TextView fine;
    private LinearLayout action;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_checkout, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bindTopbar(view, t("checkout.title"), v -> back(store(), nav()), null, null);
        empty = view.findViewById(R.id.checkout_empty);
        main = view.findViewById(R.id.checkout_main);
        sticky = view.findViewById(R.id.checkout_sticky);
        stepsTrack = view.findViewById(R.id.steps_track);
        stepsCaption = view.findViewById(R.id.steps_caption);
        etaKicker = view.findViewById(R.id.eta_kicker);
        etaTime = view.findViewById(R.id.eta_time);
        etaRestaurant = view.findViewById(R.id.eta_restaurant);
        rows = view.findViewById(R.id.checkout_rows);
        summary = view.findViewById(R.id.checkout_summary);
        costs = view.findViewById(R.id.checkout_costs);
        fine = view.findViewById(R.id.checkout_fine);
        action = view.findViewById(R.id.checkout_action);
        fine.setText(t("checkout.prototypeFine"));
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
    public void onDestroyView() {
        handler.removeCallbacksAndMessages(null);
        placing = false;
        super.onDestroyView();
    }

    @Override
    public void onStateChanged() {
        render();
    }

    private void render() {
        if (!isAdded() || getView() == null) return;
        Context c = requireContext();
        AppStore s = store();
        Restaurant r = s.getCartRestaurant();

        if (s.getCart().isEmpty() || r == null) {
            main.setVisibility(View.GONE);
            sticky.setVisibility(View.GONE);
            bindEmpty(empty, "▣", t("cart.emptyTitle"), t("cart.emptyText"), t("cart.exploreKitchens"),
                    v -> openExplore(store(), nav()));
            empty.setVisibility(View.VISIBLE);
            return;
        }
        empty.setVisibility(View.GONE);
        main.setVisibility(View.VISIBLE);
        sticky.setVisibility(View.VISIBLE);

        bindSteps(c, stepsTrack, stepsCaption, 3);

        int option = s.getDeliveryOption();
        List<String> slots = s.getScheduleSlots();
        String scheduled = s.getScheduleTime();
        String effective = slots.contains(scheduled) ? scheduled : (slots.isEmpty() ? scheduled : slots.get(0));
        String eta;
        String deliveryLabel;
        if (option == 2) {
            eta = effective;
            deliveryLabel = T.get(c, "checkout.schedule") + " · " + effective;
        } else if (option == 1) {
            eta = "15–20 " + T.get(c, "common.min");
            deliveryLabel = T.get(c, "checkout.priority");
        } else {
            eta = minutesWindow(c, r);
            deliveryLabel = T.get(c, "checkout.standard");
        }

        PaymentMethod pm = null;
        for (PaymentMethod p : s.getPayments()) {
            if (p.id.equals(s.getPaymentId())) {
                pm = p;
                break;
            }
        }
        String pmLabel = pm != null ? paymentLabel(c, pm) : T.get(c, "checkout.howToPay");

        etaKicker.setText(T.get(c, "checkout.arriving"));
        etaTime.setText(eta);
        etaRestaurant.setText(r.getName());

        Address address = s.getAddresses().isEmpty() ? null : s.getAddress();
        String note = s.getDeliveryNote();
        String courierNote = note != null && !note.isEmpty() ? note : T.get(c, "cart.addCourierNote");
        rows.removeAllViews();
        addRow(c, rows, row(c, "◉", R.color.gebeta_cobalt, address != null ? address.line1 : "",
                (address != null && address.apt != null && !address.apt.isEmpty() ? address.apt + " · " : "")
                        + courierNote, null,
                v -> goFromCheckout(store(), nav(), Screen.ADDRESSES)));
        addRow(c, rows, row(c, "◷", R.color.gebeta_butter, deliveryLabel,
                s.getTotals().deliveryFee > 0 ? money(s.getTotals().deliveryFee) : T.get(c, "common.free"),
                null, v -> goFromCheckout(store(), nav(), Screen.DELIVERY)));
        addRow(c, rows, row(c, "▭", R.color.gebeta_tomato, pmLabel,
                pm != null ? paymentDetail(c, pm) : null, null,
                v -> goFromCheckout(store(), nav(), Screen.PAYMENTS)));

        summary.removeAllViews();
        for (CartItem i : s.getCart()) {
            summary.addView(summaryLine(c, i));
        }

        bindCosts(c, costs, s.getTotals(), option, s.getPromo());

        String label;
        if (pm != null && pm.kind == PaymentKind.WALLET) {
            label = T.get(c, "checkout.payWith", pmLabel);
        } else if (pm != null && pm.kind == PaymentKind.CASH) {
            label = T.get(c, "checkout.placeOrderCash");
        } else {
            label = T.get(c, "checkout.placeOrder");
        }
        action.removeAllViews();
        action.addView(splitButton(c, label, money(s.getTotals().total), R.drawable.bg_button_tomato,
                v -> onPlace()));
    }

    /** React Checkout summary row: quantity and name, summary text, line total. */
    private View summaryLine(Context c, CartItem i) {
        LinearLayout line = new LinearLayout(c);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(0, dp(c, 11), 0, dp(c, 11));
        line.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout copy = new LinearLayout(c);
        copy.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams cl = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        cl.weight = 1;
        copy.setLayoutParams(cl);
        copy.addView(text(c, i.getQty() + "× " + i.getName(), 14, R.color.gebeta_ink,
                R.font.space_grotesk_semibold));
        copy.addView(text(c, i.getSummary(), 12, R.color.gebeta_muted, R.font.space_grotesk_regular));
        line.addView(copy);
        line.addView(text(c, money(i.getUnit() * i.getQty()), 14, R.color.gebeta_ink,
                R.font.space_grotesk_semibold));
        return line;
    }

    /** Port of onClick for Place order: 220 ms delay, then placeOrder and the confirmation screen. */
    private void onPlace() {
        if (placing) return;
        placing = true;
        handler.postDelayed(() -> {
            placing = false;
            if (!isAdded()) return;
            if (store().placeOrder()) {
                nav().resetTo(Screen.CONFIRMATION);
            }
        }, 220);
    }
}
