package app.gebeta.delivery.screens;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;
import java.util.Locale;

import app.gebeta.delivery.GebetaApp;
import app.gebeta.delivery.MainActivity;
import app.gebeta.delivery.R;
import app.gebeta.delivery.data.Catalog;
import app.gebeta.delivery.domain.CartItem;
import app.gebeta.delivery.domain.CartTotals;
import app.gebeta.delivery.domain.PaymentKind;
import app.gebeta.delivery.domain.PaymentMethod;
import app.gebeta.delivery.domain.Restaurant;
import app.gebeta.delivery.domain.Validation;
import app.gebeta.delivery.i18n.T;
import app.gebeta.delivery.nav.Navigator;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;

/**
 * Shared helpers for the ordering screens and their sheets (group OrderingGroup). Builds the small
 * React pieces (Row, Steps, Costs, Empty, Header, split sticky button) as plain Android views.
 */
public final class OrderingGroupSupport {

    public static final int TONE_NONE = 0;
    private static final int HAIR_FILL = 0x0F15140F;   // rgba(21,20,15,0.06)
    private static final int HAIR_STROKE = 0x2415140F; // rgba(21,20,15,0.14)
    private static final int TOMATO_TRACK = 0x59C92A0E; // tomato-ink at 35 percent
    private static final int WHITE_15 = 0x26FFFFFF;

    private OrderingGroupSupport() {
    }

    // ---- access to the store and navigator from fragments that are not BaseScreen ----------

    public static AppStore store(Fragment f) {
        return ((GebetaApp) f.requireActivity().getApplication()).store();
    }

    public static Navigator nav(Fragment f) {
        return ((MainActivity) f.requireActivity()).nav();
    }

    // ---- formatting ---------------------------------------------------------------------------

    /** Port of money(): "Br 1,250" or "Br 12.50", with a no-break space after Br. */
    public static String money(double n) {
        boolean whole = n == Math.floor(n);
        return "Br " + String.format(Locale.US, whole ? "%,.0f" : "%,.2f", n);
    }

    public static String itemsText(Context c, int count) {
        return T.plural(c, "order.item", "order.items", count);
    }

    /** "15-20 min" style window from a restaurant, as in React. */
    public static String minutesWindow(Context c, Restaurant r) {
        return r.getMinuteMin() + "–" + r.getMinuteMax() + " " + T.get(c, "common.min");
    }

    public static String addressLabel(Context c, String label) {
        if ("Home".equals(label)) return T.get(c, "addresses.home");
        if ("Work".equals(label)) return T.get(c, "addresses.work");
        if ("Other".equals(label)) return T.get(c, "addresses.other");
        return label;
    }

    public static String paymentLabel(Context c, PaymentMethod p) {
        return "telebirr".equals(p.id) ? T.get(c, "payment.telebirrLabel") : p.label;
    }

    public static String paymentDetail(Context c, PaymentMethod p) {
        return "telebirr".equals(p.id) ? T.get(c, "payment.telebirrDetail") : p.detail;
    }

    /** Thumb for a bag line: the line's own thumb, then the catalog thumb, then the image. */
    public static String cartImage(CartItem i) {
        if (i.getThumb() != null) return i.getThumb();
        String t = Catalog.thumbOf(i.getDishId());
        return t != null ? t : i.getImage();
    }

    /** Thumb for an order: catalog thumb first (React Confirmation and OrderRow order). */
    public static String orderImage(CartItem i) {
        String t = Catalog.thumbOf(i.getDishId());
        if (t != null) return t;
        return i.getThumb() != null ? i.getThumb() : i.getImage();
    }

    public static Validation.Translator translator(final Context c) {
        return key -> T.get(c, key);
    }

    // ---- drawables and views ------------------------------------------------------------------

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    public static int color(Context c, int res) {
        return ContextCompat.getColor(c, res);
    }

    public static GradientDrawable shape(Context c, int fill, float radiusDp, int strokeColor, float strokeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        if (strokeDp > 0) {
            g.setStroke(dp(c, strokeDp), strokeColor);
        }
        return g;
    }

    public static GradientDrawable circle(Context c, int fill, int strokeColor, float strokeDp) {
        GradientDrawable g = shape(c, fill, 999, strokeColor, strokeDp);
        g.setShape(GradientDrawable.OVAL);
        return g;
    }

