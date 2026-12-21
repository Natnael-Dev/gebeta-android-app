package app.gebeta.delivery.screens;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.gebeta.delivery.R;
import app.gebeta.delivery.data.Catalog;
import app.gebeta.delivery.domain.Order;
import app.gebeta.delivery.domain.OrderStatus;
import app.gebeta.delivery.domain.Restaurant;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * React Tracking: route map hero with back and order badge, a bottom panel that drags between
 * collapsed and expanded, live stage timeline, courier card, hold-to-cancel while the kitchen
 * has not started, and the delivered state with the rate action.
 */
public final class TrackingScreen extends BaseScreen {

    private final AppStore.Listener listener = this::render;
    private TrackingGroupSupport.Ticker ticker;
    private TrackingGroupSupport.RouteMapView map;
    private TrackingGroupSupport.HoldButton hold;
    private View courierCard;
    private String currentOrderId;
    /** Stage the timeline rows were last built for; -1 means the rows must be rebuilt. */
    private int timelineStage = -1;
    private boolean expanded;
    private boolean dragging;
    private boolean dragMoved;
    private float dragStartY;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_tracking, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupStatic(view);
    }

    @Override
    public void onStart() {
        super.onStart();
        store().addListener(listener);
        if (ticker == null) ticker = new TrackingGroupSupport.Ticker(this::render);
        ticker.start();
        render();
    }

    @Override
    public void onStop() {
        store().removeListener(listener);
        if (ticker != null) ticker.stop();
        super.onStop();
    }

    /** Views and handlers that do not depend on the order. Created once per view. */
    private void setupStatic(View root) {
        Context c = requireContext();
        AppStore s = store();
        timelineStage = -1; // a new view has an empty timeline

        map = new TrackingGroupSupport.RouteMapView(c);
        ((FrameLayout) root.findViewById(R.id.tracking_map_slot))
                .addView(map, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT));

        hold = new TrackingGroupSupport.HoldButton(c);
        hold.setup(t("tracking_holdToCancel"), t("tracking_keepHolding"), () -> {
            if (currentOrderId != null) s.cancelOrder(currentOrderId);
        });
        ((FrameLayout) root.findViewById(R.id.tracking_hold_slot))
                .addView(hold, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout courierSlot = root.findViewById(R.id.tracking_courier_slot);
        courierCard = LayoutInflater.from(c).inflate(R.layout.item_tracking_courier_card, courierSlot, false);
        courierSlot.addView(courierCard);
        courierCard.findViewById(R.id.courier_avatar).setBackground(TrackingGroupSupport.oval(
                TrackingGroupSupport.BUTTER, 0, 0));
        ((TextView) courierCard.findViewById(R.id.courier_label)).setText(t("tracking_yourCourier"));
        ((TextView) courierCard.findViewById(R.id.courier_stats)).setText(t("tracking_courierStats"));
        TextView message = courierCard.findViewById(R.id.courier_message);
        message.setText("✉");
        message.setContentDescription(t("tracking_msgCourierLabel"));
        message.setOnClickListener(v -> {
            s.openChat("courier", null);
            nav().go(app.gebeta.delivery.state.Screen.CHAT);
        });
        TextView call = courierCard.findViewById(R.id.courier_call);
        call.setText("✆");
        call.setContentDescription(t("tracking_callCourierLabel"));
        call.setOnClickListener(v -> ContactSheet.show(getParentFragmentManager()));

        TextView back = root.findViewById(R.id.tracking_back);
        back.setOnClickListener(v -> nav().back());

        Button rate = root.findViewById(R.id.tracking_rate);
        rate.setOnClickListener(v -> nav().go(Screen.COMPLETED));

        TextView wrong = root.findViewById(R.id.tracking_wrong);
        wrong.setText(t("tracking_somethingWrong"));
        wrong.setOnClickListener(v -> nav().go(Screen.REPORT));

        ((TextView) root.findViewById(R.id.tracking_hint)).setText(t("tracking_protoHint"));

        View panel = root.findViewById(R.id.tracking_panel);
        GradientDrawable sheet = new GradientDrawable();
        float r = BaseScreen.dp(c, 32);
        sheet.setColor(TrackingGroupSupport.PAPER);
        sheet.setCornerRadii(new float[] {r, r, r, r, 0, 0, 0, 0});
        panel.setBackground(sheet);

        setupHandle(root.findViewById(R.id.tracking_handle));

        bindEmptyState(root);
    }

    private void bindEmptyState(View root) {
        TrackingGroupSupport.bindTopbar(root, t("tracking_title"), () -> nav().back());
        TrackingGroupSupport.bindEmpty(root, "≡", t("tracking_noActiveTitle"),
                t("tracking_noActiveText"), t("cart_exploreKitchens"),
                () -> OrderingGroupSupport.openExplore(store(), nav()));
    }

    /** Drag the handle up to expand, down to collapse, or tap to toggle (React pointer handlers). */
    private void setupHandle(View handle) {
        final float threshold = BaseScreen.dp(handle.getContext(), 30);
        final float slop = BaseScreen.dp(handle.getContext(), 8);
        handle.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    dragging = true;
                    dragMoved = false;
                    dragStartY = e.getRawY();
                    if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (!dragging) return true;
                    float dy = e.getRawY() - dragStartY;
                    if (Math.abs(dy) > slop) dragMoved = true;
                    if (dy < -threshold) {
                        dragging = false;
                        setExpanded(true);
                        TrackingGroupSupport.haptic(v);
                    } else if (dy > threshold) {
                        dragging = false;
                        setExpanded(false);
                        TrackingGroupSupport.haptic(v);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (dragging && !dragMoved) {
                        setExpanded(!expanded);
                        TrackingGroupSupport.haptic(v);
                    }
                    dragging = false;
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    return true;
                default:
                    return false;
            }
        });
    }

    private void setExpanded(boolean value) {
        expanded = value;
        View root = getView();
        if (root != null) applyPanelOffset(root);
    }

    private void applyPanelOffset(View root) {
        View panel = root.findViewById(R.id.tracking_panel);
        ViewGroup.LayoutParams raw = panel.getLayoutParams();
        if (!(raw instanceof LinearLayout.LayoutParams)) return;
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) raw;
        int offset = expanded
                ? getResources().getDimensionPixelOffset(R.dimen.tracking_panel_expanded_overlap)
                : getResources().getDimensionPixelOffset(R.dimen.tracking_panel_overlap);
        if (lp.topMargin != offset) {
            lp.topMargin = offset;
            panel.setLayoutParams(lp);
        }
    }

    private Order resolveOrder(AppStore s) {
        Order o = s.getOrderById(s.getTrackingId());
        return o != null ? o : s.getActiveOrder();
    }

    private void render() {
        View root = getView();
        if (root == null || !isAdded()) return;
        Context c = requireContext();
        AppStore s = store();
        Order o = resolveOrder(s);

        View emptyRoot = root.findViewById(R.id.tracking_empty_root);
        View main = root.findViewById(R.id.tracking_main);
        if (o == null) {
            currentOrderId = null;
            emptyRoot.setVisibility(View.VISIBLE);
            main.setVisibility(View.GONE);
            return;
        }
        emptyRoot.setVisibility(View.GONE);
        main.setVisibility(View.VISIBLE);
        currentOrderId = o.id;
        applyPanelOffset(root);

        Restaurant r = Catalog.findRestaurant(o.restaurantId);
        int st = s.stageOf(o);
        double elapsed = s.elapsedOf(o);
        boolean canceled = o.status == OrderStatus.CANCELED;
        boolean done = st >= 4;
        float progress = done ? 1f : (float) TrackingGroupSupport.clamp01((elapsed - 2d) / 2d);
        boolean courierOnWay = !canceled && st >= 2 && st < 4;
        map.setState(progress, courierOnWay, r.getInitial());

        ((TextView) root.findViewById(R.id.tracking_badge)).setText(t("order_title", o.id));

        TextView kicker = root.findViewById(R.id.tracking_kicker);
        View dot = root.findViewById(R.id.tracking_kicker_dot);
        TextView title = root.findViewById(R.id.tracking_title);
        TextView lede = root.findViewById(R.id.tracking_lede);
        LinearLayout segments = root.findViewById(R.id.tracking_segments);
        Button rate = root.findViewById(R.id.tracking_rate);
        LinearLayout timeline = root.findViewById(R.id.tracking_timeline);
        LinearLayout courierSlot = root.findViewById(R.id.tracking_courier_slot);
        FrameLayout holdSlot = root.findViewById(R.id.tracking_hold_slot);
        TextView wrong = root.findViewById(R.id.tracking_wrong);
        TextView hint = root.findViewById(R.id.tracking_hint);

        if (canceled) {
            kicker.setText(t("status_canceled"));
            kicker.setTextColor(TrackingGroupSupport.MUTED);
            dot.setVisibility(View.GONE);
            title.setText(t("tracking_canceledTitle"));
            lede.setText(t("tracking_canceledDesc"));
            setVisible(segments, false);
            setVisible(rate, false);
            setVisible(timeline, false);
            setVisible(courierSlot, false);
            setVisible(holdSlot, false);
            setVisible(wrong, false);
            setVisible(hint, false);
            return;
        }

        int accent = done ? TrackingGroupSupport.COBALT : TrackingGroupSupport.TOMATO_INK;
        dot.setVisibility(View.VISIBLE);
        dot.setBackground(TrackingGroupSupport.oval(accent, 0, 0));
        kicker.setTextColor(accent);
        kicker.setText(done ? t("status_delivered") : t("tracking_live"));

        if (done) {
            title.setText(t("tracking_enjoyMeal"));
        } else if (o.deliveryOption != null && o.deliveryOption == 2 && o.scheduleTime != null) {
            title.setText(t("tracking_scheduledFor", o.scheduleTime));
        } else {
            int mins = TrackingGroupSupport.etaMinutes(s, o, r);
            String minutes = mins + " " + t("common_min");
            title.setText(st >= 2
                    ? minutes + " " + t("tracking_away")
                    : t("tracking_arrivingIn") + " " + minutes);
        }

        String[] stage = TrackingGroupSupport.stageCopy(c, Math.max(0, st));
        lede.setText(stage[1] + " · " + r.getName());

        setVisible(segments, true);
        TrackingGroupSupport.updateSegments(segments, st, elapsed, TrackingGroupSupport.TOMATO,
                TrackingGroupSupport.withAlpha(TrackingGroupSupport.INK, 0.1f), 5, 4);

        if (done) {
            setVisible(rate, true);
            rate.setText(t("tracking_rateOrder"));
            setVisible(timeline, false);
            setVisible(courierSlot, true);
            setVisible(holdSlot, false);
            setVisible(wrong, true);
            wrong.setText(t("tracking_somethingWrong"));
            setVisible(hint, false);
        } else {
            setVisible(rate, false);
            setVisible(timeline, true);
            // render() runs every second from the Ticker; rebuild the rows only when the stage moves.
            if (timelineStage != st) {
                TrackingGroupSupport.buildTimeline(timeline, st);
                timelineStage = st;
            }
            setVisible(courierSlot, true);
            boolean holdable = st < 2;
            setVisible(holdSlot, holdable);
            setVisible(wrong, !holdable);
            wrong.setText(t("tracking_somethingWrong"));
            setVisible(hint, true);
        }
    }

    private static void setVisible(View v, boolean on) {
        v.setVisibility(on ? View.VISIBLE : View.GONE);
    }
}
