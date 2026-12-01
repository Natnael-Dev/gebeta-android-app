package app.gebeta.delivery.screens;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

import app.gebeta.delivery.R;
import app.gebeta.delivery.data.Catalog;
import app.gebeta.delivery.domain.Cart;
import app.gebeta.delivery.domain.CartItem;
import app.gebeta.delivery.domain.Dish;
import app.gebeta.delivery.domain.Extra;
import app.gebeta.delivery.domain.Restaurant;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * Dish detail and add to bag / update item. Port of DiscoveryScreens.tsx Food: hero, favourite,
 * bag button with count, required choice, optional extras, kitchen note, quantity stepper and the
 * add/update button. The cross-restaurant guard uses the store dialog (dialog.newBag*).
 */
public class FoodScreen extends BaseScreen implements AppStore.Listener {

    private static final String STATE_CHOICE = "food.choice";
    private static final String STATE_EXTRAS = "food.extras";
    private static final String STATE_QTY = "food.qty";
    private static final String STATE_NOTE = "food.note";

    private Dish dish;
    private Restaurant restaurant;
    private CartItem editing;
    private String choice;
    private final List<String> extras = new ArrayList<>();
    private int qty = 1;
    private String note = "";
    private boolean submitting;

    private ImageView foodImage;
    private TextView foodFav;
    private FrameLayout foodBag;
    private TextView foodBagBadge;
    private TextView foodRestaurant;
    private TextView foodName;
    private TextView foodDesc;
    private TextView foodPrice;
    private TextView foodCal;
    private TextView foodTag;
    private TextView choiceTitle;
    private TextView choiceRequired;
    private LinearLayout choiceOptions;
    private View extrasCard;
    private TextView extrasTitle;
    private TextView extrasSubtitle;
    private LinearLayout extrasOptions;
    private EditText noteField;
    private TextView qtyValue;
    private Button submitButton;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_food, container, false);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppStore s = store();
        dish = Catalog.findDish(s.getDishId());
        restaurant = Catalog.findRestaurant(dish.getRestaurantId());
        String editKey = s.getEditingKey();
        if (editKey != null) {
            for (CartItem i : s.getCart()) {
                if (editKey.equals(i.getKey())) {
                    editing = i;
                    break;
                }
            }
        }
        if (savedInstanceState != null) {
            choice = savedInstanceState.getString(STATE_CHOICE, dish.getOption().getChoices().get(0));
            List<String> saved = savedInstanceState.getStringArrayList(STATE_EXTRAS);
            if (saved != null) {
                extras.addAll(saved);
            }
            qty = savedInstanceState.getInt(STATE_QTY, 1);
            note = savedInstanceState.getString(STATE_NOTE, "");
        } else {
            choice = editing != null ? editing.getChoice() : dish.getOption().getChoices().get(0);
            if (editing != null && editing.getExtras() != null) {
                extras.addAll(editing.getExtras());
            }
            qty = editing != null ? editing.getQty() : 1;
            note = editing != null && editing.getNote() != null ? editing.getNote() : "";
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_CHOICE, choice);
        outState.putStringArrayList(STATE_EXTRAS, new ArrayList<>(extras));
        outState.putInt(STATE_QTY, qty);
        outState.putString(STATE_NOTE, note);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        foodImage = view.findViewById(R.id.food_image);
        foodFav = view.findViewById(R.id.food_fav);
        foodBag = view.findViewById(R.id.food_bag);
        foodBagBadge = view.findViewById(R.id.food_bag_badge);
        foodRestaurant = view.findViewById(R.id.food_restaurant);
        foodName = view.findViewById(R.id.food_name);
        foodDesc = view.findViewById(R.id.food_desc);
        foodPrice = view.findViewById(R.id.food_price);
        foodCal = view.findViewById(R.id.food_cal);
        foodTag = view.findViewById(R.id.food_tag);
        choiceTitle = view.findViewById(R.id.food_choice_title);
        choiceRequired = view.findViewById(R.id.food_choice_required);
        choiceOptions = view.findViewById(R.id.food_choice_options);
        extrasCard = view.findViewById(R.id.food_extras_card);
        extrasTitle = view.findViewById(R.id.food_extras_title);
        extrasSubtitle = view.findViewById(R.id.food_extras_subtitle);
        extrasOptions = view.findViewById(R.id.food_extras_options);
        noteField = view.findViewById(R.id.food_note);
        qtyValue = view.findViewById(R.id.qty_value);
        submitButton = view.findViewById(R.id.food_submit);

        view.findViewById(R.id.food_back).setOnClickListener(x -> DiscoveryGroupSupport.goBack(this));
        foodBag.setOnClickListener(x -> DiscoveryGroupSupport.nav(this).go(Screen.CART));
        foodRestaurant.setOnClickListener(x -> DiscoveryGroupSupport.openRestaurant(this, restaurant.getId()));
        view.findViewById(R.id.qty_minus).setOnClickListener(x -> {
            qty = Math.max(1, qty - 1);
            render();
        });
        view.findViewById(R.id.qty_plus).setOnClickListener(x -> {
            qty = qty + 1;
            render();
        });
        submitButton.setOnClickListener(x -> submit());

        ((TextView) view.findViewById(R.id.food_note_label)).setText(t("dish_kitchenNote"));
        noteField.setHint(t("dish_notePlaceholder"));
        noteField.setText(note);
        noteField.addTextChangedListener(new DiscoveryGroupSupport.SimpleTextWatcher() {
            @Override
            public void onChanged(CharSequence text) {
                note = text.toString();
            }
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
        String name = dish.getName();

        DiscoveryGroupSupport.bindImage(foodImage, dish.getImage());
        foodImage.setContentDescription(name);
        boolean saved = s.getFavoriteDishIds().contains(dish.getId());
        DiscoveryGroupSupport.bindFavButton(this, foodFav, saved,
                t("favorites_save", name), t("favorites_remove", name),
                () -> s.toggleFavoriteDish(dish.getId()));

        int cartCount = s.getCartCount();
        if (cartCount > 0) {
            foodBagBadge.setVisibility(View.VISIBLE);
            foodBagBadge.setText(String.valueOf(cartCount));
        } else {
            foodBagBadge.setVisibility(View.GONE);
        }
        foodBag.setContentDescription(t("nav_bag") + ", "
                + t(cartCount == 1 ? "order_item" : "order_items", cartCount));

        foodRestaurant.setText(restaurant.getName() + " ›");
        foodName.setText(name);
        foodDesc.setText(dish.getDesc());
        foodPrice.setText(DiscoveryGroupSupport.money(dish.getPrice()));
        foodCal.setText(t("menu_cal", dish.getCal()));
        if (dish.getTag() != null && !dish.getTag().isEmpty()) {
            foodTag.setVisibility(View.VISIBLE);
            foodTag.setText(dish.getTag());
        } else {
            foodTag.setVisibility(View.GONE);
        }

        renderChoice();
        renderExtras();

        qtyValue.setText(String.valueOf(qty));
        double unit = dish.getPrice();
        for (Extra e : dish.getExtras()) {
            if (extras.contains(e.getName())) {
                unit += e.getPrice();
            }
        }
        String label = t(editing != null ? "dish_updateItem" : "dish_addToBag");
        submitButton.setText(label + "  ·  " + DiscoveryGroupSupport.money(unit * qty));
    }

    /** Required choice card (React: Choice with required tag). */
    private void renderChoice() {
        choiceTitle.setText(dish.getOption().getTitle());
        choiceRequired.setVisibility(View.VISIBLE);
        choiceRequired.setText(t("common_required"));
        choiceOptions.removeAllViews();
        List<String> options = dish.getOption().getChoices();
        for (int i = 0; i < options.size(); i++) {
            String option = options.get(i);
            View row = DiscoveryGroupSupport.choiceRow(requireContext(), choiceOptions, option, null,
                    option.equals(choice), false, i > 0, () -> {
                        choice = option;
                        render();
                    });
            choiceOptions.addView(row);
        }
    }

    /** Optional extras card, hidden when the dish has none (React: d.extras.length > 0). */
    private void renderExtras() {
        List<Extra> list = dish.getExtras();
        if (list == null || list.isEmpty()) {
            extrasCard.setVisibility(View.GONE);
            return;
        }
        extrasCard.setVisibility(View.VISIBLE);
        extrasTitle.setText(t("dish_makeItYours"));
        extrasSubtitle.setText(t("dish_chooseAny"));
        extrasOptions.removeAllViews();
        for (int i = 0; i < list.size(); i++) {
            Extra e = list.get(i);
            String extraName = e.getName();
            View row = DiscoveryGroupSupport.choiceRow(requireContext(), extrasOptions, extraName,
                    "+" + DiscoveryGroupSupport.money(e.getPrice()), extras.contains(extraName), true, i > 0, () -> {
                        if (extras.contains(extraName)) {
                            extras.remove(extraName);
                        } else {
                            extras.add(extraName);
                        }
                        render();
                    });
            extrasOptions.addView(row);
        }
    }

    /** Port of submit(): update when editing, otherwise add with the cross-restaurant guard. */
    private void submit() {
        if (submitting) {
            return;
        }
        AppStore s = store();
        CartItem item = Cart.lineItem(dish, qty, choice, new ArrayList<>(extras), note.trim());

        if (editing != null) {
            submitting = true;
            s.replaceCartItem(editing.getKey(), item);
            Snackbar.make(requireActivity().findViewById(android.R.id.content),
                    t("toast_bagUpdated"), Snackbar.LENGTH_SHORT).show();
            DiscoveryGroupSupport.goBack(this);
            return;
        }

        submitting = true;
        s.tryAddToCart(item, () -> {
            s.announceAddedToBag();
            DiscoveryGroupSupport.goBack(this);
        });
        if (s.getDialog() != null) {
            // The bag holds another restaurant: the store asked for confirmation. Allow another try if cancelled.
            submitting = false;
            DiscoveryGroupSupport.showPendingBagDialog(this);
        }
    }
}
