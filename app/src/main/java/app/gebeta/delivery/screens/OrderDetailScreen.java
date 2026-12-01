package app.gebeta.delivery.screens;

import android.content.Context;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.gebeta.delivery.R;
import app.gebeta.delivery.data.Catalog;
import app.gebeta.delivery.domain.Address;
import app.gebeta.delivery.domain.Cart;
import app.gebeta.delivery.domain.CartItem;
import app.gebeta.delivery.domain.CartTotals;
import app.gebeta.delivery.domain.Order;
import app.gebeta.delivery.domain.OrderStatus;
import app.gebeta.delivery.domain.Restaurant;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

/** React OrderDetail: header, live card while active, items, costs, and the order actions. */
public final class OrderDetailScreen extends BaseScreen {

    private final AppStore.Listener listener = this::render;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_order_detail, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        TrackingGroupSupport.watchTopbarScroll(view, view.findViewById(R.id.od_scroll));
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
        Order o = s.getOrderById(s.getDetailId());

        if (o == null) {
            TrackingGroupSupport.bindTopbar(root, t("orders_title"), () -> nav().back());
            root.findViewById(R.id.od_scroll).setVisibility(View.GONE);
            root.findViewById(R.id.od_empty).setVisibility(View.VISIBLE);
            TrackingGroupSupport.bindEmpty(root, "≡", t("tracking_noActiveTitle"),
                    t("tracking_noActiveText"), null, null);
            return;
        }

        root.findViewById(R.id.od_scroll).setVisibility(View.VISIBLE);
        root.findViewById(R.id.od_empty).setVisibility(View.GONE);
        TrackingGroupSupport.bindTopbar(root, t("order_title", o.id), () -> nav().back());

        Restaurant r = Catalog.findRestaurant(o.restaurantId);
        int count = TrackingGroupSupport.itemCount(o.items);

        ImageView image = root.findViewById(R.id.od_image);
        TrackingGroupSupport.setImage(image, TrackingGroupSupport.restaurantImage(r));
        image.setBackground(TrackingGroupSupport.rect(TrackingGroupSupport.IMAGE_PLACEHOLDER,
                TrackingGroupSupport.dp(c, 20), 0, 0));
        TrackingGroupSupport.clipToBackground(image);

        TextView status = root.findViewById(R.id.od_status);
        status.setText(TrackingGroupSupport.statusLabel(c, o));
        styleStatus(status, o, c);

        ((TextView) root.findViewById(R.id.od_name)).setText(r.getName());
        Address address = s.getAddress();
        String line = o.addressLine != null ? o.addressLine : (address != null ? address.line1 : "");
        ((TextView) root.findViewById(R.id.od_meta)).setText(
                o.date + " · " + TrackingGroupSupport.itemsLabel(c, count) + " · " + line);
        TextView note = root.findViewById(R.id.od_note);
        if (o.deliveryNote != null && !o.deliveryNote.isEmpty()) {
            note.setVisibility(View.VISIBLE);
            note.setText(o.deliveryNote);
        } else {
            note.setVisibility(View.GONE);
        }

        FrameLayout liveSlot = root.findViewById(R.id.od_live_slot);
        liveSlot.removeAllViews();
        if (o.status == OrderStatus.ACTIVE) {
            View live = TrackingGroupSupport.inflateLiveOrder(LayoutInflater.from(c), liveSlot);
            TrackingGroupSupport.bindLiveOrder(live, s, o, true, () -> openTracking(o));
            liveSlot.addView(live);
        }

        renderItems(root.findViewById(R.id.od_items), o);
        renderCosts(root.findViewById(R.id.od_costs), o, r);

        Button reorder = root.findViewById(R.id.od_reorder);
        reorder.setText(t("review_reorder"));
        reorder.setOnClickListener(v -> s.reorder(o));

        Button rate = root.findViewById(R.id.od_rate);
        if (o.status == OrderStatus.DELIVERED && !Boolean.TRUE.equals(o.reviewed)) {
            rate.setVisibility(View.VISIBLE);
            rate.setText(t("tracking_rateOrder"));
            rate.setOnClickListener(v -> {
                s.setTrackingId(o.id);
                nav().go(Screen.REVIEW);
            });
        } else {
            rate.setVisibility(View.GONE);
        }

