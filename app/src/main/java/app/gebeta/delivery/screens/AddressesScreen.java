package app.gebeta.delivery.screens;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.Address;
import app.gebeta.delivery.i18n.T;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

import static app.gebeta.delivery.screens.OrderingGroupSupport.addButton;
import static app.gebeta.delivery.screens.OrderingGroupSupport.addRow;
import static app.gebeta.delivery.screens.OrderingGroupSupport.addressLabel;
import static app.gebeta.delivery.screens.OrderingGroupSupport.back;
import static app.gebeta.delivery.screens.OrderingGroupSupport.bindSteps;
import static app.gebeta.delivery.screens.OrderingGroupSupport.bindTopbar;
import static app.gebeta.delivery.screens.OrderingGroupSupport.finishCheckoutEdit;
import static app.gebeta.delivery.screens.OrderingGroupSupport.selectRow;

/** React AddressStep (OrderingScreens.tsx): checkout step 0. */
public class AddressesScreen extends BaseScreen implements AppStore.Listener {

    private LinearLayout stepsTrack;
    private TextView stepsCaption;
    private TextView mapTag;
    private LinearLayout list;
    private FrameLayout add;
    private Button action;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_addresses, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bindTopbar(view, t("checkout.title"), v -> back(store(), nav()), null, null);
        // React Header: the title only fades in once the page has scrolled.
        TextView topbarTitle = view.findViewById(R.id.topbar_title);
        topbarTitle.setAlpha(0f);
        ScrollView scroll = view.findViewById(R.id.addr_scroll);
        scroll.setOnScrollChangeListener((v, sx, sy, osx, osy) -> topbarTitle.setAlpha(sy > 0 ? 1f : 0f));
        stepsTrack = view.findViewById(R.id.steps_track);
        stepsCaption = view.findViewById(R.id.steps_caption);
        mapTag = view.findViewById(R.id.addr_map_tag);
        list = view.findViewById(R.id.addr_list);
        add = view.findViewById(R.id.addr_add);
        action = view.findViewById(R.id.addr_action);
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
        bindSteps(c, stepsTrack, stepsCaption, 0);

        List<Address> addresses = s.getAddresses();
        mapTag.setText(addresses.isEmpty() ? "" : s.getAddress().line1);

        list.removeAllViews();
        String selected = s.getAddressId();
        for (Address x : addresses) {
            String detail = x.line1 + (x.apt != null && !x.apt.isEmpty() ? ", " + x.apt : "");
            boolean on = x.id.equals(selected);
            addRow(c, list, selectRow(c, on, null, addressLabel(c, x.label), detail,
                    v -> s.setAddressId(x.id)));
        }

        add.removeAllViews();
        add.addView(addButton(c, "+", T.get(c, "checkout.addAddress"), v -> {
            // React startAddress('addresses'): draft with returnTo, then the search screen.
            store().startAddress(Screen.ADDRESSES, null);
            nav().go(Screen.ADDRESS_SEARCH);
        }));

        action.setText(T.get(c, s.isCheckoutEditing() ? "checkout.doneEditing" : "checkout.deliverHere"));
        action.setOnClickListener(v -> {
            if (store().isCheckoutEditing()) {
                finishCheckoutEdit(store(), nav());
            } else {
                nav().go(Screen.DELIVERY);
            }
        });
    }
}
