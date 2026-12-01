package app.gebeta.delivery.screens;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.Address;
import app.gebeta.delivery.screens.AccountGroupSupport.Row;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

/** Port of SavedAddresses (src/screens/AccountScreens.tsx). */
public final class SavedAddressesScreen extends BaseScreen implements AppStore.Listener {

    private View root;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.screen_saved_addresses, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle state) {
        super.onViewCreated(view, state);
        root = view;
        AccountGroupSupport.bindTopbar(view, t("addresses.title"), store().isRtl(), () -> nav().back());
        ((TextView) view.findViewById(R.id.screen_title)).setText(t("addresses.title"));

        TextView add = view.findViewById(R.id.add_address);
        add.setText(AccountGroupSupport.G_PLUS + "  " + t("checkout.addAddress"));
        add.setOnClickListener(v -> {
            store().startAddress(Screen.SAVED_ADDRESSES, null);
            nav().go(Screen.ADDRESS_SEARCH);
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
        if (isAdded() && root != null) {
            render();
        }
    }

    private void render() {
        AppStore s = store();
        LinearLayout list = root.findViewById(R.id.saved_list);
        List<Address> addresses = s.getAddresses();
        String selectedId = s.getAddressId();

        Row[] rows = new Row[addresses.size()];
        for (int i = 0; i < addresses.size(); i++) {
            final Address x = addresses.get(i);
            boolean isDefault = x.id.equals(selectedId);
            String glyph = "Work".equals(x.label) ? AccountGroupSupport.G_BAG_FILL
                    : "Home".equals(x.label) ? AccountGroupSupport.G_HOME_FILL
                    : AccountGroupSupport.G_PIN_FILL;
            String title = AccountGroupSupport.addressLabel(requireContext(), x.label)
                    + (isDefault ? " · " + t("common.default") : "");
            String detail = x.line1 + (x.apt == null || x.apt.isEmpty() ? "" : ", " + x.apt);
            Row row = new Row(glyph, isDefault ? "tomato" : "ink", title)
                    .detail(detail)
                    .onClick(() -> {
                        s.startAddress(Screen.SAVED_ADDRESSES, x);
                        nav().go(Screen.ADDRESS_EDIT);
                    });
            if (!isDefault) {
                row.action(t("addresses.setDefault"), () -> s.setDefaultAddress(x.id));
            }
            rows[i] = row;
        }
        list.removeAllViews();
        AccountGroupSupport.addRows(requireContext(), list, rows);
    }
}
