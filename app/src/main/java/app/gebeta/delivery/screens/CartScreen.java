package app.gebeta.delivery.screens;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.Cart;
import app.gebeta.delivery.domain.CartItem;
import app.gebeta.delivery.domain.CartTotals;
import app.gebeta.delivery.domain.Dish;
import app.gebeta.delivery.domain.Restaurant;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

import static app.gebeta.delivery.screens.OrderingGroupSupport.addRow;
import static app.gebeta.delivery.screens.OrderingGroupSupport.bindCosts;
import static app.gebeta.delivery.screens.OrderingGroupSupport.bindEmpty;
import static app.gebeta.delivery.screens.OrderingGroupSupport.bindTopbar;
import static app.gebeta.delivery.screens.OrderingGroupSupport.cartImage;
import static app.gebeta.delivery.screens.OrderingGroupSupport.circle;
import static app.gebeta.delivery.screens.OrderingGroupSupport.color;
import static app.gebeta.delivery.screens.OrderingGroupSupport.confirm;
import static app.gebeta.delivery.screens.OrderingGroupSupport.itemsText;
import static app.gebeta.delivery.screens.OrderingGroupSupport.lp;
import static app.gebeta.delivery.screens.OrderingGroupSupport.lpMargin;
import static app.gebeta.delivery.screens.OrderingGroupSupport.minutesWindow;
import static app.gebeta.delivery.screens.OrderingGroupSupport.notice;
import static app.gebeta.delivery.screens.OrderingGroupSupport.openExplore;
import static app.gebeta.delivery.screens.OrderingGroupSupport.photo;
import static app.gebeta.delivery.screens.OrderingGroupSupport.row;
import static app.gebeta.delivery.screens.OrderingGroupSupport.setPhoto;
import static app.gebeta.delivery.screens.OrderingGroupSupport.splitButton;
import static app.gebeta.delivery.screens.OrderingGroupSupport.text;

/** React CartScreen (OrderingScreens.tsx Cart). */
public class CartScreen extends BaseScreen implements AppStore.Listener {

