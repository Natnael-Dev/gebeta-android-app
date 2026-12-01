package app.gebeta.delivery.screens;

import android.content.Context;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import app.gebeta.delivery.R;
import app.gebeta.delivery.data.Catalog;
import app.gebeta.delivery.domain.Dish;
import app.gebeta.delivery.domain.Filters;
import app.gebeta.delivery.domain.Restaurant;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * Explore tab. Port of DiscoveryScreens.tsx Explore: title, search, Filters chip, cuisine chips,
 * dish matches, restaurant results and the empty state with reset.
 */
public class ExploreScreen extends BaseScreen implements AppStore.Listener {

    private String query = "";

    private EditText search;
    private TextView clear;
    private LinearLayout chips;
    private FrameLayout dishSlot;
    private FrameLayout resultsHead;
    private LinearLayout results;
    private FrameLayout emptySlot;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_explore, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ((TextView) view.findViewById(R.id.explore_title)).setText(t("explore_title"));
        search = view.findViewById(R.id.explore_search_input);
        clear = view.findViewById(R.id.explore_clear);
        chips = view.findViewById(R.id.explore_chips);
        dishSlot = view.findViewById(R.id.explore_dish_slot);
        resultsHead = view.findViewById(R.id.explore_results_head);
        results = view.findViewById(R.id.explore_results);
        emptySlot = view.findViewById(R.id.explore_empty);

        search.addTextChangedListener(new DiscoveryGroupSupport.SimpleTextWatcher() {
            @Override
            public void onChanged(CharSequence s) {
                query = s.toString();
                clear.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
                render();
            }
        });
        clear.setOnClickListener(x -> search.setText(""));

        if (store().isExploreFocus()) {
            search.post(() -> {
                search.requestFocus();
                InputMethodManager imm = (InputMethodManager) requireContext()
                        .getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.showSoftInput(search, InputMethodManager.SHOW_IMPLICIT);
                }
            });
        }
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
        if (isAdded() && getView() != null) {
            render();
        }
    }

    private void render() {
        Context ctx = requireContext();
        AppStore s = store();
        Filters f = s.getFilters();
        String cuisine = s.getExploreCuisine();

        // Chips: Filters (with active count) then cuisines.
        chips.removeAllViews();
        int activeFilters = (DiscoveryGroupSupport.SORT_RECOMMENDED.equals(f.sort) ? 0 : 1)
                + (f.price != 0 ? 1 : 0) + (f.free ? 1 : 0);
        String filtersLabel = DiscoveryGroupSupport.GLYPH_FILTER + "  " + t("explore_filters")
                + (activeFilters > 0 ? "  " + activeFilters : "");
        chips.addView(chip(ctx, filtersLabel, activeFilters > 0,
                () -> FiltersSheet.showWithQuery(getParentFragmentManager(), query)));
        for (String c : Catalog.CUISINES) {
            chips.addView(chip(ctx, DiscoveryGroupSupport.cuisineLabel(ctx, c), c.equals(cuisine),
                    () -> s.setExploreCuisine(c)));
        }

        // Dish matches (only while a query is typed).
        dishSlot.removeAllViews();
        List<Dish> hits = DiscoveryGroupSupport.dishHits(query);
        if (!hits.isEmpty()) {
            LinearLayout block = new LinearLayout(ctx);
            block.setOrientation(LinearLayout.VERTICAL);
            block.addView(DiscoveryGroupSupport.sectionHead(ctx, block, t("explore_dishes"),
                    DiscoveryGroupSupport.countText(ctx, "explore_match", "explore_matches", hits.size())));
            LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_card);
            card.setClipToOutline(true);
            for (Dish d : hits) {
                View row = LayoutInflater.from(ctx).inflate(R.layout.item_discovery_dish_row, card, false);
                DiscoveryGroupSupport.bindImage((ImageView) row.findViewById(R.id.dish_image),
                        DiscoveryGroupSupport.dishThumb(d));
                ((TextView) row.findViewById(R.id.dish_name)).setText(d.getName());
                ((TextView) row.findViewById(R.id.dish_restaurant)).setText(
                        Catalog.findRestaurant(d.getRestaurantId()).getName());
                ((TextView) row.findViewById(R.id.dish_price)).setText(DiscoveryGroupSupport.money(d.getPrice()));
                row.setOnClickListener(x -> DiscoveryGroupSupport.openDish(this, d.getId(), null));
                card.addView(row);
            }
            block.addView(card);
            dishSlot.addView(block);
        }

        // Results heading: kitchens while typing, else All -> Top picks or the cuisine name.
        List<Restaurant> list = s.filterRestaurants(query);
        String title;
        if (!query.isEmpty()) {
            title = t("explore_kitchens");
        } else if (DiscoveryGroupSupport.CUISINE_ALL.equals(cuisine)) {
            title = t("explore_topPicks");
        } else {
            title = DiscoveryGroupSupport.cuisineLabel(ctx, cuisine);
        }
        String detail = DiscoveryGroupSupport.countText(ctx, "explore_place", "explore_places", list.size());
        if (!DiscoveryGroupSupport.SORT_RECOMMENDED.equals(f.sort)) {
            detail += " · " + DiscoveryGroupSupport.sortLabel(ctx, f.sort);
        }
        resultsHead.removeAllViews();
        resultsHead.addView(DiscoveryGroupSupport.sectionHead(ctx, resultsHead, title, detail));

        emptySlot.removeAllViews();
        if (list.isEmpty()) {
            results.removeAllViews();
            emptySlot.addView(DiscoveryGroupSupport.emptyState(ctx, emptySlot, DiscoveryGroupSupport.GLYPH_SEARCH,
                    t("explore_emptyTitle"), t("explore_emptyText"), t("explore_resetFilters"), () -> {
                        search.setText("");
                        s.setExploreCuisine(DiscoveryGroupSupport.CUISINE_ALL);
                        s.setFilters(new Filters(DiscoveryGroupSupport.SORT_RECOMMENDED, 0, false));
                    }));
            return;
        }

        List<View> cards = new ArrayList<>();
        for (Restaurant r : list) {
            cards.add(DiscoveryGroupSupport.restaurantCard(this, null, r, false));
        }
        DisplayMetrics metrics = ctx.getResources().getDisplayMetrics();
        int columns = DiscoveryGroupSupport.gridColumns(ctx, metrics.widthPixels);
        int gap = Math.round(20 * metrics.density);
        DiscoveryGroupSupport.addGrid(results, cards, columns, gap);
    }

    /** Filter-style chip. Selected chips use the ink fill, as in .chip.on. */
    private View chip(Context ctx, String label, boolean on, Runnable onClick) {
        TextView t = new TextView(ctx, null, 0, R.style.DiscoveryGroup_Chip);
        t.setText(label);
        t.setSelected(on);
        t.setTextColor(ctx.getColor(on ? R.color.gebeta_paper : R.color.gebeta_ink));
        t.setClickable(true);
        t.setFocusable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(Math.round(8 * ctx.getResources().getDisplayMetrics().density));
        t.setLayoutParams(lp);
        t.setOnClickListener(x -> onClick.run());
        return t;
    }

}
