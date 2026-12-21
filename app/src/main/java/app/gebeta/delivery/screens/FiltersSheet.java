package app.gebeta.delivery.screens;

import app.gebeta.delivery.i18n.T;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.switchmaterial.SwitchMaterial;

import app.gebeta.delivery.GebetaApp;
import app.gebeta.delivery.R;
import app.gebeta.delivery.data.Catalog;
import app.gebeta.delivery.domain.Filters;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * Filters bottom sheet. Port of SheetHost.tsx 'filters': sort options, price tier toggles (tap the
 * selected tier again to clear it), free delivery switch, Reset and "Show N places".
 *
 * Opened from Explore (with the typed query) and from Home via {@link #show(FragmentManager)}.
 * The store's sheet id is "filters" while it is open.
 */
public class FiltersSheet extends BottomSheetDialogFragment {

    /** Store sheet id, the TS 'filters' sheet. */
    public static final String SHEET_ID = "filters";

    private static final String TAG = "filters_sheet";
    private static final String ARG_QUERY = "query";
    private static final String[] SORT_KEYS = {
            DiscoveryGroupSupport.SORT_RECOMMENDED,
            DiscoveryGroupSupport.SORT_FASTEST,
            DiscoveryGroupSupport.SORT_TOP_RATED,
            DiscoveryGroupSupport.SORT_LOWEST_FEE,
    };

    private String query = "";
    private String draftSort;
    private int draftPrice;
    private boolean draftFree;

    private LinearLayout sortOptions;
    private TextView priceLabel;
    private TextView[] priceButtons;
    private SwitchMaterial freeSwitch;
    private TextView applyButton;
    private boolean updatingSwitch;

    /** Shows the sheet with an empty search query (used by Home). */
    public static void show(@NonNull FragmentManager fm) {
        showWithQuery(fm, "");
    }

    /**
     * Shows the sheet. The query is the Explore search text, used for the result count.
     * Named differently from show(fm) because DialogFragment already has show(fm, tag).
     */
    public static void showWithQuery(@NonNull FragmentManager fm, @Nullable String query) {
        FiltersSheet sheet = new FiltersSheet();
        Bundle args = new Bundle();
        args.putString(ARG_QUERY, query == null ? "" : query);
        sheet.setArguments(args);
        sheet.show(fm, TAG);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle args = getArguments();
        query = args != null ? args.getString(ARG_QUERY, "") : "";
        Filters current = store().getFilters();
        draftSort = current.sort;
        draftPrice = current.price;
        draftFree = current.free;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_filters, container, false);
    }


    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        store().setSheet(SHEET_ID);

        TextView title = view.findViewById(R.id.sheet_title);
        title.setText(t("filters_title"));
        TextView close = view.findViewById(R.id.sheet_close);
        close.setContentDescription(t("common_close"));
        close.setOnClickListener(x -> dismiss());

        ((TextView) view.findViewById(R.id.sheet_sort_label)).setText(t("filters_sortBy"));
        priceLabel = view.findViewById(R.id.sheet_price_label);
        priceLabel.setText(t("filters_price"));
        sortOptions = view.findViewById(R.id.sheet_sort_options);

        priceButtons = new TextView[] {
                view.findViewById(R.id.sheet_price_1),
                view.findViewById(R.id.sheet_price_2),
                view.findViewById(R.id.sheet_price_3),
        };
        for (int i = 0; i < priceButtons.length; i++) {
            final int tier = i + 1;
            priceButtons[i].setText(BaseScreen.priceTierLabel(requireContext(), tier));
            priceButtons[i].setOnClickListener(x -> {
                draftPrice = draftPrice == tier ? 0 : tier;
                render();
            });
        }

        ((TextView) view.findViewById(R.id.sheet_free_label)).setText(t("filters_freeDeliveryOnly"));
        freeSwitch = view.findViewById(R.id.sheet_free_switch);
        freeSwitch.setOnCheckedChangeListener((button, checked) -> {
            if (updatingSwitch) {
                return;
            }
            draftFree = checked;
            render();
        });
        view.findViewById(R.id.sheet_free_label).setOnClickListener(x -> freeSwitch.toggle());

        TextView reset = view.findViewById(R.id.sheet_reset);
        reset.setText(t("common_reset"));
        reset.setOnClickListener(x -> {
            draftSort = DiscoveryGroupSupport.SORT_RECOMMENDED;
            draftPrice = 0;
            draftFree = false;
            render();
        });

        applyButton = view.findViewById(R.id.sheet_apply);
        applyButton.setOnClickListener(x -> {
            store().setFilters(new Filters(draftSort, draftPrice, draftFree));
            dismiss();
        });

        render();
    }

    private void render() {
        if (sortOptions == null) {
            return;
        }
        sortOptions.removeAllViews();
        for (int i = 0; i < SORT_KEYS.length; i++) {
            String key = SORT_KEYS[i];
            View row = DiscoveryGroupSupport.choiceRow(requireContext(), sortOptions,
                    DiscoveryGroupSupport.sortLabel(requireContext(), key), null,
                    key.equals(draftSort), false, i > 0, () -> {
                        draftSort = key;
                        render();
                    });
            sortOptions.addView(row);
        }

        for (int i = 0; i < priceButtons.length; i++) {
            boolean on = draftPrice == i + 1;
            priceButtons[i].setSelected(on);
            priceButtons[i].setTextColor(ContextCompat.getColor(requireContext(),
                    on ? R.color.gebeta_ink : R.color.gebeta_muted));
        }

        updatingSwitch = true;
        freeSwitch.setChecked(draftFree);
        updatingSwitch = false;

        int count = Catalog.filterRestaurants(query, store().getExploreCuisine(),
                new Filters(draftSort, draftPrice, draftFree)).size();
        applyButton.setText(t(count == 1 ? "filters_showPlace" : "filters_showPlaces", count));
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        super.onDismiss(dialog);
        AppStore s = store();
        if (SHEET_ID.equals(s.getSheet())) {
            s.setSheet(null);
        }
    }

    private AppStore store() {
        return ((GebetaApp) requireActivity().getApplication()).store();
    }

    private String t(String key, Object... args) {
        return app.gebeta.delivery.i18n.T.get(requireContext(), key, args);
    }
}
