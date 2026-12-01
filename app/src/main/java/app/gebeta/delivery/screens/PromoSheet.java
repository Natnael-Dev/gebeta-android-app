package app.gebeta.delivery.screens;

import android.content.Context;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.Pricing;
import app.gebeta.delivery.domain.Validation;
import app.gebeta.delivery.i18n.T;
import app.gebeta.delivery.state.AppStore;

import static app.gebeta.delivery.screens.OrderingGroupSupport.contentOf;
import static app.gebeta.delivery.screens.OrderingGroupSupport.money;
import static app.gebeta.delivery.screens.OrderingGroupSupport.notice;
import static app.gebeta.delivery.screens.OrderingGroupSupport.onTextChanged;
import static app.gebeta.delivery.screens.OrderingGroupSupport.store;
import static app.gebeta.delivery.screens.OrderingGroupSupport.translator;

/** React SheetHost, promo sheet: code field (uppercase), BITE20 coupon, remove when applied. */
public class PromoSheet extends BottomSheetDialogFragment {

    private static final String TAG = "ordering-promo";

    public static void show(FragmentManager fm) {
        new PromoSheet().show(fm, TAG);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_promo, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Context c = requireContext();
        AppStore s = store(this);

        ((TextView) view.findViewById(R.id.promo_title)).setText(T.get(c, "promo.title"));
        view.findViewById(R.id.promo_close).setOnClickListener(v -> dismiss());
        ((TextView) view.findViewById(R.id.promo_label)).setText(T.get(c, "promo.codeLabel"));

        final EditText input = view.findViewById(R.id.promo_input);
        final TextView error = view.findViewById(R.id.promo_error);
        input.setHint(T.get(c, "promo.placeholder"));
        input.setFilters(new InputFilter[] {new InputFilter.AllCaps()});
        String current = s.getPromo();
        input.setText(current == null ? "" : current);
        input.addTextChangedListener(onTextChanged(() -> error.setVisibility(View.GONE)));

        Button apply = view.findViewById(R.id.promo_apply);
        apply.setText(T.get(c, "common.apply"));
        apply.setOnClickListener(v -> applyPromo(input.getText().toString(), error));

        ((TextView) view.findViewById(R.id.promo_available)).setText(T.get(c, "promo.available"));
        view.findViewById(R.id.promo_coupon).setOnClickListener(v -> applyPromo("BITE20", error));
        ((TextView) view.findViewById(R.id.promo_offer_title)).setText(T.get(c, "promo.offerTitle"));
        ((TextView) view.findViewById(R.id.promo_offer_upto))
                .setText(T.get(c, "promo.upTo", money(Pricing.PROMO_CAP)));
        ((TextView) view.findViewById(R.id.promo_coupon_apply)).setText(T.get(c, "common.apply"));

        TextView remove = view.findViewById(R.id.promo_remove);
        if (current != null && !current.isEmpty()) {
            remove.setVisibility(View.VISIBLE);
            remove.setText(T.get(c, "promo.remove", current));
            remove.setOnClickListener(v -> {
                s.setPromo("");
                notice(contentOf(this), "toast.promoRemoved");
                dismiss();
            });
        } else {
            remove.setVisibility(View.GONE);
        }
    }

    /** Port of applyPromo: validatePromo against the bag, then the promo is set and the sheet closes. */
    private void applyPromo(String code, TextView error) {
        AppStore s = store(this);
        Validation.PromoResult res = Validation.validatePromo(code, s.getCart(), translator(requireContext()));
        if (!res.valid) {
            error.setText(res.error);
            error.setVisibility(View.VISIBLE);
            return;
        }
        s.setPromo(res.code);
        notice(contentOf(this), "toast.promoApplied", res.code);
        dismiss();
    }
}