    public static Drawable ripple(Context c) {
        TypedValue tv = new TypedValue();
        c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);
        return ContextCompat.getDrawable(c, tv.resourceId);
    }

    public static Typeface font(Context c, int fontRes) {
        return ResourcesCompat.getFont(c, fontRes);
    }

    public static TextView text(Context c, CharSequence s, float sp, int colorRes, int fontRes) {
        TextView tv = new TextView(c);
        tv.setText(s);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color(c, colorRes));
        tv.setTypeface(font(c, fontRes));
        return tv;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lpMargin(Context c, int w, int h, float l, float t, float r, float b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return p;
    }

    /** Drawable by name from the resource convention (dish_x, thumb_x, eth_x). Null when missing. */
    public static Drawable drawableByName(Context c, String name) {
        if (name == null || name.isEmpty()) return null;
        int id = c.getResources().getIdentifier(name, "drawable", c.getPackageName());
        return id == 0 ? null : ContextCompat.getDrawable(c, id);
    }

    /** Rounded photo: clipped to its rounded background. */
    public static ImageView photo(Context c, int wPx, int hPx, float radiusDp) {
        ImageView iv = new ImageView(c);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(shape(c, color(c, R.color.gebeta_cream), radiusDp, 0, 0));
        iv.setClipToOutline(true);
        iv.setLayoutParams(lp(wPx, hPx));
        return iv;
    }

    public static void setPhoto(ImageView iv, String name) {
        iv.setImageDrawable(drawableByName(iv.getContext(), name));
    }

    /**
     * Brand logo or logo text. Brand SVGs are not converted, so known brands show their name as text.
     * Card and cash methods without a logo show a short text instead of an icon.
     */
    public static View logoBadge(Context c, PaymentMethod p, int bg, int fg, int wPx, int hPx) {
        FrameLayout box = new FrameLayout(c);
        box.setBackground(shape(c, bg, 10, 0, 0));
        box.setLayoutParams(lp(wPx, hPx));
        Drawable d = p.logo == null ? null : drawableByName(c, p.logo);
        if (d != null) {
            ImageView iv = new ImageView(c);
            iv.setImageDrawable(d);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            int pad = dp(c, 6);
            iv.setPadding(pad, pad, pad, pad);
            box.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            // Brand names do not fit a 34dp tile at 11sp; keep one line and shrink long labels.
            String label = badgeText(p);
            float labelSp = label.length() > 6 ? 7 : label.length() > 4 ? 8 : 10.5f;
            TextView t = text(c, label, labelSp, R.color.gebeta_paper,
                    R.font.space_grotesk_bold);
            t.setGravity(Gravity.CENTER);
            t.setSingleLine(true);
            t.setTextColor(fg);
            int pad = dp(c, 2);
            t.setPadding(pad, 0, pad, 0);
            box.addView(t, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
        }
        return box;
    }

    private static String badgeText(PaymentMethod p) {
        if ("brand_cbe".equals(p.logo)) return "CBE";
        if ("brand_telebirr".equals(p.logo)) return "telebirr";
        if ("brand_visa".equals(p.logo)) return "VISA";
        if ("brand_mastercard".equals(p.logo)) return "MC";
        if (p.kind == PaymentKind.CASH) return "Br";
        if (p.kind == PaymentKind.CARD) return "CARD";
        return "•";
    }

    // ---- rows and lists -----------------------------------------------------------------------

    /** Port of ui.tsx Row: tone icon, title, optional detail, trailing value or chevron. */
    public static LinearLayout row(Context c, String glyph, int toneRes, String title, String detail,
                                   String trailing, View.OnClickListener click) {
        LinearLayout r = baseRow(c);
        r.setOnClickListener(click);

        FrameLayout icon = new FrameLayout(c);
        icon.setBackground(circle(c, toneRes != TONE_NONE ? color(c, toneRes) : HAIR_FILL, 0, 0));
        icon.setLayoutParams(lp(dp(c, 36), dp(c, 36)));
        int glyphColor = toneRes == R.color.gebeta_butter || toneRes == TONE_NONE
                ? color(c, R.color.gebeta_ink) : color(c, R.color.gebeta_paper);
        TextView g = text(c, glyph, 16, R.color.gebeta_ink, R.font.space_grotesk_bold);
        g.setTextColor(glyphColor);
        g.setGravity(Gravity.CENTER);
        icon.addView(g, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        r.addView(icon);

        LinearLayout copy = new LinearLayout(c);
        copy.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams copyLp = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        copyLp.weight = 1;
        copyLp.setMargins(dp(c, 12), 0, dp(c, 8), 0);
        copy.setLayoutParams(copyLp);
        copy.addView(text(c, title, 15, R.color.gebeta_ink, R.font.space_grotesk_semibold));
        if (detail != null && !detail.isEmpty()) {
            copy.addView(text(c, detail, 13, R.color.gebeta_muted, R.font.space_grotesk_regular));
        }
        r.addView(copy);

        if (trailing != null) {
            TextView v = text(c, trailing, 13, R.color.gebeta_ink, R.font.space_grotesk_semibold);
            r.addView(v);
        } else {
            r.addView(text(c, "›", 20, R.color.gebeta_muted, R.font.space_grotesk_regular));
        }
        return r;
    }

    /** Select row: radio, optional leading view, title and detail. */
    public static LinearLayout selectRow(Context c, boolean on, View leading, String title, String detail,
                                         View.OnClickListener click) {
        LinearLayout r = baseRow(c);
        r.setOnClickListener(click);

        FrameLayout radio = new FrameLayout(c);
        radio.setBackground(circle(c, on ? color(c, R.color.gebeta_ink) : 0, on
                ? color(c, R.color.gebeta_ink) : HAIR_STROKE, 1.5f));
        radio.setLayoutParams(lp(dp(c, 22), dp(c, 22)));
        if (on) {
            TextView check = text(c, "✓", 12, R.color.gebeta_paper, R.font.space_grotesk_bold);
            check.setGravity(Gravity.CENTER);
            radio.addView(check, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
        }
        r.addView(radio);

        if (leading != null) {
            LinearLayout.LayoutParams lpLead = new LinearLayout.LayoutParams(leading.getLayoutParams());
            lpLead.setMargins(dp(c, 12), 0, 0, 0);
            r.addView(leading, lpLead);
        }

        LinearLayout copy = new LinearLayout(c);
        copy.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams copyLp = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        copyLp.weight = 1;
        copyLp.setMargins(dp(c, 12), 0, dp(c, 4), 0);
        copy.setLayoutParams(copyLp);
        copy.addView(text(c, title, 15, R.color.gebeta_ink, R.font.space_grotesk_semibold));
        if (detail != null && !detail.isEmpty()) {
            copy.addView(text(c, detail, 13, R.color.gebeta_muted, R.font.space_grotesk_regular));
        }
        r.addView(copy);
        return r;
    }

    private static LinearLayout baseRow(Context c) {
        LinearLayout r = new LinearLayout(c);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(c, 60));
        int pad = dp(c, 14);
        r.setPadding(pad, dp(c, 10), pad, dp(c, 10));
        r.setBackground(ripple(c));
        r.setClickable(true);
        r.setFocusable(true);
        r.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return r;
    }

    /** Adds a row to a card, with a hairline between rows (React .card.list). */
    public static void addRow(Context c, LinearLayout card, View row) {
        if (card.getChildCount() > 0) {
            View hair = new View(c);
            hair.setBackgroundColor(color(c, R.color.gebeta_hair));
            card.addView(hair, lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 1)));
        }
        card.addView(row);
    }

    /** Dashed "add" row (React .add-row). */
    public static TextView addButton(Context c, String glyph, String label, View.OnClickListener click) {
        TextView t = text(c, glyph + "  " + label, 14, R.color.gebeta_ink_2, R.font.space_grotesk_semibold);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(c, 54));
        t.setBackground(dashed(c));
        t.setClickable(true);
        t.setFocusable(true);
        t.setOnClickListener(click);
        t.setLayoutParams(lpMargin(c, ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 54), 0, 0, 0, 12));
        return t;
    }

    private static GradientDrawable dashed(Context c) {
        GradientDrawable g = shape(c, 0, 18, 0, 0);
        g.setStroke(dp(c, 1.5f), 0x3815140F, dp(c, 6), dp(c, 4));
        return g;
    }

    /** Pill chip (React .chip), with the on state filled ink. */
    public static TextView chip(Context c, String s, boolean on, View.OnClickListener click) {
        TextView t = text(c, s, 13, on ? R.color.gebeta_paper : R.color.gebeta_ink, R.font.space_grotesk_semibold);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(c, 44));
        int padH = dp(c, 14);
        t.setPadding(padH, dp(c, 8), padH, dp(c, 8));
        t.setBackground(on ? shape(c, color(c, R.color.gebeta_ink), 999, 0, 0)
                : shape(c, color(c, R.color.gebeta_paper), 999, HAIR_STROKE, 1));
        t.setClickable(true);
        t.setFocusable(true);
        t.setOnClickListener(click);
        return t;
    }

    // ---- checkout steps and costs -------------------------------------------------------------

    /** Port of Steps (Shared.tsx): caption plus the 4-dot track. Labels are in the caption (phones). */
    public static void bindSteps(Context c, LinearLayout track, TextView caption, int current) {
        String[] labels = {
                T.get(c, "steps.address"), T.get(c, "steps.delivery"),
                T.get(c, "steps.payment"), T.get(c, "steps.review")
        };
        caption.setText(T.get(c, "checkout.stepOf", current + 1, labels.length) + " · " + labels[current]);
        track.removeAllViews();
        for (int i = 0; i < labels.length; i++) {
            boolean done = i < current;
            boolean now = i == current;
            FrameLayout dot = new FrameLayout(c);
            int fill = done ? color(c, R.color.gebeta_ink) : now ? color(c, R.color.gebeta_tomato_ink) : 0;
            int stroke = done || now ? fill : HAIR_STROKE;
            dot.setBackground(circle(c, fill, stroke, 1));
            dot.setLayoutParams(lp(dp(c, 20), dp(c, 20)));
            dot.setContentDescription(labels[i]);
            TextView n = text(c, done ? "✓" : String.valueOf(i + 1), 10,
                    done || now ? R.color.gebeta_paper : R.color.gebeta_muted, R.font.space_grotesk_bold);
            n.setGravity(Gravity.CENTER);
            dot.addView(n, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            track.addView(dot);
            if (i < labels.length - 1) {
                View bar = new View(c);
                int barColor = i < current ? color(c, R.color.gebeta_ink)
                        : i == current ? TOMATO_TRACK : color(c, R.color.gebeta_hair_2);
                bar.setBackgroundColor(barColor);
                LinearLayout.LayoutParams bp = lp(0, dp(c, 2));
                bp.weight = 1;
                bp.setMargins(dp(c, 4), 0, dp(c, 4), 0);
                bp.gravity = Gravity.CENTER_VERTICAL;
                track.addView(bar, bp);
            }
        }
    }

    /** Port of Costs (Shared.tsx). box is the card that receives the lines. */
    public static void bindCosts(Context c, LinearLayout box, CartTotals t, int deliveryOption, String promo) {
        box.removeAllViews();
        String deliveryLabel = T.get(c, "costs.delivery")
                + (deliveryOption == 1 ? " · " + T.get(c, "costs.priority") : "");
        box.addView(costLine(c, T.get(c, "costs.subtotal"), money(t.subtotal), R.color.gebeta_ink, false));
        box.addView(costLine(c, deliveryLabel,
                t.deliveryFee > 0 ? money(t.deliveryFee) : T.get(c, "common.free"),
                t.deliveryFee > 0 ? R.color.gebeta_ink : R.color.gebeta_cobalt, false));
        box.addView(costLine(c, T.get(c, "costs.serviceFee"), money(t.serviceFee), R.color.gebeta_ink, false));
        box.addView(costLine(c, T.get(c, "costs.vat"), money(t.tax), R.color.gebeta_ink, false));
        if (promo != null && !promo.isEmpty()) {
            box.addView(costLine(c, T.get(c, "costs.promo") + " · " + promo,
                    "−" + money(t.discount), R.color.gebeta_tomato_ink, false));
        }
        View hair = new View(c);
        hair.setBackgroundColor(color(c, R.color.gebeta_hair));
        LinearLayout.LayoutParams hp = lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 1));
        hp.setMargins(0, dp(c, 8), 0, 0);
        box.addView(hair, hp);
        box.addView(costLine(c, T.get(c, "costs.total"), money(t.total), R.color.gebeta_ink, true));
    }

    private static LinearLayout costLine(Context c, String label, String value, int valueColor, boolean total) {
        LinearLayout r = new LinearLayout(c);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(c, total ? 10 : 5), 0, dp(c, total ? 2 : 5));
        r.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView l = text(c, label, total ? 15 : 13.5f,
                total ? R.color.gebeta_ink : R.color.gebeta_muted,
                total ? R.font.space_grotesk_semibold : R.font.space_grotesk_regular);
        LinearLayout.LayoutParams ll = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        ll.weight = 1;
        r.addView(l, ll);
        TextView v = text(c, value, total ? 22 : 13.5f, valueColor,
                total ? R.font.syne_bold : R.font.space_grotesk_semibold);
        r.addView(v);
        return r;
    }

    // ---- empty state, topbar, split button ---------------------------------------------------

    /** Fills the ordering_empty include (port of Empty). action may be null to hide the button. */
    public static void bindEmpty(View root, String glyph, String title, String body, String action,
                                 View.OnClickListener onAction) {
        ((TextView) root.findViewById(R.id.empty_glyph)).setText(glyph);
        ((TextView) root.findViewById(R.id.empty_title)).setText(title);
        ((TextView) root.findViewById(R.id.empty_text)).setText(body);
        TextView act = root.findViewById(R.id.empty_action);
        if (action == null) {
            act.setVisibility(View.GONE);
        } else {
            act.setVisibility(View.VISIBLE);
            act.setText(action);
            act.setOnClickListener(onAction);
        }
    }

    /** Fills the ordering_topbar include (port of Header). action may be null. */
    public static void bindTopbar(View root, String title, View.OnClickListener onBack,
                                  String actionLabel, View.OnClickListener onAction) {
        Context c = root.getContext();
        TextView back = root.findViewById(R.id.topbar_back);
        back.setContentDescription(T.get(c, "common.back"));
        back.setOnClickListener(onBack);
        ((TextView) root.findViewById(R.id.topbar_title)).setText(title);
        TextView act = root.findViewById(R.id.topbar_action);
        if (actionLabel == null) {
            act.setVisibility(View.INVISIBLE);
            act.setOnClickListener(null);
        } else {
            act.setVisibility(View.VISIBLE);
            act.setText(actionLabel);
            act.setOnClickListener(onAction);
        }
    }

    /** Sticky split button (React Button with a label on the left and the amount on the right). */
    public static LinearLayout splitButton(Context c, String label, String amount, int bgRes,
                                           View.OnClickListener click) {
        LinearLayout b = new LinearLayout(c);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setMinimumHeight(dp(c, 52));
        int padH = dp(c, 18);
        b.setPadding(padH, 0, padH, 0);
        b.setBackgroundResource(bgRes);
        b.setClickable(true);
        b.setFocusable(true);
        b.setOnClickListener(click);
        b.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 52)));
        TextView l = text(c, label, 16, R.color.gebeta_paper, R.font.space_grotesk_semibold);
        LinearLayout.LayoutParams ll = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        ll.weight = 1;
        b.addView(l, ll);
        b.addView(text(c, amount, 16, R.color.gebeta_paper, R.font.syne_bold));
        return b;
    }

    // ---- navigation ---------------------------------------------------------------------------

    /** React back(): clears checkout editing, then pops history (home when empty). */
    public static void back(AppStore store, Navigator nav) {
        store.setCheckoutEditing(false);
        if (!nav.back()) {
            nav.resetTo(Screen.HOME);
        }
    }

    /** React goFromCheckout(): marks checkout editing and opens the step. */
    public static void goFromCheckout(AppStore store, Navigator nav, String next) {
        store.setCheckoutEditing(true);
        nav.go(next);
    }

    /**
     * React finishCheckoutEdit(): returns to checkout and drops the screens above it. Navigator has
     * no truncate, so this pops until checkout is current (see report).
     */
    public static void finishCheckoutEdit(AppStore store, Navigator nav) {
        store.setCheckoutEditing(false);
        int guard = 0;
        while (!Screen.CHECKOUT.equals(nav.currentId()) && nav.hasHistory() && guard++ < 32) {
            nav.back();
        }
        if (!Screen.CHECKOUT.equals(nav.currentId())) {
            nav.resetTo(Screen.CHECKOUT);
        }
    }

    /** React openExplore() with default options. */
    public static void openExplore(AppStore store, Navigator nav) {
        store.openExplore(null, false);
        nav.switchTab(Screen.EXPLORE);
    }

    // ---- feedback -----------------------------------------------------------------------------

    /**
     * Short confirmation message for toasts that the store does not expose as a public call.
     * Anchor should be a view that stays attached (the content view for sheets).
     */
    public static void notice(View anchor, String key, Object... args) {
        if (anchor == null) return;
        Snackbar.make(anchor, T.get(anchor.getContext(), key, args), Snackbar.LENGTH_SHORT).show();
    }

    /** Destructive or plain confirm (React a.confirm). The onConfirm runs only on the positive button. */
    public static void confirm(Context c, String titleKey, String messageKey, Object[] messageArgs,
                               String confirmKey, Runnable onConfirm) {
        Object[] args = messageArgs == null ? new Object[0] : messageArgs;
        new MaterialAlertDialogBuilder(c)
                .setTitle(T.get(c, titleKey))
                .setMessage(T.get(c, messageKey, args))
                .setPositiveButton(T.get(c, confirmKey), (d, w) -> onConfirm.run())
                .setNegativeButton(T.get(c, "common.cancel"), null)
                .show();
    }

    /** Payment label for the wallet card and rows (React paymentLabel). */
    public static String payLabel(Context c, PaymentMethod p) {
        return paymentLabel(c, p);
    }

    /** Sum of quantities. */
    public static int itemCount(List<CartItem> items) {
        int n = 0;
        for (CartItem i : items) n += i.getQty();
        return n;
    }

    /** A TextWatcher that runs onChanged after each edit. */
    public static TextWatcher onTextChanged(final Runnable onChanged) {
        return new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                onChanged.run();
            }

            @Override
            public void afterTextChanged(Editable e) {
            }
        };
    }

    public static View contentOf(Fragment f) {
        return f.requireActivity().findViewById(android.R.id.content);
    }

    /**
     * React PaymentStep (OrderingScreens.tsx). manage = saved-payments (no steps, no review button,
     * removable rows show a delete control). Shared by PaymentsScreen and SavedPaymentsScreen.
     */
    public static void renderPaymentStep(Fragment f, View root, boolean manage) {
        final Context c = f.requireContext();
        final AppStore s = store(f);
        final Navigator nav = nav(f);
        List<PaymentMethod> payments = s.getPayments();
        String paymentId = s.getPaymentId();
        PaymentMethod pm = null;
        for (PaymentMethod p : payments) {
            if (p.id.equals(paymentId)) {
                pm = p;
                break;
            }
        }
        if (pm == null && !payments.isEmpty()) pm = payments.get(0);
        boolean isCash = pm != null && pm.kind == PaymentKind.CASH;

        LinearLayout track = root.findViewById(R.id.steps_track);
        if (track != null) {
            bindSteps(c, track, root.findViewById(R.id.steps_caption), 2);
        }
        ((TextView) root.findViewById(R.id.pay_large_title))
                .setText(T.get(c, manage ? "checkout.wallet" : "checkout.howToPay"));

        LinearLayout wallet = root.findViewById(R.id.pay_wallet);
        wallet.removeAllViews();
        if (pm != null) {
            wallet.addView(walletCard(c, s, pm, isCash));
        }

        LinearLayout list = root.findViewById(R.id.pay_list);
        list.removeAllViews();
        for (final PaymentMethod p : payments) {
            final String label = paymentLabel(c, p);
            boolean on = p.id.equals(paymentId);
            View leading = logoBadge(c, p,
                    p.logo != null ? color(c, R.color.white) : color(c, R.color.gebeta_ink),
                    p.logo != null ? color(c, R.color.gebeta_ink) : color(c, R.color.gebeta_paper),
                    dp(c, 34), dp(c, 34));
            LinearLayout select = selectRow(c, on, leading, label, paymentDetail(c, p), v -> {
                s.setPaymentId(p.id);
                if (manage) notice(contentOf(f), "toast.defaultPayment", label);
            });
            LinearLayout outer = new LinearLayout(c);
            outer.setOrientation(LinearLayout.HORIZONTAL);
            outer.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams sel = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
            sel.weight = 1;
            outer.addView(select, sel);
            if (Boolean.TRUE.equals(p.removable)) {
                TextView rm = text(c, "×", 18, R.color.gebeta_muted, R.font.space_grotesk_regular);
                rm.setGravity(Gravity.CENTER);
                rm.setMinWidth(dp(c, 44));
                rm.setMinHeight(dp(c, 44));
                rm.setClickable(true);
                rm.setFocusable(true);
                rm.setContentDescription(T.get(c, "payment.removeCard"));
                rm.setOnClickListener(v -> confirm(c, "card.removeTitle", "card.removeMessage",
                        new Object[] {label}, "common.delete", () -> s.deletePayment(p.id)));
                outer.addView(rm);
            }
            addRow(c, list, outer);
        }

        FrameLayout add = root.findViewById(R.id.pay_add);
        add.removeAllViews();
        add.addView(addButton(c, "+", T.get(c, "checkout.addCard"),
                v -> AddCardSheet.show(f.getParentFragmentManager())));

        Button action = root.findViewById(R.id.pay_action);
        if (action != null && !manage) {
            action.setText(T.get(c, s.isCheckoutEditing() ? "checkout.doneEditing" : "checkout.reviewOrder"));
            action.setOnClickListener(v -> {
                if (s.isCheckoutEditing()) {
                    finishCheckoutEdit(s, nav);
                } else {
                    nav.go(Screen.CHECKOUT);
                }
            });
        }
    }

    private static View walletCard(Context c, AppStore s, PaymentMethod pm, boolean isCash) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(isCash ? R.drawable.ordering_bg_wallet_cash : R.drawable.ordering_bg_wallet);
        int padV = dp(c, 20);
        int padH = dp(c, 22);
        card.setPadding(padH, padV, padH, padV);
        card.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout top = new LinearLayout(c);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView kicker = text(c, T.get(c, isCash ? "payment.cashBadge" : "checkout.wallet"), 11,
                R.color.gebeta_butter, R.font.ibm_plex_mono_regular);
        kicker.setAllCaps(true);
        LinearLayout.LayoutParams kl = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        kl.weight = 1;
        top.addView(kicker, kl);
        if (pm.logo != null || isCash) {
            int chipBg = pm.logo != null ? color(c, R.color.white) : 0x26FFFFFF;
            int chipFg = pm.logo != null ? color(c, R.color.gebeta_ink) : color(c, R.color.gebeta_butter);
            top.addView(logoBadge(c, pm, chipBg, chipFg, ViewGroup.LayoutParams.WRAP_CONTENT, dp(c, 34)));
        }
        card.addView(top, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View spacer = new View(c);
        LinearLayout.LayoutParams sp = lp(ViewGroup.LayoutParams.MATCH_PARENT, 0);
        sp.weight = 1;
        card.addView(spacer, sp);

        card.addView(text(c, paymentLabel(c, pm), 24, R.color.gebeta_paper, R.font.syne_bold));
        String name = s.getProfile() == null ? "" : s.getProfile().name;
        // React: holder name on the left, DEFAULT pill bottom-right on the same row.
        LinearLayout bottom = new LinearLayout(c);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        TextView holder = text(c, name, 13, R.color.gebeta_paper, R.font.space_grotesk_regular);
        holder.setAlpha(0.85f);
        LinearLayout.LayoutParams hl = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        hl.weight = 1;
        bottom.addView(holder, hl);
        if (pm.id.equals(s.getPaymentId())) {
            TextView badge = text(c, T.get(c, "common.default"), 9.5f, R.color.gebeta_paper,
                    R.font.ibm_plex_mono_regular);
            badge.setAllCaps(true);
            badge.setBackground(shape(c, 0x2EFFFFFF, 999, 0, 0));
            int pH = dp(c, 10);
            int pV = dp(c, 5);
            badge.setPadding(pH, pV, pH, pV);
            bottom.addView(badge, lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        card.addView(bottom, lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return card;
    }
}
