package app.gebeta.delivery.screens;

import android.content.Context;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import app.gebeta.delivery.GebetaApp;
import app.gebeta.delivery.MainActivity;
import app.gebeta.delivery.R;
import app.gebeta.delivery.data.Catalog;
import app.gebeta.delivery.domain.Dish;
import app.gebeta.delivery.domain.Restaurant;
import app.gebeta.delivery.i18n.T;
import app.gebeta.delivery.nav.Navigator;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.DialogSpec;
import app.gebeta.delivery.state.Screen;

/**
 * Helpers and shared widget builders for the DiscoveryGroup screens (Explore, Restaurant, Food,
 * Favorites, Filters sheet). Ports of src/screens/Shared.tsx (RestaurantCard, SectionHead, Empty,
 * BagBar), src/ui.tsx (Choice rows, FavButton, money) and the labels from DiscoveryScreens.tsx.
 * Other groups may reuse the static builders.
 */
public final class DiscoveryGroupSupport {

    // Sort keys, the canonical values of the TS Filters.sort union.
    public static final String SORT_RECOMMENDED = "Recommended";
    public static final String SORT_FASTEST = "Fastest delivery";
    public static final String SORT_TOP_RATED = "Top rated";
    public static final String SORT_LOWEST_FEE = "Lowest fee";
    public static final String CUISINE_ALL = "All";

    // Glyphs stand in for the React icon registry. See the report for the substitution list.
    public static final String GLYPH_SEARCH = "⌕";
    public static final String GLYPH_CLOSE = "✕";
    public static final String GLYPH_BACK = "‹";
    public static final String GLYPH_STAR = "★";
    public static final String GLYPH_CLOCK = "◷";
    public static final String GLYPH_GIFT = "✦";
    public static final String GLYPH_FILTER = "≡";
    public static final String GLYPH_BAG = "◫";
    public static final String GLYPH_HEART_ON = "♥";
    public static final String GLYPH_HEART_OFF = "♡";
    public static final String GLYPH_PLUS = "+";
    public static final String GLYPH_MINUS = "−";

    private static final DecimalFormat MONEY_FORMAT = new DecimalFormat("#,##0.##",
            DecimalFormatSymbols.getInstance(Locale.US));
    private static final DecimalFormat NUMBER_FORMAT = new DecimalFormat("#.##",
            DecimalFormatSymbols.getInstance(Locale.US));

    static {
        MONEY_FORMAT.setRoundingMode(RoundingMode.HALF_UP);
        NUMBER_FORMAT.setRoundingMode(RoundingMode.HALF_UP);
    }

    private DiscoveryGroupSupport() {
    }

    /** TextWatcher that only reports the new text. */
    public abstract static class SimpleTextWatcher implements TextWatcher {
        public abstract void onChanged(CharSequence text);

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            onChanged(s);
        }