        Button help = root.findViewById(R.id.od_help);
        help.setText(t("review_getHelp"));
        help.setOnClickListener(v -> nav().go(Screen.REPORT));
    }

    private void openTracking(Order o) {
        store().setTrackingId(o.id);
        nav().go(Screen.TRACKING);
    }

    private static void styleStatus(TextView status, Order o, Context c) {
        int fill;
        int ink;
        if (o.status == OrderStatus.CANCELED) {
            fill = TrackingGroupSupport.withAlpha(TrackingGroupSupport.INK, 0.07f);
            ink = TrackingGroupSupport.MUTED;
        } else if (o.status == OrderStatus.ACTIVE) {
            fill = TrackingGroupSupport.withAlpha(TrackingGroupSupport.TOMATO_INK, 0.12f);
            ink = TrackingGroupSupport.TOMATO_INK;
        } else {
            fill = TrackingGroupSupport.withAlpha(TrackingGroupSupport.COBALT, 0.1f);
            ink = TrackingGroupSupport.COBALT;
        }
        status.setBackground(TrackingGroupSupport.rect(fill, TrackingGroupSupport.dp(c, 999), 0, 0));
        status.setTextColor(ink);
    }

    /** Item rows (React .summary): qty x name, summary line, line total, hairline separators. */
    private void renderItems(LinearLayout target, Order o) {
        Context c = target.getContext();
        target.removeAllViews();
        if (o.items == null) return;
        for (int i = 0; i < o.items.size(); i++) {
            CartItem item = o.items.get(i);
            if (i > 0) target.addView(TrackingGroupSupport.hairline(c), TrackingGroupSupport.lp(
                    LinearLayout.LayoutParams.MATCH_PARENT, TrackingGroupSupport.dp(c, 1)));

            LinearLayout row = TrackingGroupSupport.box(c, LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, TrackingGroupSupport.dp(c, 11), 0, TrackingGroupSupport.dp(c, 11));

            ImageView thumb = TrackingGroupSupport.roundedImage(c, TrackingGroupSupport.dp(c, 38), 10, false);
            TrackingGroupSupport.setImage(thumb, TrackingGroupSupport.itemImage(item));
            row.addView(thumb);

            LinearLayout texts = TrackingGroupSupport.box(c, LinearLayout.VERTICAL);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            tp.setMarginStart(TrackingGroupSupport.dp(c, 10));
            texts.setLayoutParams(tp);

            String qty = item.getQty() + "× ";
            SpannableStringBuilder title = new SpannableStringBuilder(qty + item.getName());
            title.setSpan(new ForegroundColorSpan(TrackingGroupSupport.TOMATO_INK), 0, qty.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            title.setSpan(new StyleSpan(Typeface.BOLD), 0, qty.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            texts.addView(TrackingGroupSupport.text(c, title, 14, TrackingGroupSupport.INK,
                    app.gebeta.delivery.R.font.space_grotesk_semibold));
            if (item.getSummary() != null && !item.getSummary().isEmpty()) {
                texts.addView(TrackingGroupSupport.text(c, item.getSummary(), 12,
                        TrackingGroupSupport.MUTED, app.gebeta.delivery.R.font.space_grotesk_regular));
            }
            row.addView(texts);

            row.addView(TrackingGroupSupport.text(c, TrackingGroupSupport.money(item.getUnit() * item.getQty()),
                    14, TrackingGroupSupport.INK, app.gebeta.delivery.R.font.space_grotesk_bold));
            target.addView(row);
        }
    }

    /** React Costs block for the order, recomputed the same way as the TS (BITE20 for discounted orders). */
    private void renderCosts(LinearLayout target, Order o, Restaurant r) {
        target.removeAllViews();
        int option = o.deliveryOption != null ? o.deliveryOption : 0;
        CartTotals b = Cart.calculateTotals(o.items, r, option, o.discount != null ? "BITE20" : "");
        double discount = o.discount != null ? o.discount : b.discount;

        addCostRow(target, t("costs_subtotal"), TrackingGroupSupport.money(b.subtotal), false, false);
        String deliveryLabel = t("costs_delivery") + (option == 1 ? " · " + t("costs_priority") : "");
        addCostRow(target, deliveryLabel,
                b.deliveryFee > 0 ? TrackingGroupSupport.money(b.deliveryFee) : t("common_free"), false, false);
        addCostRow(target, t("costs_serviceFee"), TrackingGroupSupport.money(b.serviceFee), false, false);
        addCostRow(target, t("costs_vat"), TrackingGroupSupport.money(b.tax), false, false);
        if (discount > 0) {
            addCostRow(target, t("costs_promo"), "−" + TrackingGroupSupport.money(discount), true, false);
        }
        addCostRow(target, t("costs_total"), TrackingGroupSupport.money(o.total), false, true);
    }

    private void addCostRow(LinearLayout target, String label, String value, boolean discount, boolean total) {
        Context c = target.getContext();
        if (target.getChildCount() > 0) {
            target.addView(TrackingGroupSupport.hairline(c), TrackingGroupSupport.lp(
                    LinearLayout.LayoutParams.MATCH_PARENT, TrackingGroupSupport.dp(c, 1)));
        }
        LinearLayout row = TrackingGroupSupport.box(c, LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        // React .costs p: 5px padding (rows are about 30px tall).
        row.setPadding(0, TrackingGroupSupport.dp(c, 6), 0, TrackingGroupSupport.dp(c, 6));
        int color = discount ? TrackingGroupSupport.TOMATO_INK : TrackingGroupSupport.INK;
        TextView l = TrackingGroupSupport.text(c, label, total ? 16 : 14, color,
                app.gebeta.delivery.R.font.space_grotesk_semibold);
        row.addView(l, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView v = TrackingGroupSupport.text(c, value, total ? 16 : 14, color,
                app.gebeta.delivery.R.font.space_grotesk_bold);
        row.addView(v);
        target.addView(row);
    }
}
