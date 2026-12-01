package app.gebeta.delivery.screens;

import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

import app.gebeta.delivery.R;
import app.gebeta.delivery.data.Catalog;
import app.gebeta.delivery.domain.Dish;
import app.gebeta.delivery.domain.Restaurant;
import app.gebeta.delivery.nav.Navigator;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * Saved tab (tab id favorites). Port of AccountScreens.tsx Favorites: kitchens and dishes segments,
 * favourite toggles (the store shows the saved/removed toast), and the empty states with a link to
 * Explore.
 */
public class FavoritesScreen extends BaseScreen implements AppStore.Listener {

    private boolean dishesSegment;

    private TextView segKitchens;
    private TextView segDishes;
    private LinearLayout restaurants;
    private LinearLayout dishes;
    private FrameLayout empty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_favorites, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ((TextView) view.findViewById(R.id.fav_title)).setText(t("favorites_title"));
        segKitchens = view.findViewById(R.id.fav_seg_kitchens);
        segDishes = view.findViewById(R.id.fav_seg_dishes);
        restaurants = view.findViewById(R.id.fav_restaurants);
        dishes = view.findViewById(R.id.fav_dishes);
        empty = view.findViewById(R.id.fav_empty);

        segKitchens.setOnClickListener(x -> {
            dishesSegment = false;
            render();
        });
        segDishes.setOnClickListener(x -> {
            dishesSegment = true;
            render();
        });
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
        AppStore s = store();
        List<String> favRestaurantIds = s.getFavoriteRestaurantIds();
        List<String> favDishIds = s.getFavoriteDishIds();

        List<Restaurant> saved = new ArrayList<>();
        for (Restaurant r : Catalog.RESTAURANTS) {
            if (favRestaurantIds.contains(r.getId())) {
                saved.add(r);
            }
        }
        List<Dish> savedDishes = new ArrayList<>();
        for (Dish d : Catalog.ALL_DISHES) {
            if (favDishIds.contains(d.getId())) {
                savedDishes.add(d);
            }
        }

        segKitchens.setText(t("favorites_kitchens") + " · " + saved.size());
        segDishes.setText(t("favorites_dishes") + " · " + savedDishes.size());
        segKitchens.setSelected(!dishesSegment);
        segDishes.setSelected(dishesSegment);
        segKitchens.setTextColor(ContextCompat.getColor(requireContext(),
                dishesSegment ? R.color.gebeta_muted : R.color.gebeta_ink));
        segDishes.setTextColor(ContextCompat.getColor(requireContext(),
                dishesSegment ? R.color.gebeta_ink : R.color.gebeta_muted));

        restaurants.removeAllViews();
        dishes.removeAllViews();
        empty.removeAllViews();

        if (!dishesSegment) {
            restaurants.setVisibility(View.VISIBLE);
            dishes.setVisibility(View.GONE);
            if (saved.isEmpty()) {
                empty.addView(DiscoveryGroupSupport.emptyState(requireContext(), empty, DiscoveryGroupSupport.GLYPH_HEART_OFF,
                        t("favorites_noKitchensTitle"), t("favorites_noKitchensText"),
                        t("cart_exploreKitchens"), this::openExplore));
                return;
            }
            List<View> cards = new ArrayList<>();
            for (Restaurant r : saved) {
                cards.add(DiscoveryGroupSupport.restaurantCard(this, null, r, false));
            }
            int gap = Math.round(20 * requireContext().getResources().getDisplayMetrics().density);
            int columns = DiscoveryGroupSupport.gridColumns(requireContext(),
                    requireContext().getResources().getDisplayMetrics().widthPixels);
            DiscoveryGroupSupport.addGrid(restaurants, cards, columns, gap);
            return;
        }

        dishes.setVisibility(View.VISIBLE);
        restaurants.setVisibility(View.GONE);
        if (savedDishes.isEmpty()) {
            empty.addView(DiscoveryGroupSupport.emptyState(requireContext(), empty, DiscoveryGroupSupport.GLYPH_HEART_OFF,
                    t("favorites_noDishesTitle"), t("favorites_noDishesText"),
                    t("favorites_exploreDishes"), this::openExplore));
            return;
        }
        List<View> tiles = new ArrayList<>();
        for (Dish d : savedDishes) {
            tiles.add(buildDishTile(d));
        }
        int gap = Math.round(12 * requireContext().getResources().getDisplayMetrics().density);
        DiscoveryGroupSupport.addGrid(dishes, tiles, 2, gap);
    }

    private View buildDishTile(Dish d) {
        View v = LayoutInflater.from(requireContext()).inflate(R.layout.item_discovery_dish_tile, dishes, false);
        DiscoveryGroupSupport.bindImage((ImageView) v.findViewById(R.id.tile_image),
                DiscoveryGroupSupport.dishThumb(d));
        ((TextView) v.findViewById(R.id.tile_name)).setText(d.getName());
        String restaurantName = Catalog.findRestaurant(d.getRestaurantId()).getName();
        ((TextView) v.findViewById(R.id.tile_meta)).setText(
                restaurantName + " · " + DiscoveryGroupSupport.money(d.getPrice()));
        v.findViewById(R.id.tile_body).setOnClickListener(x -> DiscoveryGroupSupport.openDish(this, d.getId(), null));
        TextView fav = v.findViewById(R.id.tile_fav);
        DiscoveryGroupSupport.bindFavButton(this, fav, true,
                t("favorites_save", d.getName()), t("favorites_remove", d.getName()),
                () -> store().toggleFavoriteDish(d.getId()));
        // Filled React heart (ICON_PATHS.heart.fill) in tomato, 22dp, instead of the text glyph.
        Drawable heart = ContextCompat.getDrawable(requireContext(), R.drawable.ic_acc_heart_fill).mutate();
        heart.setTint(ContextCompat.getColor(requireContext(), R.color.gebeta_tomato));
        int px = Math.round(22 * requireContext().getResources().getDisplayMetrics().density);
        heart.setBounds(0, 0, px, px);
        fav.setText("");
        fav.setIncludeFontPadding(false);
        fav.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, 1f);
        fav.setCompoundDrawablesRelative(null, heart, null, null);
        return v;
    }

    /** Port of a.openExplore(): Explore tab with All cuisine and no focus. */
    private void openExplore() {
        store().openExplore(null, false);
        Navigator nav = DiscoveryGroupSupport.nav(this);
        nav.switchTab(Screen.EXPLORE);
    }
}