        @Override
        public void afterTextChanged(Editable s) {
        }
    }

    // ---- Store and navigation -------------------------------------------------------------

    public static AppStore store(Fragment f) {
        return ((GebetaApp) f.requireActivity().getApplication()).store();
    }

    public static Navigator nav(Fragment f) {
        return ((MainActivity) f.requireActivity()).nav();
    }

    /** React back(): pops one screen, or goes home when there is no history. */
    public static void goBack(Fragment f) {
        if (!nav(f).back()) {
            nav(f).resetTo(Screen.HOME);
        }
    }

    /** React openRestaurant(id): store state first, then show the screen. */
    public static void openRestaurant(Fragment f, String restaurantId) {
        store(f).openRestaurant(restaurantId);
        nav(f).go(Screen.RESTAURANT);
    }

    /** React openDish(id, editKey): store state first, then show the screen. */
    public static void openDish(Fragment f, String dishId, @Nullable String editKey) {
        store(f).openDish(dishId, editKey);
        nav(f).go(Screen.FOOD);
    }

    /**
     * Shows the store's pending "new bag" dialog (set by tryAddToCart when the bag holds another
     * restaurant). Clears the store dialog first, so the same request is not shown twice.
     */
    public static void showPendingBagDialog(Fragment f) {
        AppStore store = store(f);
        DialogSpec spec = store.getDialog();
        if (spec == null) {
            return;
        }
        store.setDialog(null);
        Context ctx = f.requireContext();
        Object[] args = spec.messageArgs == null ? new Object[0] : spec.messageArgs;
        AlertDialog dialog = new MaterialAlertDialogBuilder(ctx)
                .setTitle(T.get(ctx, spec.titleKey))
                .setMessage(T.get(ctx, spec.messageKey, args))
                .setPositiveButton(T.get(ctx, spec.confirmKey), (d, which) -> {
                    if (spec.onConfirm != null) {
                        spec.onConfirm.run();
                    }
                })
                .setNegativeButton(T.get(ctx, "common_cancel"), null)
                .create();
        dialog.show();
        if (spec.destructive) {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(ContextCompat.getColor(ctx, R.color.gebeta_tomato_ink));
        }
    }

    // ---- Formatting ------------------------------------------------------------------------

    /** Port of ui.tsx money(): "Br 1,250", "Br 12.5" (NBSP after Br). */
    public static String money(double n) {
        return "Br " + MONEY_FORMAT.format(n);
    }

    /** Plain number for ratings: 4.8 -> "4.8", 5.0 -> "5". */
    public static String number(double n) {
        return NUMBER_FORMAT.format(n);
    }

    public static String cuisineLabel(Context ctx, String cuisine) {
        if (cuisine == null) {
            return "";
        }
        if (!Catalog.CUISINES.contains(cuisine)) {
            return cuisine;
        }
        return T.get(ctx, "cuisine_" + cuisine.toLowerCase(Locale.ROOT));
    }

    public static String sortLabel(Context ctx, String sort) {
        if (SORT_FASTEST.equals(sort)) return T.get(ctx, "filters_sortFastest");
        if (SORT_TOP_RATED.equals(sort)) return T.get(ctx, "filters_sortTopRated");
        if (SORT_LOWEST_FEE.equals(sort)) return T.get(ctx, "filters_sortLowestFee");
        return T.get(ctx, "filters_sortRecommended");
    }

    /** Port of priceTierLabel. Empty for tiers other than 1..3. */
    public static String priceTierLabel(Context ctx, int price) {
        if (price == 1) return T.get(ctx, "price_budget");
        if (price == 2) return T.get(ctx, "price_midrange");
        if (price == 3) return T.get(ctx, "price_premium");
        return "";
    }

    /** Port of the fee chip text: "Br 30 delivery" or "Free delivery". */
    public static String feeText(Context ctx, double fee) {
        if (fee > 0) {
            return money(fee) + " " + T.get(ctx, "costs_delivery").toLowerCase(Locale.ROOT);
        }
        return T.get(ctx, "common_freeDelivery");
    }

    /** Port of the time line: "25–35 min  ·  Mid-range". */
    public static String timeText(Context ctx, Restaurant r) {
        return r.getMinuteMin() + "–" + r.getMinuteMax() + " " + T.get(ctx, "common_min")
                + "  ·  " + priceTierLabel(ctx, r.getPrice());
    }

    /** Port of the dish count detail: "1 match" / "3 matches". */
    public static String countText(Context ctx, String oneKey, String manyKey, int count) {
        return T.get(ctx, count == 1 ? oneKey : manyKey, count);
    }

    // ---- Catalog helpers -------------------------------------------------------------------

    /** Port of the Explore dish quick-search: up to four dishes whose name, desc or local name match. */
    public static List<Dish> dishHits(String query) {
        List<Dish> out = new ArrayList<>();
        String ql = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (ql.isEmpty()) {
            return out;
        }
        for (Dish d : Catalog.ALL_DISHES) {
            if (contains(d.getName(), ql) || contains(d.getDesc(), ql) || contains(d.getLocal(), ql)) {
                out.add(d);
                if (out.size() == 4) {
                    break;
                }
            }
        }
        return out;
    }

    private static boolean contains(@Nullable String text, String lowerNeedle) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(lowerNeedle);
    }

    /** React: d.thumb ?? d.image. */
    public static String dishThumb(Dish d) {
        return d.getThumb() != null ? d.getThumb() : d.getImage();
    }

    /** React: r.thumb ?? r.image. */
    public static String restaurantThumb(Restaurant r) {
        return r.getThumb() != null ? r.getThumb() : r.getImage();
    }

    // ---- Images ----------------------------------------------------------------------------

    /** Resolves a drawable by its convention name (dish_x, thumb_x, eth_campaign). 0 when missing. */
    public static int drawableId(Context ctx, @Nullable String name) {
        if (name == null || name.trim().isEmpty()) {
            return 0;
        }
        return ctx.getResources().getIdentifier(name, "drawable", ctx.getPackageName());
    }

    public static void bindImage(ImageView view, @Nullable String name) {
        int id = drawableId(view.getContext(), name);
        if (id == 0) {
            view.setImageDrawable(null);
        } else {
            view.setImageResource(id);
        }
    }

    // ---- Shared widgets --------------------------------------------------------------------

    /** Port of SectionHead. Returns an inflated view; the caller adds it to its container. */
    public static View sectionHead(Context ctx, @Nullable ViewGroup parent, String title,
                                   @Nullable String detail) {
        View v = LayoutInflater.from(ctx).inflate(R.layout.item_discovery_section_head, parent, false);
        ((TextView) v.findViewById(R.id.section_title)).setText(title);
        TextView d = v.findViewById(R.id.section_detail);
        if (detail == null || detail.isEmpty()) {
            d.setVisibility(View.GONE);
        } else {
            d.setText(detail);
        }
        return v;
    }

    /**
     * Port of Empty. glyph is a text icon; actionLabel null hides the button.
     */
    public static View emptyState(Context ctx, @Nullable ViewGroup parent, String glyph, String title,
                                  String text, @Nullable String actionLabel, @Nullable Runnable onAction) {
        View v = LayoutInflater.from(ctx).inflate(R.layout.item_discovery_empty, parent, false);
        ((TextView) v.findViewById(R.id.empty_icon)).setText(glyph);
        ((TextView) v.findViewById(R.id.empty_title)).setText(title);
        ((TextView) v.findViewById(R.id.empty_text)).setText(text);
        TextView action = v.findViewById(R.id.empty_action);
        if (actionLabel == null) {
            action.setVisibility(View.GONE);
        } else {
            action.setVisibility(View.VISIBLE);
            action.setText(actionLabel);
            action.setOnClickListener(x -> {
                if (onAction != null) {
                    onAction.run();
                }
            });
        }
        return v;
    }

    /**
     * Port of RestaurantCard (full and compact). Tapping opens the restaurant. The heart toggles the
     * saved kitchen in the store. Compact cards are 252dp wide with a 164dp image.
     */
    public static View restaurantCard(Fragment f, @Nullable ViewGroup parent, Restaurant r, boolean compact) {
        Context ctx = f.requireContext();
        View v = LayoutInflater.from(ctx).inflate(R.layout.item_discovery_restaurant_card, parent, false);

        View media = v.findViewById(R.id.card_media);
        if (compact) {
            media.getLayoutParams().height = ctx.getResources()
                    .getDimensionPixelSize(R.dimen.discovery_card_media_compact_height);
            if (v.getLayoutParams() != null) {
                v.getLayoutParams().width = ctx.getResources()
                        .getDimensionPixelSize(R.dimen.discovery_card_compact_width);
            }
        }
        bindImage(v.findViewById(R.id.card_image), restaurantThumb(r));
        ((TextView) v.findViewById(R.id.card_fee)).setText(feeText(ctx, r.getFee()));
        ((TextView) v.findViewById(R.id.card_name)).setText(r.getName());
        ((TextView) v.findViewById(R.id.card_type)).setText(r.getType());
        ((TextView) v.findViewById(R.id.card_rating)).setText(ratingText(ctx, r.getRating()));
        ((TextView) v.findViewById(R.id.card_time)).setText(timeText(ctx, r));

        boolean saved = store(f).getFavoriteRestaurantIds().contains(r.getId());
        bindFavButton(f, v.findViewById(R.id.card_fav), saved,
                T.get(ctx, "favorites_save", r.getName()),
                T.get(ctx, "favorites_remove", r.getName()),
                () -> store(f).toggleFavoriteRestaurant(r.getId()));

        v.findViewById(R.id.card_body).setOnClickListener(x -> openRestaurant(f, r.getId()));
        return v;
    }

    /**
     * Port of BagBar. Hidden when the bag is empty. Tapping opens the bag (cart).
     */
    public static void bindBagBar(Fragment f, View bar) {
        AppStore store = store(f);
        int count = store.getCartCount();
        if (count == 0) {
            bar.setVisibility(View.GONE);
            return;
        }
        Context ctx = f.requireContext();
        bar.setVisibility(View.VISIBLE);
        ((TextView) bar.findViewById(R.id.bag_count)).setText(String.valueOf(count));
        ((TextView) bar.findViewById(R.id.bag_label)).setText(T.get(ctx, "cart_viewBag"));
        ((TextView) bar.findViewById(R.id.bag_subtotal)).setText(money(store.getTotals().subtotal));
        bar.setOnClickListener(x -> nav(f).go(Screen.CART));
    }

    /** Star in gold, number in ink, as React .rating svg. */
    public static CharSequence ratingText(Context ctx, double rating) {
        String text = GLYPH_STAR + " " + number(rating);
        SpannableString s = new SpannableString(text);
        s.setSpan(new ForegroundColorSpan(ContextCompat.getColor(ctx, R.color.gebeta_gold)),
                0, GLYPH_STAR.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    /**
     * Port of FavButton. Shows a filled or outlined heart. Labels are already localised.
     */
    public static void bindFavButton(Fragment f, TextView fav, boolean on, String saveLabel,
                                     String removeLabel, Runnable toggle) {
        fav.setText(on ? GLYPH_HEART_ON : GLYPH_HEART_OFF);
        fav.setTextColor(ContextCompat.getColor(f.requireContext(),
                on ? R.color.gebeta_tomato : R.color.gebeta_ink));
        fav.setContentDescription(on ? removeLabel : saveLabel);
        fav.setSelected(on);
        fav.setOnClickListener(x -> toggle.run());
    }

    /**
     * Port of ui.tsx Choice row. checkbox true gives a square (multi select), false a radio.
     * showDivider adds the hairline above the row, as in .choice > button + button.
     */
    public static View choiceRow(Context ctx, ViewGroup parent, String label, @Nullable String price,
                                 boolean selected, boolean checkbox, boolean showDivider, Runnable onClick) {
        View row = LayoutInflater.from(ctx).inflate(R.layout.item_discovery_choice_option, parent, false);
        View indicator = row.findViewById(R.id.choice_indicator);
        indicator.setBackgroundResource(checkbox ? R.drawable.bg_discovery_box : R.drawable.bg_discovery_radio);
        indicator.setSelected(selected);
        ((TextView) row.findViewById(R.id.choice_name)).setText(label);
        TextView priceView = row.findViewById(R.id.choice_price);
        if (price == null || price.isEmpty()) {
            priceView.setVisibility(View.GONE);
        } else {
            priceView.setText(price);
        }
        row.findViewById(R.id.choice_divider).setVisibility(showDivider ? View.VISIBLE : View.GONE);
        row.setOnClickListener(x -> onClick.run());
        return row;
    }

    /**
     * Lays out views in equal-width columns (React .r-grid: 1 column, 2 from 640dp, 3 from 960dp).
     * Each view is added with weight 1 and wrap height. The container must be a vertical LinearLayout.
     */
    public static void addGrid(ViewGroup container, List<View> views, int columns, int gapPx) {
        container.removeAllViews();
        for (int i = 0; i < views.size(); i += columns) {
            LinearLayout row = new LinearLayout(container.getContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) {
                rowLp.topMargin = gapPx;
            }
            container.addView(row, rowLp);
            for (int c = 0; c < columns; c++) {
                int index = i + c;
                LinearLayout.LayoutParams cell = new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (c > 0) {
                    cell.setMarginStart(gapPx);
                }
                if (index < views.size()) {
                    row.addView(views.get(index), cell);
                } else {
                    View spacer = new View(container.getContext());
                    row.addView(spacer, cell);
                }
            }
        }
    }

    /** Column count for a grid, from the available width in dp (phone 1, 640dp 2, 960dp 3). */
    public static int gridColumns(Context ctx, int widthPx) {
        float dp = widthPx / ctx.getResources().getDisplayMetrics().density;
        if (dp >= 960f) return 3;
        if (dp >= 640f) return 2;
        return 1;
    }
}
