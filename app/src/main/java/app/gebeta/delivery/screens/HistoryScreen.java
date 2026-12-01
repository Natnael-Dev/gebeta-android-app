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
import java.util.Locale;

import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.Order;
import app.gebeta.delivery.domain.OrderStatus;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

/** React History: all past orders with All / Active / Delivered / Canceled filter chips. */
public final class HistoryScreen extends BaseScreen {

    private static final String[] FILTERS = {"all", "active", "delivered", "canceled"};
    private static final String[] FILTER_KEYS = {"orders_all", "orders_active", "orders_delivered", "orders_canceled"};

    private final AppStore.Listener listener = this::render;
    private String filter = "all";

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_history, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TrackingGroupSupport.watchTopbarScroll(view, view.findViewById(R.id.history_scroll));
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

    private void render() {
        View root = getView();
        if (root == null || !isAdded()) return;
        Context c = requireContext();
        AppStore s = store();

        TrackingGroupSupport.bindTopbar(root, t("orders_history"), () -> nav().back());
        ((TextView) root.findViewById(R.id.history_title)).setText(t("orders_historyTitle"));

        LinearLayout chips = root.findViewById(R.id.history_chips);
        chips.removeAllViews();
        String filterLabel = "";
        for (int i = 0; i < FILTERS.length; i++) {
            final String key = FILTERS[i];
            String label = t(FILTER_KEYS[i]);
            if (key.equals(filter)) filterLabel = label;
            TextView chip = TrackingGroupSupport.chip(c, label, key.equals(filter));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            p.setMarginEnd(TrackingGroupSupport.dp(c, 8));
            chip.setLayoutParams(p);
            chip.setOnClickListener(v -> {
                filter = key;
                render();
            });
            chips.addView(chip);
        }

        List<Order> list = new ArrayList<>();
        for (Order o : s.getOrders()) {
            if ("all".equals(filter) || matches(o, filter)) list.add(o);
        }

        LinearLayout listCard = root.findViewById(R.id.history_list);
        View empty = root.findViewById(R.id.history_empty);
        if (!list.isEmpty()) {
            listCard.setVisibility(View.VISIBLE);
            empty.setVisibility(View.GONE);
            TrackingGroupSupport.fillOrderRows(listCard, LayoutInflater.from(c), list, o -> {
                s.setDetailId(o.id);
                nav().go(Screen.ORDER_DETAIL);
            });
        } else {
            listCard.setVisibility(View.GONE);
            listCard.removeAllViews();
            empty.setVisibility(View.VISIBLE);
            String title = "all".equals(filter)
                    ? t("orders_idleTitle")
                    : t("history_emptyFiltered", filterLabel.toLowerCase(Locale.getDefault()));
            TrackingGroupSupport.bindEmpty(root, "≡", title, t("orders_emptyHistory"), null, null);
        }
    }

    private static boolean matches(Order o, String key) {
        if ("active".equals(key)) return o.status == OrderStatus.ACTIVE;
        if ("delivered".equals(key)) return o.status == OrderStatus.DELIVERED;
        if ("canceled".equals(key)) return o.status == OrderStatus.CANCELED;
        return true;
    }
}
