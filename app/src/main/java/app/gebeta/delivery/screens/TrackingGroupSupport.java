package app.gebeta.delivery.screens;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import app.gebeta.delivery.R;
import app.gebeta.delivery.data.Catalog;
import app.gebeta.delivery.domain.CartItem;
import app.gebeta.delivery.domain.Order;
import app.gebeta.delivery.domain.OrderStatus;
import app.gebeta.delivery.domain.Orders;
import app.gebeta.delivery.domain.Restaurant;
import app.gebeta.delivery.i18n.T;
import app.gebeta.delivery.state.AppStore;

/**
 * Shared helpers for the Tracking group: Orders, History, OrderDetail, Tracking, Completed,
 * Review, Report and Chat. Also hosts the shared LiveOrder and OrderRow widgets (React Shared.tsx)
 * and the custom views React draws with SVG or CSS (route map, hold button, check mark).
 */
public final class TrackingGroupSupport {

    /** React fallback for images that have no drawable (the .img-fade placeholder colour). */
    static final int IMAGE_PLACEHOLDER = 0xFFE7E1D2;
    static final int TOMATO = 0xFFFF4423;
    static final int TOMATO_INK = 0xFFC92A0E;
    static final int INK = 0xFF15140F;
    static final int PAPER = 0xFFFFFDF8;
    static final int MUTED = 0xFF625E54;
    static final int BUTTER = 0xFFF5D547;
    static final int GOLD = 0xFFF2B705;
    static final int COBALT = 0xFF2448FF;
    static final int GREEN_INK = 0xFF14753F;
    static final int HAIR = 0x2415140F;
    static final int HAIR_STRONG = 0x3815140F;

    /** React .chip border: ink at 8% alpha. */
    static final int CHIP_HAIR = 0x1415140F;

    static final String[] TAG_KEYS = {
            "review_tag1", "review_tag2", "review_tag3", "review_tag4", "review_tag5", "review_tag6"
    };

    private TrackingGroupSupport() {
    }

    // ---------------------------------------------------------------- resources and shapes

    public static int dp(Context c, float value) {
        return Math.round(value * c.getResources().getDisplayMetrics().density);
    }

    public static int withAlpha(int color, float alpha) {
        int a = Math.round(255f * alpha);
        return (color & 0x00FFFFFF) | (a << 24);
    }

