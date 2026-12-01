package app.gebeta.delivery.screens;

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

import java.util.Collections;
import java.util.List;

import app.gebeta.delivery.R;
import app.gebeta.delivery.data.Catalog;
import app.gebeta.delivery.domain.Cart;
import app.gebeta.delivery.domain.CartItem;
import app.gebeta.delivery.domain.Dish;
import app.gebeta.delivery.domain.Pricing;
import app.gebeta.delivery.domain.Restaurant;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * Restaurant detail. Port of DiscoveryScreens.tsx RestaurantScreen: hero, favourite, venue facts,
 * club perk (fee > 0 only), menu with add buttons and the bag bar.
 */
public class RestaurantScreen extends BaseScreen implements AppStore.Listener {

    private ImageView heroImage;
    private TextView heroFav;
    private TextView venueType;
    private TextView venueName;
    private TextView venueBlurb;
    private TextView venueRating;
    private TextView venueTime;
    private TextView venueFee;
    private View perk;
    private TextView perkText;
    private FrameLayout menuHeadSlot;
    private LinearLayout menuList;
    private View bagBar;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_restaurant, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        heroImage = view.findViewById(R.id.hero_image);
        heroFav = view.findViewById(R.id.hero_fav);
        venueType = view.findViewById(R.id.venue_type);
        venueName = view.findViewById(R.id.venue_name);
        venueBlurb = view.findViewById(R.id.venue_blurb);
        venueRating = view.findViewById(R.id.venue_rating);
        venueTime = view.findViewById(R.id.venue_time);
        venueFee = view.findViewById(R.id.venue_fee);
        perk = view.findViewById(R.id.perk);
        perkText = view.findViewById(R.id.perk_text);
        menuHeadSlot = view.findViewById(R.id.menu_head_slot);
        menuList = view.findViewById(R.id.menu_list);
        bagBar = view.findViewById(R.id.bag_bar);

        view.findViewById(R.id.hero_back).setOnClickListener(x -> DiscoveryGroupSupport.goBack(this));
        bagBar.setVisibility(View.GONE);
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
        Restaurant r = Catalog.findRestaurant(s.getRestaurantId());
        String name = r.getName();

        DiscoveryGroupSupport.bindImage(heroImage, r.getImage());
        heroImage.setContentDescription(name);
        boolean saved = s.getFavoriteRestaurantIds().contains(r.getId());
        DiscoveryGroupSupport.bindFavButton(this, heroFav, saved,
                t("favorites_save", name), t("favorites_remove", name),
                () -> s.toggleFavoriteRestaurant(r.getId()));

        venueType.setText(r.getType());
        venueName.setText(name);
        venueBlurb.setText(r.getBlurb());
        String rating = DiscoveryGroupSupport.GLYPH_STAR + " " + DiscoveryGroupSupport.number(r.getRating());
        if (r.getReviews() != null && !r.getReviews().isEmpty()) {
            rating += " (" + r.getReviews() + ")";
        }
        venueRating.setText(rating);
        venueTime.setText(DiscoveryGroupSupport.GLYPH_CLOCK + " " + r.getMinuteMin() + "–"
                + r.getMinuteMax() + " " + t("common_min"));
        venueFee.setText(DiscoveryGroupSupport.feeText(requireContext(), r.getFee()));

        if (r.getFee() > 0) {
            perk.setVisibility(View.VISIBLE);
            perkText.setText(t("restaurant_clubPerk", DiscoveryGroupSupport.money(Pricing.FREE_DELIVERY_OVER)));
        } else {
            perk.setVisibility(View.GONE);
        }

        menuHeadSlot.removeAllViews();
        menuHeadSlot.addView(DiscoveryGroupSupport.sectionHead(requireContext(), menuHeadSlot,
                t("restaurant_menu"), t("restaurant_madeToOrder", r.getMenu().size())));

        menuList.removeAllViews();
        List<CartItem> cart = s.getCart();
        boolean first = true;
        for (Dish d : r.getMenu()) {
            int inBag = 0;
            for (CartItem i : cart) {
                if (d.getId().equals(i.getDishId())) {
                    inBag += i.getQty();
                }
            }
            View item = buildMenuItem(d, inBag);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (!first) {
                lp.topMargin = Math.round(12 * requireContext().getResources().getDisplayMetrics().density);
            }
            first = false;
            menuList.addView(item, lp);
        }

        DiscoveryGroupSupport.bindBagBar(this, bagBar);
    }

    private View buildMenuItem(Dish d, int inBag) {
        View v = LayoutInflater.from(requireContext()).inflate(R.layout.item_discovery_menu_item, menuList, false);
        TextView tag = v.findViewById(R.id.menu_tag);
        if (d.getTag() == null || d.getTag().isEmpty()) {
            tag.setVisibility(View.GONE);
        } else {
            tag.setVisibility(View.VISIBLE);
            tag.setText(d.getTag());
        }
        ((TextView) v.findViewById(R.id.menu_name)).setText(d.getName());
        ((TextView) v.findViewById(R.id.menu_desc)).setText(d.getDesc());
        ((TextView) v.findViewById(R.id.menu_price)).setText(DiscoveryGroupSupport.money(d.getPrice()));
        DiscoveryGroupSupport.bindImage((ImageView) v.findViewById(R.id.menu_image),
                DiscoveryGroupSupport.dishThumb(d));

        TextView add = v.findViewById(R.id.menu_quick_add);
        add.setContentDescription(t("menu_addItem", d.getName()));
        if (inBag > 0) {
            add.setText(String.valueOf(inBag));
            add.setTextColor(ContextCompat.getColor(requireContext(), R.color.gebeta_tomato_ink));
        } else {
            add.setText(DiscoveryGroupSupport.GLYPH_PLUS);
            add.setTextColor(ContextCompat.getColor(requireContext(), R.color.gebeta_ink));
        }

        boolean requiresChoice = d.getOption().getChoices().size() > 1;
        v.findViewById(R.id.menu_main).setOnClickListener(x -> DiscoveryGroupSupport.openDish(this, d.getId(), null));
        add.setOnClickListener(x -> {
            if (requiresChoice) {
                DiscoveryGroupSupport.openDish(this, d.getId(), null);
            } else {
                quickAdd(d);
            }
        });
        return v;
    }

    /** Port of quickAdd: first choice, no extras, through tryAddToCart. */
    private void quickAdd(Dish d) {
        AppStore s = store();
        CartItem item = Cart.lineItem(d, 1, d.getOption().getChoices().get(0),
                Collections.<String>emptyList(), "");
        s.tryAddToCart(item, s::announceAddedToBag);
        DiscoveryGroupSupport.showPendingBagDialog(this);
    }
}
