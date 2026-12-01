package app.gebeta.delivery.screens;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import app.gebeta.delivery.R;
import app.gebeta.delivery.data.Catalog;
import app.gebeta.delivery.data.Place;
import app.gebeta.delivery.domain.Draft;
import app.gebeta.delivery.screens.AccountGroupSupport.Locator;
import app.gebeta.delivery.screens.AccountGroupSupport.Row;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * Port of AddressSearch (src/screens/AccountScreens.tsx): text search over the sample places, a
 * locate row (runtime location permission, then one fix), and the custom-address fallback.
 */
public final class AddressSearchScreen extends BaseScreen {

    private View root;
    private Locator locator;
    private String query = "";
    private boolean geoError;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        locator = new Locator(this);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.screen_address_search, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle state) {
        super.onViewCreated(view, state);
        root = view;
        AccountGroupSupport.bindTopbar(view, t("addresses.new"), store().isRtl(), () -> nav().back());
        ((TextView) view.findViewById(R.id.screen_title)).setText(t("addresses.find"));

        // React .search-field icon: search glyph in muted ink, drawn as a vector.
        TextView icon = view.findViewById(R.id.search_icon);
        android.graphics.drawable.Drawable search = requireContext().getDrawable(R.drawable.ic_acc_search).mutate();
        search.setTint(AccountGroupSupport.color(requireContext(), R.color.gebeta_muted));
        icon.setCompoundDrawablesRelativeWithIntrinsicBounds(search, null, null, null);

        EditText input = view.findViewById(R.id.search_input);
        input.setHint(t("addresses.searchPlaceholder"));
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s.toString();
                TextView clear = root.findViewById(R.id.search_clear);
                clear.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
                render();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        TextView clear = view.findViewById(R.id.search_clear);
        clear.setText(AccountGroupSupport.G_CLOSE);
        clear.setContentDescription(t("common.clear"));
        clear.setOnClickListener(v -> input.setText(""));

        render();
    }

    @Override
    public void onStop() {
        locator.cancel();
        super.onStop();
    }

    private void render() {
        if (root == null) {
            return;
        }
        LinearLayout locate = root.findViewById(R.id.locate_list);
        locate.removeAllViews();
        AccountGroupSupport.addRows(requireContext(), locate,
                new Row(AccountGroupSupport.G_LOCATE, "cobalt", t("addresses.useCurrent"))
                        .detail(geoError ? t("location.unavailable") : t("location.gpsHint"))
                        .onClick(this::useCurrentLocation)
                        .noChevron());

        String trimmed = query.trim();
        TextView label = root.findViewById(R.id.results_label);
        label.setText(trimmed.isEmpty() ? t("addresses.suggestions") : t("addresses.results"));

        List<Place> hits = new ArrayList<>();
        if (trimmed.isEmpty()) {
            for (int i = 0; i < Math.min(3, Catalog.PLACES.size()); i++) {
                hits.add(Catalog.PLACES.get(i));
            }
        } else {
            String needle = trimmed.toLowerCase(Locale.ROOT);
            for (Place p : Catalog.PLACES) {
                if ((p.line1 + p.line2).toLowerCase(Locale.ROOT).contains(needle)) {
                    hits.add(p);
                }
            }
        }

        LinearLayout results = root.findViewById(R.id.results_list);
        results.removeAllViews();
        if (!hits.isEmpty()) {
            Row[] rows = new Row[hits.size()];
            for (int i = 0; i < hits.size(); i++) {
                final Place p = hits.get(i);
                rows[i] = new Row(AccountGroupSupport.G_PIN, "ink", p.line1)
                        .detail(p.line2)
                        .onClick(() -> pick(p.line1, p.line2));
            }
            AccountGroupSupport.addRows(requireContext(), results, rows);
        } else {
            final String fallback = t("addresses.cityFallback");
            AccountGroupSupport.addRows(requireContext(), results,
                    new Row(AccountGroupSupport.G_PIN, "tomato", t("addresses.useCustom", trimmed))
                            .detail(fallback)
                            .onClick(() -> pick(trimmed, fallback)));
        }
    }

    private void useCurrentLocation() {
        geoError = false;
        locator.request(new Locator.Callback() {
            @Override
            public void onFix(double lat, double lng) {
                if (!isAdded()) {
                    return;
                }
                pick(t("location.currentArea"), String.format(Locale.US, "%.4f, %.4f", lat, lng));
            }

            @Override
            public void onError() {
                if (!isAdded()) {
                    return;
                }
                geoError = true;
                AccountGroupSupport.toast(requireContext(), "location.error");
                render();
            }
        });
    }

    /** Port of pick(): sets line1 and line2 on the draft, then opens the map pin screen. */
    private void pick(String line1, String line2) {
        Draft d = store().getDraft();
        if (d != null) {
            store().setDraft(AccountGroupSupport.withDraftAddress(d,
                    AccountGroupSupport.copyAddress(d.address, d.address.label, line1, line2,
                            d.address.apt, d.address.instructions)));
        }
        nav().go(Screen.ADDRESS_MAP);
    }
}