    private View topbarAction;
    private View main;
    private View sticky;
    private View empty;
    private LinearLayout fromRow;
    private TextView fromMono;
    private TextView fromName;
    private TextView fromMeta;
    private LinearLayout items;
    private TextView pairingsTitle;
    private View pairingsScroll;
    private LinearLayout pairingsRow;
    private LinearLayout extras;
    private LinearLayout costs;
    private TextView stickyNote;
    private LinearLayout stickyAction;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_cart, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bindTopbar(view, t("cart.title"), v -> OrderingGroupSupport.back(store(), nav()),
                t("common.clear"), v -> clearBag());
        topbarAction = view.findViewById(R.id.topbar_action);
        // React Clear is a tomato text-btn; the header title only fades in once the page scrolls.
        ((TextView) topbarAction).setTextColor(color(requireContext(), R.color.gebeta_tomato_ink));
        TextView topbarTitle = view.findViewById(R.id.topbar_title);
        topbarTitle.setAlpha(0f);
        ScrollView scroll = view.findViewById(R.id.cart_scroll);
        scroll.setOnScrollChangeListener((v, sx, sy, osx, osy) -> topbarTitle.setAlpha(sy > 0 ? 1f : 0f));
        main = view.findViewById(R.id.cart_main);
        sticky = view.findViewById(R.id.cart_sticky);
        empty = view.findViewById(R.id.cart_empty);
        fromRow = view.findViewById(R.id.cart_from);
        fromMono = view.findViewById(R.id.cart_from_mono);
        fromName = view.findViewById(R.id.cart_from_name);
        fromMeta = view.findViewById(R.id.cart_from_meta);
        items = view.findViewById(R.id.cart_items);
        pairingsTitle = view.findViewById(R.id.cart_pairings_title);
        pairingsScroll = view.findViewById(R.id.cart_pairings_scroll);
        pairingsRow = view.findViewById(R.id.cart_pairings_row);
        extras = view.findViewById(R.id.cart_extras);
        costs = view.findViewById(R.id.cart_costs);
        stickyNote = view.findViewById(R.id.cart_sticky_note);
        stickyAction = view.findViewById(R.id.cart_sticky_action);
        pairingsTitle.setText(t("cart.pairings"));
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
        render();
    }

    private void render() {
        if (!isAdded() || getView() == null) return;
        Context c = requireContext();
        AppStore s = store();
        List<CartItem> cart = s.getCart();
        boolean has = !cart.isEmpty();

        main.setVisibility(has ? View.VISIBLE : View.GONE);
        sticky.setVisibility(has ? View.VISIBLE : View.GONE);
        topbarAction.setVisibility(has ? View.VISIBLE : View.INVISIBLE);
        if (!has) {
            bindEmpty(empty, "▣", t("cart.emptyTitle"), t("cart.emptyText"), t("cart.exploreKitchens"),
                    v -> openExplore(store(), nav()));
            empty.setVisibility(View.VISIBLE);
            return;
        }
        empty.setVisibility(View.GONE);

        Restaurant r = s.getCartRestaurant();
        if (r != null) {
            fromRow.setVisibility(View.VISIBLE);
            fromMono.setText(r.getInitial());
            fromName.setText(r.getName());
            fromMeta.setText(minutesWindow(c, r) + " · " + itemsText(c, s.getCartCount()));
            fromRow.setOnClickListener(v -> {
                store().openRestaurant(r.getId());
                nav().go(Screen.RESTAURANT);
            });
        } else {
            fromRow.setVisibility(View.GONE);
        }

        items.removeAllViews();
        for (CartItem i : cart) {
            addRow(c, items, cartLine(c, i));
        }

        pairingsRow.removeAllViews();
        List<Dish> pairings = new ArrayList<>();
        if (r != null) {
            for (Dish d : r.getMenu()) {
                if (pairings.size() >= 3) break;
                if (!inCart(cart, d.getId())) pairings.add(d);
            }
        }
        boolean showPairings = !pairings.isEmpty();
        pairingsTitle.setVisibility(showPairings ? View.VISIBLE : View.GONE);
        pairingsScroll.setVisibility(showPairings ? View.VISIBLE : View.GONE);
        for (Dish d : pairings) {
            pairingsRow.addView(pairingCard(c, d));
        }

        extras.removeAllViews();
        String note = s.getDeliveryNote();
        addRow(c, extras, row(c, "✎", R.color.gebeta_butter, t("cart.deliveryInstructions"),
                note != null && !note.isEmpty() ? note : t("cart.addCourierNote"), null,
                v -> InstructionsSheet.show(getParentFragmentManager())));
        String promo = s.getPromo();
        boolean hasPromo = promo != null && !promo.isEmpty();
        CartTotals totals = s.getTotals();
        addRow(c, extras, row(c, "%", R.color.gebeta_tomato,
                hasPromo ? t("cart.promoApplied", promo) : t("cart.addPromo"),
                hasPromo ? t("cart.youSave", BaseScreen.money(totals.discount)) : t("cart.tryPromo"), null,
                v -> PromoSheet.show(getParentFragmentManager())));

        bindCosts(c, costs, totals, s.getDeliveryOption(), promo);

        String address = s.getAddresses().isEmpty() ? "" : s.getAddress().line1;
        stickyNote.setText(address + (r != null ? " · " + minutesWindow(c, r) : ""));
        stickyAction.removeAllViews();
        // React sticky .btn: 56dp tall, 15px semibold label.
        LinearLayout checkout = splitButton(c, t("cart.checkout"), BaseScreen.money(totals.total),
                R.drawable.bg_button_tomato, v -> nav().go(Screen.ADDRESSES));
        checkout.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, BaseScreen.dp(c, 56)));
        ((TextView) checkout.getChildAt(0)).setTextSize(15);
        stickyAction.addView(checkout);
    }

    private View cartLine(Context c, CartItem i) {
        LinearLayout r = new LinearLayout(c);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setPadding(BaseScreen.dp(c, 14), BaseScreen.dp(c, 14), BaseScreen.dp(c, 14), BaseScreen.dp(c, 14));
        r.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ImageView img = photo(c, BaseScreen.dp(c, 64), BaseScreen.dp(c, 64), 16);
        setPhoto(img, cartImage(i));
        r.addView(img);

        LinearLayout copy = new LinearLayout(c);
        copy.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams copyLp = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT);
        copyLp.weight = 1;
        copyLp.setMargins(BaseScreen.dp(c, 12), 0, BaseScreen.dp(c, 8), 0);
        copy.setLayoutParams(copyLp);
        copy.addView(text(c, i.getName(), 14.5f, R.color.gebeta_ink, R.font.space_grotesk_semibold));
        copy.addView(text(c, i.getSummary(), 12, R.color.gebeta_muted, R.font.space_grotesk_regular));
        TextView edit = text(c, t("common.edit"), 12.5f, R.color.gebeta_cobalt, R.font.space_grotesk_semibold);
        edit.setMinHeight(BaseScreen.dp(c, 44));
        edit.setGravity(Gravity.CENTER_VERTICAL);
        edit.setClickable(true);
        edit.setFocusable(true);
        edit.setOnClickListener(v -> {
            store().openDish(i.getDishId(), i.getKey());
            nav().go(Screen.FOOD);
        });
        copy.addView(edit);
        r.addView(copy);

        LinearLayout end = new LinearLayout(c);
        end.setOrientation(LinearLayout.VERTICAL);
        end.setGravity(Gravity.END);
        end.addView(text(c, BaseScreen.money(i.getUnit() * i.getQty()), 14.5f, R.color.gebeta_ink,
                R.font.space_grotesk_semibold));
        end.addView(stepper(c, i));
        r.addView(end);
        return r;
    }

    /** React Stepper (small): minus or trash at quantity 1, count, plus. 0 removes the line. */
    private View stepper(Context c, CartItem i) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setBackground(OrderingGroupSupport.shape(c, color(c, R.color.gebeta_cream), 999,
                0x2415140F, 1));
        box.setLayoutParams(lpMargin(c, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                0, 8, 0, 0));

        TextView minus = stepButton(c, i.getQty() <= 1 ? "×" : "−");
        minus.setOnClickListener(v -> store().setQty(i.getKey(), i.getQty() - 1));
        TextView count = text(c, String.valueOf(i.getQty()), 13, R.color.gebeta_ink,
                R.font.space_grotesk_bold);
        count.setGravity(Gravity.CENTER);
        count.setMinWidth(BaseScreen.dp(c, 22));
        TextView plus = stepButton(c, "+");
        plus.setOnClickListener(v -> store().setQty(i.getKey(), i.getQty() + 1));

        box.addView(minus);
        box.addView(count);
        box.addView(plus);
        return box;
    }

    private TextView stepButton(Context c, String glyph) {
        TextView b = text(c, glyph, 16, R.color.gebeta_ink, R.font.space_grotesk_bold);
        b.setGravity(Gravity.CENTER);
        b.setMinWidth(BaseScreen.dp(c, 44));
        b.setMinHeight(BaseScreen.dp(c, 44));
        b.setClickable(true);
        b.setFocusable(true);
        return b;
    }

    private View pairingCard(Context c, Dish d) {
        FrameLayout f = new FrameLayout(c);
        f.setLayoutParams(lpMargin(c, BaseScreen.dp(c, 140), ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 12, 0));

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        ImageView img = photo(c, BaseScreen.dp(c, 140), BaseScreen.dp(c, 108), 18);
        setPhoto(img, d.getThumb() != null ? d.getThumb() : d.getImage());
        col.addView(img);
        TextView name = text(c, d.getName(), 13, R.color.gebeta_ink, R.font.space_grotesk_semibold);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setLayoutParams(lpMargin(c, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                0, 8, 0, 0));
        col.addView(name);
        col.addView(text(c, BaseScreen.money(d.getPrice()), 12, R.color.gebeta_muted, R.font.space_grotesk_regular));
        f.addView(col, new FrameLayout.LayoutParams(BaseScreen.dp(c, 140), ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView plus = text(c, "+", 16, R.color.gebeta_ink, R.font.space_grotesk_bold);
        plus.setGravity(Gravity.CENTER);
        plus.setBackground(circle(c, color(c, R.color.gebeta_paper), 0, 0));
        FrameLayout.LayoutParams pl = new FrameLayout.LayoutParams(BaseScreen.dp(c, 32), BaseScreen.dp(c, 32),
                Gravity.TOP | Gravity.END);
        pl.setMargins(0, BaseScreen.dp(c, 70), BaseScreen.dp(c, 8), 0);
        f.addView(plus, pl);

        f.setClickable(true);
        f.setFocusable(true);
        f.setOnClickListener(v -> addPairing(d));
        return f;
    }

    /** Port of the pairing tap: tryAddToCart, then the added toast (fly animation skipped). */
    private void addPairing(Dish d) {
        List<String> choices = d.getOption() == null ? null : d.getOption().getChoices();
        String choice = choices == null || choices.isEmpty() ? "" : choices.get(0);
        CartItem line = Cart.lineItem(d, 1, choice, Collections.<String>emptyList(), "");
        store().tryAddToCart(line, () -> store().announceAddedToBag());
    }

    private static boolean inCart(List<CartItem> cart, String dishId) {
        for (CartItem i : cart) {
            if (dishId.equals(i.getDishId())) return true;
        }
        return false;
    }

    private void clearBag() {
        confirm(requireContext(), "cart.clearTitle", "cart.clearMessage", null, "cart.clearConfirm", () -> {
            store().clearCart();
            notice(getView(), "toast.bagCleared");
        });
    }
}