    public static GradientDrawable rect(int fill, float radiusPx, int stroke, int strokeWidthPx) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setCornerRadius(radiusPx);
        if (strokeWidthPx > 0) d.setStroke(strokeWidthPx, stroke);
        return d;
    }

    public static GradientDrawable oval(int fill, int stroke, int strokeWidthPx) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(fill);
        if (strokeWidthPx > 0) d.setStroke(strokeWidthPx, stroke);
        return d;
    }

    /** Chat bubble with the tail corner on the side the bubble sits on (React .bubble radii). */
    static GradientDrawable bubble(Context c, int fill, int stroke, boolean me, boolean rtl) {
        float r = dp(c, 20);
        float tail = dp(c, 6);
        boolean tailRight = me ? !rtl : rtl;
        float bottomRight = tailRight ? tail : r;
        float bottomLeft = tailRight ? r : tail;
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setCornerRadii(new float[] {r, r, r, r, bottomRight, bottomRight, bottomLeft, bottomLeft});
        if (stroke != 0) d.setStroke(dp(c, 1), stroke);
        return d;
    }

    /** Clips a view to its background shape (rounded image, circle). */
    public static void clipToBackground(View v) {
        v.setClipToOutline(true);
        v.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
    }

    public static TextView text(Context c, CharSequence s, float sp, int color, int fontRes) {
        TextView tv = new TextView(c);
        tv.setText(s);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        if (fontRes != 0) tv.setTypeface(ResourcesCompat.getFont(c, fontRes));
        tv.setIncludeFontPadding(false);
        return tv;
    }

    public static LinearLayout box(Context c, int orientation) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(orientation);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static View hairline(Context c) {
        View v = new View(c);
        v.setBackgroundColor(HAIR);
        return v;
    }

    public static Typeface typeface(Context c, int fontRes) {
        return ResourcesCompat.getFont(c, fontRes);
    }

    // ---------------------------------------------------------------- data formatting

    /** React money(): "Br 1,234.50" with a no-break space. */
    public static String money(double n) {
        String body = (n == Math.rint(n))
                ? String.format(Locale.US, "%,.0f", n)
                : String.format(Locale.US, "%,.2f", n);
        return "Br " + body;
    }

    public static int itemCount(List<CartItem> items) {
        int total = 0;
        if (items != null) for (CartItem i : items) total += i.getQty();
        return total;
    }

    public static String itemsLabel(Context c, int count) {
        return T.plural(c, "order_item", "order_items", count);
    }

    /** React thumbOf(dishId) ?? item.thumb ?? item.image. */
    public static String itemImage(CartItem item) {
        String fromDish = Catalog.thumbOf(item.getDishId());
        if (fromDish != null) return fromDish;
        if (item.getThumb() != null) return item.getThumb();
        return item.getImage();
    }

    public static String firstItemImage(Order o) {
        if (o.items == null || o.items.isEmpty()) return null;
        return itemImage(o.items.get(0));
    }

    public static String restaurantImage(Restaurant r) {
        return r.getThumb() != null ? r.getThumb() : r.getImage();
    }

    public static String statusLabel(Context c, Order o) {
        if (o.status == OrderStatus.CANCELED) return T.get(c, "status_canceled");
        if (o.status == OrderStatus.ACTIVE) return T.get(c, "status_active");
        return T.get(c, "status_delivered");
    }

    /** React stageCopy(a, stage): title and detail. Any stage above 3 is the delivered copy. */
    public static String[] stageCopy(Context c, int stage) {
        switch (stage) {
            case 0:
                return new String[] {T.get(c, "stage_confirmedTitle"), T.get(c, "stage_confirmedDetail")};
            case 1:
                return new String[] {T.get(c, "stage_preparingTitle"), T.get(c, "stage_preparingDetail")};
            case 2:
                return new String[] {T.get(c, "stage_onWayTitle"), T.get(c, "stage_onWayDetail")};
            case 3:
                return new String[] {T.get(c, "stage_nearTitle"), T.get(c, "stage_nearDetail")};
            default:
                return new String[] {T.get(c, "stage_deliveredTitle"), T.get(c, "stage_deliveredDetail")};
        }
    }

    public static double clamp01(double v) {
        return Math.max(0d, Math.min(1d, v));
    }

    /** Remaining ETA for a restaurant, as the React computeOrderEtaMinutes(o, r.minutes, t). */
    public static int etaMinutes(AppStore s, Order o, Restaurant r) {
        return Orders.computeOrderEtaMinutes(o, r.getMinuteMin(), r.getMinuteMax(), s.elapsedOf(o));
    }

    // ---------------------------------------------------------------- images

    /** Drawable resource id by name (see PORT_SPEC image convention), 0 when absent. */
    public static int drawableId(Context c, String name) {
        if (name == null || name.isEmpty()) return 0;
        return c.getResources().getIdentifier(name, "drawable", c.getPackageName());
    }

    /** Sets a drawable by name, or leaves the placeholder background when it is missing. */
    public static void setImage(ImageView iv, String name) {
        int id = drawableId(iv.getContext(), name);
        if (id != 0) {
            iv.setImageResource(id);
        } else {
            iv.setImageDrawable(null);
        }
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
    }

    /** Rounded image with the placeholder background, like the React .img-fade frame. */
    public static ImageView roundedImage(Context c, int sizePx, float radiusDp, boolean circle) {
        ImageView iv = new ImageView(c);
        iv.setLayoutParams(new LinearLayout.LayoutParams(sizePx, sizePx));
        iv.setBackground(circle
                ? oval(IMAGE_PLACEHOLDER, 0, 0)
                : rect(IMAGE_PLACEHOLDER, dp(c, radiusDp), 0, 0));
        clipToBackground(iv);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        return iv;
    }

    // ---------------------------------------------------------------- shared chrome

    /** Binds the included tracking_topbar (back, title, action slot). Back may be null. */
    public static void bindTopbar(View root, String title, final Runnable onBack) {
        TextView titleView = root.findViewById(R.id.tracking_topbar_title);
        if (titleView != null) titleView.setText(title);
        View back = root.findViewById(R.id.tracking_topbar_back);
        if (back == null) return;
        if (onBack == null) {
            back.setVisibility(View.INVISIBLE);
            back.setOnClickListener(null);
        } else {
            back.setVisibility(View.VISIBLE);
            back.setScaleX(root.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? -1f : 1f);
            back.setOnClickListener(v -> onBack.run());
        }
    }

    /**
     * React Header: the centred title and the cream bar only appear once the page has scrolled
     * (shell.css .shell.scrolled). Call from onViewCreated with the screen's ScrollView.
     */
    public static void watchTopbarScroll(View root, View scroll) {
        final View bar = root.findViewById(R.id.tracking_topbar);
        final TextView title = root.findViewById(R.id.tracking_topbar_title);
        if (bar == null || title == null || scroll == null) return;
        final int lift = dp(root.getContext(), 6);
        final int cream = 0xF0F4F1E8;
        final Runnable apply = () -> {
            boolean scrolled = scroll.getScrollY() > 0;
            title.setAlpha(scrolled ? 1f : 0f);
            title.setTranslationY(scrolled ? 0f : lift);
            bar.setBackgroundColor(scrolled ? cream : 0x00000000);
        };
        apply.run();
        ((android.widget.ScrollView) scroll).setOnScrollChangeListener(
                (v, sx, sy, osx, osy) -> apply.run());
    }

    public static void setTopbarAction(View root, View action) {
        FrameLayout slot = root.findViewById(R.id.tracking_topbar_action);
        if (slot == null) return;
        slot.removeAllViews();
        if (action != null) slot.addView(action);
    }

    /** Binds the shared empty block (React Shared.tsx Empty). Action may be null. */
    public static void bindEmpty(View root, String glyph, String title, String body,
                                 String action, Runnable onAction) {
        TextView icon = root.findViewById(R.id.tracking_empty_icon);
        TextView titleView = root.findViewById(R.id.tracking_empty_title);
        TextView bodyView = root.findViewById(R.id.tracking_empty_text);
        TextView actionView = root.findViewById(R.id.tracking_empty_action);
        if (icon != null) icon.setText(glyph);
        if (titleView != null) titleView.setText(title);
        if (bodyView != null) bodyView.setText(body);
        if (actionView != null) {
            if (action == null) {
                actionView.setVisibility(View.GONE);
            } else {
                actionView.setVisibility(View.VISIBLE);
                actionView.setText(action);
                actionView.setOnClickListener(v -> {
                    if (onAction != null) onAction.run();
                });
            }
        }
    }

    /** Glass circle button with a glyph (React .glass-circle). */
    public static TextView glassCircle(Context c, String glyph, int sizeDp) {
        TextView tv = text(c, glyph, 18, INK, R.font.space_grotesk_semibold);
        tv.setGravity(android.view.Gravity.CENTER);
        int size = dp(c, sizeDp);
        tv.setLayoutParams(new LinearLayout.LayoutParams(size, size));
        tv.setBackground(oval(withAlpha(PAPER, 0.92f), HAIR_STRONG, dp(c, 1)));
        tv.setClickable(true);
        tv.setFocusable(true);
        return tv;
    }

    /** React SectionHead: title on the left, optional action on the right. */
    public static View sectionHead(Context c, String title, String action, View.OnClickListener onAction) {
        LinearLayout row = box(c, LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(c, 20), 0, dp(c, 10));
        TextView t = text(c, title, 19, INK, R.font.syne_bold);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroupLp.WRAP, 1f));
        if (action != null) {
            TextView a = text(c, action, 13, COBALT, R.font.space_grotesk_semibold);
            a.setMinHeight(dp(c, 44));
            a.setGravity(android.view.Gravity.CENTER_VERTICAL);
            a.setPadding(dp(c, 8), 0, 0, 0);
            a.setClickable(true);
            a.setOnClickListener(onAction);
            row.addView(a);
        }
        return row;
    }

    /** Pill chip (React .chip). Selected chips are ink with paper text. */
    public static TextView chip(Context c, CharSequence label, boolean on) {
        TextView tv = text(c, label, 13, INK, R.font.space_grotesk_semibold);
        tv.setGravity(android.view.Gravity.CENTER);
        tv.setMinHeight(dp(c, 44));
        tv.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
        tv.setClickable(true);
        styleChip(tv, on);
        return tv;
    }

    public static void styleChip(TextView tv, boolean on) {
        Context c = tv.getContext();
        if (on) {
            tv.setBackground(rect(INK, dp(c, 999), 0, 0));
            tv.setTextColor(PAPER);
        } else {
            tv.setBackground(rect(PAPER, dp(c, 999), CHIP_HAIR, dp(c, 1)));
            tv.setTextColor(INK);
        }
    }

    /** Two-column grid of review tag chips, replaces React's wrapping .chips. */
    public static void buildTagGrid(LinearLayout target, final Set<String> selected, final Runnable onChange) {
        Context c = target.getContext();
        target.removeAllViews();
        for (int i = 0; i < TAG_KEYS.length; i += 2) {
            LinearLayout row = box(c, LinearLayout.HORIZONTAL);
            for (int j = i; j < i + 2 && j < TAG_KEYS.length; j++) {
                final String key = TAG_KEYS[j];
                TextView tag = chip(c, T.get(c, key), selected.contains(key));
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroupLp.WRAP, 1f);
                p.setMargins(dp(c, 4), dp(c, 4), dp(c, 4), dp(c, 4));
                tag.setLayoutParams(p);
                tag.setOnClickListener(v -> {
                    haptic(v);
                    if (selected.contains(key)) selected.remove(key);
                    else selected.add(key);
                    onChange.run();
                });
                row.addView(tag);
            }
            target.addView(row);
        }
    }

    /** Five tappable stars (React .stars). Gold when filled, faint when empty. */
    public static void buildStars(LinearLayout row, int rating, float sp, final IntConsumer onSelect) {
        Context c = row.getContext();
        row.removeAllViews();
        row.setGravity(android.view.Gravity.CENTER);
        for (int n = 1; n <= 5; n++) {
            final int value = n;
            boolean on = n <= rating;
            TextView star = text(c, on ? "★" : "☆", sp, on ? GOLD : withAlpha(INK, 0.18f), 0);
            star.setGravity(android.view.Gravity.CENTER);
            star.setMinWidth(dp(c, 44));
            star.setMinHeight(dp(c, 44));
            star.setClickable(true);
            star.setContentDescription(T.plural(c, "review_starOne", "review_starMany", n));
            star.setOnClickListener(v -> {
                haptic(v);
                onSelect.accept(value);
            });
            row.addView(star);
        }
    }

    public static void haptic(View v) {
        v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
    }

    // ---------------------------------------------------------------- order widgets

    /** Segmented progress bar for the four stages (React .segments). Fill follows elapsed time. */
    public static void updateSegments(LinearLayout row, int stage, double elapsed,
                                      int fullColor, int trackColor, int heightDp, int gapDp) {
        Context c = row.getContext();
        if (row.getChildCount() != 4) {
            row.removeAllViews();
            for (int i = 0; i < 4; i++) {
                FrameLayout seg = new FrameLayout(c);
                View fill = new View(c);
                fill.setPivotX(0f);
                seg.addView(fill, new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(c, heightDp), 1f);
                p.setMargins(dp(c, gapDp) / 2, 0, dp(c, gapDp) / 2, 0);
                row.addView(seg, p);
            }
        }
        float radius = dp(c, heightDp) / 2f;
        for (int i = 0; i < 4; i++) {
            FrameLayout seg = (FrameLayout) row.getChildAt(i);
            View fill = seg.getChildAt(0);
            seg.setBackground(rect(trackColor, radius, 0, 0));
            clipToBackground(seg);
            fill.setBackground(rect(fullColor, 0, 0, 0));
            float scale;
            if (stage > i) {
                scale = 1f;
            } else if (stage == i) {
                scale = (float) clamp01(elapsed - stage);
            } else {
                scale = 0f;
            }
            fill.setScaleX(scale);
        }
    }

    /** Inflates an unbound LiveOrder card. Bind it with bindLiveOrder. */
    public static View inflateLiveOrder(LayoutInflater inflater, ViewGroup parent) {
        return inflater.inflate(R.layout.item_tracking_live_order, parent, false);
    }

    /**
     * React LiveOrder. Shows the stage title and ETA, a thumbnail and progress segments. Tapping
     * opens tracking; the caller runs the navigation in onOpen.
     */
    public static void bindLiveOrder(View card, final AppStore s, final Order o, boolean compact,
                                     final Runnable onOpen) {
        Context c = card.getContext();
        int st = s.stageOf(o);
        Restaurant r = Catalog.findRestaurant(o.restaurantId);
        int mins = etaMinutes(s, o, r);
        String[] stage = stageCopy(c, Math.max(0, st));
        int count = itemCount(o.items);

        card.setBackground(rect(INK, dp(c, 26), 0, 0));
        int pad = compact ? dp(c, 14) : dp(c, 18);
        card.setPadding(dp(c, 18), pad, dp(c, 18), pad);
        card.setOnClickListener(v -> {
            if (onOpen != null) onOpen.run();
        });

        View pulse = card.findViewById(R.id.live_pulse);
        pulse.setBackground(oval(st >= 4 ? withAlpha(BUTTER, 0.5f) : BUTTER, 0, 0));

        TextView kicker = card.findViewById(R.id.live_kicker);
        if (st >= 4) {
            kicker.setText(T.get(c, "status_delivered"));
        } else if (o.deliveryOption != null && o.deliveryOption == 2 && o.scheduleTime != null) {
            kicker.setText(T.get(c, "tracking_scheduledFor", o.scheduleTime));
        } else {
            kicker.setText(T.get(c, "tracking_arrivingIn") + " " + mins + " " + T.get(c, "common_min"));
        }

        TextView title = card.findViewById(R.id.live_title);
        title.setText(st >= 4 ? T.get(c, "tracking_rateOrder") : stage[0]);

        setImage((ImageView) card.findViewById(R.id.live_image), firstItemImage(o));
        clipToBackground(card.findViewById(R.id.live_image));

        TextView sub = card.findViewById(R.id.live_sub);
        if (compact) {
            sub.setVisibility(View.GONE);
        } else {
            sub.setVisibility(View.VISIBLE);
            sub.setText(r.getName() + " · " + itemsLabel(c, count) + " · " + money(o.total));
        }

        updateSegments((LinearLayout) card.findViewById(R.id.live_segments), st, s.elapsedOf(o),
                BUTTER, withAlpha(PAPER, 0.16f), 4, 4);
    }

    public static View inflateOrderRow(LayoutInflater inflater, ViewGroup parent) {
        return inflater.inflate(R.layout.item_tracking_order_row, parent, false);
    }

    /** React OrderRow. The caller opens the order detail in onOpen. */
    public static void bindOrderRow(View row, final Order o, final Consumer<Order> onOpen) {
        Context c = row.getContext();
        Restaurant r = Catalog.findRestaurant(o.restaurantId);
        int count = itemCount(o.items);

        setImage((ImageView) row.findViewById(R.id.order_image), firstItemImage(o));
        clipToBackground(row.findViewById(R.id.order_image));

        ((TextView) row.findViewById(R.id.order_name)).setText(r.getName());
        ((TextView) row.findViewById(R.id.order_meta)).setText(
                o.date + " · " + itemsLabel(c, count) + " · " + money(o.total));

        TextView status = row.findViewById(R.id.order_status);
        status.setText(statusLabel(c, o));
        int fill;
        int ink;
        if (o.status == OrderStatus.CANCELED) {
            fill = withAlpha(INK, 0.07f);
            ink = MUTED;
        } else if (o.status == OrderStatus.ACTIVE) {
            fill = withAlpha(TOMATO_INK, 0.12f);
            ink = TOMATO_INK;
        } else {
            fill = withAlpha(COBALT, 0.1f);
            ink = COBALT;
        }
        status.setBackground(rect(fill, dp(c, 999), 0, 0));
        status.setTextColor(ink);

        row.setClickable(true);
        row.setOnClickListener(v -> {
            if (onOpen != null) onOpen.accept(o);
        });
    }

    /** Vertical list card holding order rows with hairline separators (React .card.list). */
    public static void fillOrderRows(LinearLayout list, LayoutInflater inflater, List<Order> orders,
                                     Consumer<Order> onOpen) {
        list.removeAllViews();
        for (int i = 0; i < orders.size(); i++) {
            if (i > 0) {
                // React .order-row + .order-row::before: hairline starts after the 56px thumb (82px).
                LinearLayout.LayoutParams hp = lp(ViewGroupLp.MATCH, dp(list.getContext(), 1));
                hp.setMarginStart(dp(list.getContext(), 82));
                list.addView(hairline(list.getContext()), hp);
            }
            View row = inflateOrderRow(inflater, list);
            bindOrderRow(row, orders.get(i), onOpen);
            list.addView(row);
        }
    }

    // ---------------------------------------------------------------- timeline

    /** Stage timeline (React .timeline): done stages checked, the current one ringed. */
    public static void buildTimeline(LinearLayout target, int st) {
        Context c = target.getContext();
        target.removeAllViews();
        for (int i = 0; i < 5; i++) {
            String[] copy = stageCopy(c, i);
            boolean done = i < st;
            boolean now = i == st;

            LinearLayout row = box(c, LinearLayout.HORIZONTAL);
            row.setPadding(0, 0, 0, dp(c, 18));

            FrameLayout column = new FrameLayout(c);
            column.setLayoutParams(new LinearLayout.LayoutParams(dp(c, 22), ViewGroupLp.MATCH));
            if (i < 4) {
                View connector = new View(c);
                connector.setBackgroundColor(done ? INK : HAIR_STRONG);
                FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(dp(c, 1.5f), ViewGroupLp.MATCH);
                cp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
                cp.topMargin = dp(c, 24);
                column.addView(connector, cp);
            }
            TextView dot = text(c, done ? "✓" : "", 11, PAPER, R.font.space_grotesk_bold);
            dot.setGravity(android.view.Gravity.CENTER);
            if (done) {
                dot.setBackground(oval(INK, INK, 0));
            } else if (now) {
                dot.setBackground(oval(PAPER, TOMATO, dp(c, 6)));
            } else {
                dot.setBackground(oval(PAPER, HAIR_STRONG, dp(c, 1)));
            }
            column.addView(dot, new FrameLayout.LayoutParams(dp(c, 22), dp(c, 22)));
            row.addView(column);

            LinearLayout texts = box(c, LinearLayout.VERTICAL);
            texts.setPadding(dp(c, 14), dp(c, 2), 0, 0);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroupLp.WRAP, 1f);
            texts.setLayoutParams(tp);
            TextView title = text(c, copy[0], 14.5f, done || now ? INK : MUTED, R.font.space_grotesk_semibold);
            texts.addView(title);
            if (now) {
                TextView detail = text(c, copy[1], 12.5f, MUTED, R.font.space_grotesk_regular);
                detail.setPadding(0, dp(c, 3), 0, 0);
                texts.addView(detail);
            }
            row.addView(texts);
            target.addView(row);
        }
    }

    // ---------------------------------------------------------------- tickers

    /** Re-runs a tick once a second while started. Used for rolling ETAs and stage progress. */
    public static final class Ticker implements Runnable {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Runnable tick;
        private boolean running;

        public Ticker(Runnable tick) {
            this.tick = tick;
        }

        public void start() {
            if (running) return;
            running = true;
            handler.post(this);
        }

        public void stop() {
            running = false;
            handler.removeCallbacks(this);
        }

        @Override
        public void run() {
            if (!running) return;
            tick.run();
            handler.postDelayed(this, 1000L);
        }
    }

    // ---------------------------------------------------------------- custom views

    /**
     * Route map placeholder (React SVG map in TrackingScreens.tsx). Draws the same roads, park,
     * dashed route, progress line, restaurant pin, home pin and courier dot with shapes only.
     * No map tiles are used.
     */
    public static final class RouteMapView extends View {
        private static final float[] ROAD_X = {-120, -40, 40, 120, 200, 280, 360, 440, 520};
        private static final float[] ROAD_Y = {-120, -30, 60, 150, 240, 330, 420, 510};

        private final Path route = new Path();
        private final PathMeasure measure;
        private final Path partial = new Path();
        private final Path house = new Path();
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint roadPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint parkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint routeBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint routePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint inkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pinTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint paperPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokeInkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tomatoPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dotStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float progress;
        private boolean courier;
        private String initial = "";

        public RouteMapView(Context c) {
            super(c);
            // Same route as the React ROUTE path (M, C, S, S), with the reflected control points.
            route.moveTo(64f, 268f);
            route.cubicTo(110f, 218f, 150f, 236f, 190f, 192f);
            route.cubicTo(230f, 148f, 250f, 144f, 296f, 130f);
            route.cubicTo(342f, 116f, 322f, 124f, 332f, 118f);
            measure = new PathMeasure(route, false);

            house.moveTo(-6f, 2f);
            house.lineTo(0f, -4f);
            house.lineTo(6f, 2f);
            house.lineTo(6f, 8f);
            house.lineTo(-6f, 8f);
            house.close();

            bgPaint.setColor(0xFFEBE6D8);
            roadPaint.setColor(0xFFFBF9F3);
            roadPaint.setStyle(Paint.Style.STROKE);
            roadPaint.setStrokeWidth(14f);
            roadPaint.setStrokeCap(Paint.Cap.ROUND);
            parkPaint.setColor(0xFFD6E2C2);
            routeBgPaint.setColor(withAlpha(INK, 0.2f));
            routeBgPaint.setStyle(Paint.Style.STROKE);
            routeBgPaint.setStrokeWidth(5f);
            routeBgPaint.setStrokeCap(Paint.Cap.ROUND);
            routeBgPaint.setPathEffect(new DashPathEffect(new float[] {2f, 10f}, 0f));
            routePaint.setColor(TOMATO);
            routePaint.setStyle(Paint.Style.STROKE);
            routePaint.setStrokeWidth(5f);
            routePaint.setStrokeCap(Paint.Cap.ROUND);
            inkPaint.setColor(INK);
            pinTextPaint.setColor(BUTTER);
            pinTextPaint.setTextAlign(Paint.Align.CENTER);
            pinTextPaint.setTextSize(14f);
            pinTextPaint.setTypeface(ResourcesCompat.getFont(c, R.font.syne_bold));
            paperPaint.setColor(PAPER);
            strokeInkPaint.setColor(INK);
            strokeInkPaint.setStyle(Paint.Style.STROKE);
            strokeInkPaint.setStrokeWidth(2f);
            tomatoPaint.setColor(TOMATO);
            haloPaint.setColor(withAlpha(TOMATO, 0.2f));
            dotPaint.setColor(TOMATO);
            dotStrokePaint.setColor(0xFFFFFFFF);
            dotStrokePaint.setStyle(Paint.Style.STROKE);
            dotStrokePaint.setStrokeWidth(3f);
        }

        /** progress 0..1 along the route, courier shown while it is on the way. */
        public void setState(float progress, boolean courier, String initial) {
            this.progress = progress;
            this.courier = courier;
            this.initial = initial == null ? "" : initial;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            canvas.drawRect(0, 0, w, h, bgPaint);
            float s = Math.min(w / 400f, h / 380f);
            float tx = (w - 400f * s) / 2f;
            float ty = (h - 380f * s) / 2f;

            canvas.save();
            canvas.translate(tx, ty);
            canvas.scale(s, s);

            for (float x : ROAD_X) canvas.drawLine(x, -200f, x - 45f, 600f, roadPaint);
            for (float y : ROAD_Y) canvas.drawLine(-200f, y, 600f, y - 52f, roadPaint);

            canvas.save();
            canvas.rotate(-8f, 250f, 220f);
            canvas.drawRoundRect(210f, 190f, 290f, 250f, 14f, 14f, parkPaint);
            canvas.restore();

            canvas.drawPath(route, routeBgPaint);

            float len = measure.getLength();
            partial.reset();
            if (len > 0f && progress > 0f) {
                measure.getSegment(0f, len * progress, partial, true);
                canvas.drawPath(partial, routePaint);
            }

            canvas.drawCircle(64f, 268f, 16f, inkPaint);
            canvas.drawText(initial, 64f, 273f, pinTextPaint);

            canvas.drawCircle(332f, 118f, 16f, paperPaint);
            canvas.drawCircle(332f, 118f, 16f, strokeInkPaint);
            canvas.save();
            canvas.translate(332f, 118f);
            canvas.drawPath(house, tomatoPaint);
            canvas.restore();

            if (courier && len > 0f) {
                float[] pos = new float[2];
                measure.getPosTan(len * progress, pos, null);
                canvas.drawCircle(pos[0], pos[1], 22f, haloPaint);
                canvas.drawCircle(pos[0], pos[1], 11f, dotPaint);
                canvas.drawCircle(pos[0], pos[1], 11f, dotStrokePaint);
            }
            canvas.restore();
        }
    }

    /**
     * Press-and-hold confirm (React HoldButton, 1200 ms). The fill grows while held. Releasing
     * early cancels; a full hold runs onConfirm once.
     */
    public static final class HoldButton extends FrameLayout {
        static final long HOLD_MS = 1200L;
        private final View fill;
        private final TextView label;
        private ValueAnimator anim;
        private Runnable onConfirm;
        private String idleText = "";
        private String holdingText = "";

        public HoldButton(Context c) {
            super(c);
            setClickable(true);
            setMinimumHeight(dp(c, 52));
            setBackground(rect(PAPER, dp(c, 999), HAIR_STRONG, dp(c, 1)));
            clipToBackground(this);
            fill = new View(c);
            fill.setBackground(rect(withAlpha(TOMATO, 0.18f), 0, 0, 0));
            fill.setPivotX(0f);
            fill.setScaleX(0f);
            addView(fill, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
            label = text(c, "", 15, TOMATO_INK, R.font.space_grotesk_semibold);
            label.setGravity(android.view.Gravity.CENTER);
            label.setPadding(dp(c, 18), dp(c, 12), dp(c, 18), dp(c, 12));
            addView(label, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT,
                    android.view.Gravity.CENTER_VERTICAL));
        }

        public void setup(String idle, String holding, Runnable confirm) {
            this.idleText = idle;
            this.holdingText = holding;
            this.onConfirm = confirm;
            label.setText("✕  " + idle);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    start();
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    stop();
                    return true;
                default:
                    return super.onTouchEvent(e);
            }
        }

        private void start() {
            if (anim != null && anim.isRunning()) return;
            haptic(this);
            label.setText("✕  " + holdingText);
            anim = ValueAnimator.ofFloat(0f, 1f);
            anim.setDuration(HOLD_MS);
            anim.addUpdateListener(a -> fill.setScaleX((Float) a.getAnimatedValue()));
            anim.addListener(new AnimatorListenerAdapter() {
                private boolean cancelled;

                @Override
                public void onAnimationCancel(Animator a) {
                    cancelled = true;
                }

                @Override
                public void onAnimationEnd(Animator a) {
                    if (cancelled) return;
                    reset();
                    if (onConfirm != null) onConfirm.run();
                }
            });
            anim.start();
        }

        private void stop() {
            if (anim != null && anim.isRunning()) anim.cancel();
            reset();
        }

        private void reset() {
            fill.setScaleX(0f);
            label.setText("✕  " + idleText);
        }
    }

    /** Check mark drawn in a circle (React .check-draw, drawn without the stroke animation). */
    public static final class CheckMark extends View {
        private final Paint circle = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tick = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path check = new Path();

        public CheckMark(Context c) {
            super(c);
            circle.setColor(withAlpha(TOMATO, 0.1f));
            circle.setStyle(Paint.Style.FILL);
            tick.setColor(TOMATO);
            tick.setStyle(Paint.Style.STROKE);
            tick.setStrokeCap(Paint.Cap.ROUND);
            tick.setStrokeJoin(Paint.Join.ROUND);
            check.moveTo(25f, 41f);
            check.lineTo(35f, 51f);
            check.lineTo(56f, 29f);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float s = Math.min(getWidth(), getHeight()) / 80f;
            float cx = 40f * s;
            float cy = 40f * s;
            canvas.drawCircle(cx, cy, 36f * s, circle);
            Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
            ring.setColor(TOMATO);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(3f * s);
            canvas.drawCircle(cx, cy, 36f * s, ring);
            tick.setStrokeWidth(5f * s);
            canvas.save();
            canvas.scale(s, s);
            canvas.drawPath(check, tick);
            canvas.restore();
        }
    }

    /** Layout constant shortcuts, kept private so the public API stays small. */
    private static final class ViewGroupLp {
        static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
        static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

        private ViewGroupLp() {
        }
    }
}
