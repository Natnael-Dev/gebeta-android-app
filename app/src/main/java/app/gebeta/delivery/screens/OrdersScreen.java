package app.gebeta.delivery.screens;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.Order;
import app.gebeta.delivery.domain.OrderStatus;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

/** React OrdersScreen (tab 'orders'): live orders, idle card, and the latest past orders. */
public final class OrdersScreen extends BaseScreen {

    private static final int PAST_LIMIT = 4;

    private final AppStore.Listener listener = this::render;
    private TrackingGroupSupport.Ticker ticker;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_orders, container, false);
    }

    @Override
    public void onStart() {
        super.onStart();
        store().addListener(listener);
        if (ticker == null) ticker = new TrackingGroupSupport.Ticker(this::render);
        render();
    }

    @Override
    public void onStop() {
        store().removeListener(listener);
        if (ticker != null) ticker.stop();
        super.onStop();
    }

    private void render() {
        View root = getView();
        if (root == null || !isAdded()) return;
        Context c = requireContext();
        AppStore s = store();
        LayoutInflater inflater = LayoutInflater.from(c);

        ((TextView) root.findViewById(R.id.orders_title)).setText(t("orders_title"));

        List<Order> active = new ArrayList<>();
        List<Order> past = new ArrayList<>();
        for (Order o : s.getOrders()) {
            if (o.status == OrderStatus.ACTIVE) active.add(o);
            else past.add(o);
        }

        LinearLayout activeSlot = root.findViewById(R.id.orders_active);
        activeSlot.removeAllViews();
        View idle = root.findViewById(R.id.orders_idle);
        if (active.isEmpty()) {
            idle.setVisibility(View.VISIBLE);
            ((TextView) root.findViewById(R.id.orders_idle_icon)).setText("◉");
            ((TextView) root.findViewById(R.id.orders_idle_title)).setText(t("orders_idleTitle"));
            ((TextView) root.findViewById(R.id.orders_idle_text)).setText(t("orders_idleText"));
            TextView action = root.findViewById(R.id.orders_idle_action);
            action.setText(t("nav_explore"));
            action.setOnClickListener(v -> s.openExplore(null, false));
        } else {
            idle.setVisibility(View.GONE);
            activeSlot.addView(TrackingGroupSupport.sectionHead(c, t("orders_inProgress"), null, null));
            for (Order o : active) {
                View card = TrackingGroupSupport.inflateLiveOrder(inflater, activeSlot);
                TrackingGroupSupport.bindLiveOrder(card, s, o, false, () -> openTracking(o));
                activeSlot.addView(card);
            }
        }

        LinearLayout pastSlot = root.findViewById(R.id.orders_past);
        pastSlot.removeAllViews();
        pastSlot.addView(TrackingGroupSupport.sectionHead(c, t("orders_pastOrders"), t("common_seeAll"),
                v -> nav().go(Screen.HISTORY)));
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        pastSlot.addView(card, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        List<Order> shown = new ArrayList<>(past.subList(0, Math.min(PAST_LIMIT, past.size())));
        TrackingGroupSupport.fillOrderRows(card, inflater, shown, this::openDetail);

        if (ticker != null) {
            if (active.isEmpty()) ticker.stop();
            else ticker.start();
        }
    }

    private void openTracking(Order o) {
        store().setTrackingId(o.id);
        nav().go(Screen.TRACKING);
    }

    private void openDetail(Order o) {
        store().setDetailId(o.id);
        nav().go(Screen.ORDER_DETAIL);
    }
}
