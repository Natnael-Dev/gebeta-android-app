package app.gebeta.delivery.screens;

import app.gebeta.delivery.i18n.T;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import app.gebeta.delivery.R;
import app.gebeta.delivery.data.Catalog;
import app.gebeta.delivery.domain.Order;
import app.gebeta.delivery.domain.Restaurant;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

import static app.gebeta.delivery.screens.OrderingGroupSupport.back;
import static app.gebeta.delivery.screens.OrderingGroupSupport.bindEmpty;
import static app.gebeta.delivery.screens.OrderingGroupSupport.bindTopbar;
import static app.gebeta.delivery.screens.OrderingGroupSupport.itemCount;
import static app.gebeta.delivery.screens.OrderingGroupSupport.itemsText;
import static app.gebeta.delivery.screens.OrderingGroupSupport.money;
import static app.gebeta.delivery.screens.OrderingGroupSupport.orderImage;
import static app.gebeta.delivery.screens.OrderingGroupSupport.setPhoto;

/** React Confirmation (OrderingScreens.tsx). The check-draw animation is replaced by a static mark. */
public class ConfirmationScreen extends BaseScreen {

    private View topbar;
    private View empty;
    private View main;
    private TextView kicker;
    private TextView lede;
    private ImageView image;
    private TextView caption;
    private Button track;
    private Button home;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_confirmation, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bindTopbar(view, t("orders.title"), v -> back(store(), nav()), null, null);
        topbar = view.findViewById(R.id.confirm_topbar);
        empty = view.findViewById(R.id.confirm_empty);
        main = view.findViewById(R.id.confirm_main);
        kicker = view.findViewById(R.id.confirm_kicker);
        lede = view.findViewById(R.id.confirm_lede);
        image = view.findViewById(R.id.confirm_image);
        caption = view.findViewById(R.id.confirm_caption);
        track = view.findViewById(R.id.confirm_track);
        home = view.findViewById(R.id.confirm_home);
        track.setOnClickListener(v -> nav().replace(Screen.TRACKING));
        home.setOnClickListener(v -> nav().resetTo(Screen.HOME));
        ((TextView) view.findViewById(R.id.confirm_title)).setText(t("confirm.title"));
    }

    @Override
    public void onStart() {
        super.onStart();
        render();
    }

    private void render() {
        if (!isAdded() || getView() == null) return;
        Context c = requireContext();
        String id = store().getTrackingId();
        Order o = id == null ? null : store().getOrderById(id);
        Restaurant r = o == null ? null : Catalog.findRestaurant(o.restaurantId);

        if (o == null || r == null || o.items.isEmpty()) {
            topbar.setVisibility(View.VISIBLE);
            main.setVisibility(View.GONE);
            bindEmpty(empty, "≡", t("tracking.noActiveTitle"), t("tracking.noActiveText"),
                    t("confirm.backHome"), v -> nav().resetTo(Screen.HOME));
            empty.setVisibility(View.VISIBLE);
            return;
        }

        topbar.setVisibility(View.GONE);
        empty.setVisibility(View.GONE);
        main.setVisibility(View.VISIBLE);
        kicker.setText(T.get(c, "order.title", o.id));
        lede.setText(T.get(c, "confirm.subtitle", r.getName()));
        setPhoto(image, orderImage(o.items.get(0)));
        caption.setText(itemsText(c, itemCount(o.items)) + " · " + money(o.total));
        track.setText(t("confirm.trackOrder"));
        home.setText(t("confirm.backHome"));
    }
}
