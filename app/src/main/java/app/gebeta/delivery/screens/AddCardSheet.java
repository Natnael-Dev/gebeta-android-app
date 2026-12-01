package app.gebeta.delivery.screens;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.Date;

import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.PaymentKind;
import app.gebeta.delivery.domain.PaymentMethod;
import app.gebeta.delivery.domain.Validation;
import app.gebeta.delivery.i18n.T;
import app.gebeta.delivery.state.AppStore;

import static app.gebeta.delivery.screens.OrderingGroupSupport.contentOf;
import static app.gebeta.delivery.screens.OrderingGroupSupport.notice;
import static app.gebeta.delivery.screens.OrderingGroupSupport.store;
import static app.gebeta.delivery.screens.OrderingGroupSupport.translator;

/**
 * React SheetHost, add-card sheet. Stores only the masked label and expiry, as the store does.
 * The card number is grouped in fours and the expiry is formatted MM/YY while typing.
 */
public class AddCardSheet extends BottomSheetDialogFragment {

    private static final String TAG = "ordering-add-card";
    private static final String MASK_PLACEHOLDER = "•••• •••• •••• ••••";

    private TextView prevBrand;
    private TextView prevNumber;
    private TextView prevName;
    private TextView prevExp;
    private EditText number;
    private EditText exp;
    private EditText cvc;
    private EditText name;
    private TextView numberError;
    private TextView expError;
    private TextView cvcError;
    private TextView nameError;
    private boolean formatting;

    public static void show(FragmentManager fm) {
        new AddCardSheet().show(fm, TAG);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_add_card, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        final Context c = requireContext();
        final AppStore s = store(this);

        ((TextView) view.findViewById(R.id.card_title)).setText(T.get(c, "card.title"));
        view.findViewById(R.id.card_close).setOnClickListener(v -> dismiss());

        prevBrand = view.findViewById(R.id.prev_brand);
        prevNumber = view.findViewById(R.id.prev_number);
        prevName = view.findViewById(R.id.prev_name);
        prevExp = view.findViewById(R.id.prev_exp);

        ((TextView) view.findViewById(R.id.card_number_label)).setText(T.get(c, "card.number"));
        ((TextView) view.findViewById(R.id.card_exp_label)).setText(T.get(c, "card.expiry"));
        ((TextView) view.findViewById(R.id.card_cvc_label)).setText(T.get(c, "card.cvc"));
        ((TextView) view.findViewById(R.id.card_name_label)).setText(T.get(c, "card.nameOnCard"));

        number = view.findViewById(R.id.card_number);
        exp = view.findViewById(R.id.card_exp);
        cvc = view.findViewById(R.id.card_cvc);
        name = view.findViewById(R.id.card_name);
        numberError = view.findViewById(R.id.card_number_error);
        expError = view.findViewById(R.id.card_exp_error);
        cvcError = view.findViewById(R.id.card_cvc_error);
        nameError = view.findViewById(R.id.card_name_error);

        number.setHint("4242 4242 4242 4242");
        exp.setHint("MM/YY");
        cvc.setHint("123");
        name.setText(s.getProfile() == null ? "" : s.getProfile().name);

        number.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence cs, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence cs, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                if (!formatting) {
                    String digits = e.toString().replaceAll("\\D", "");
                    if (digits.length() > 16) digits = digits.substring(0, 16);
                    String grouped = digits.replaceAll("(.{4})", "$1 ").trim();
                    if (!grouped.equals(e.toString())) {
                        formatting = true;
                        e.replace(0, e.length(), grouped);
                        formatting = false;
                    }
                    numberError.setVisibility(View.GONE);
                    refreshPreview();
                }
            }
        });

        exp.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence cs, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence cs, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                if (!formatting) {
                    String digits = e.toString().replaceAll("\\D", "");
                    if (digits.length() > 4) digits = digits.substring(0, 4);
                    String formatted = digits.length() > 2 ? digits.substring(0, 2) + "/" + digits.substring(2) : digits;
                    if (!formatted.equals(e.toString())) {
                        formatting = true;
                        e.replace(0, e.length(), formatted);
                        formatting = false;
                    }
                    expError.setVisibility(View.GONE);
                    refreshPreview();
                }
            }
        });

        cvc.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence cs, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence cs, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                if (!formatting) {
                    String digits = e.toString().replaceAll("\\D", "");
                    if (digits.length() > 4) digits = digits.substring(0, 4);
                    if (!digits.equals(e.toString())) {
                        formatting = true;
                        e.replace(0, e.length(), digits);
                        formatting = false;
                    }
                    cvcError.setVisibility(View.GONE);
                }
            }
        });

        name.addTextChangedListener(OrderingGroupSupport.onTextChanged(() -> {
            nameError.setVisibility(View.GONE);
            refreshPreview();
        }));

        refreshPreview();

        Button add = view.findViewById(R.id.card_add);
        add.setText(T.get(c, "card.add"));
        add.setOnClickListener(v -> addCard());
        ((TextView) view.findViewById(R.id.card_note)).setText(T.get(c, "card.prototypeNote"));
    }

    /** React preview card: brand label, masked number, name and expiry. */
    private void refreshPreview() {
        if (prevBrand == null) return;
        Context c = requireContext();
        String num = number.getText().toString();
        prevBrand.setText(Validation.detectCardBrand(num).getLabel());
        StringBuilder sb = new StringBuilder(num.isEmpty() ? MASK_PLACEHOLDER : num);
        while (sb.length() < 19) sb.append('•');
        prevNumber.setText(sb.toString());
        String holder = name.getText().toString();
        prevName.setText(holder.isEmpty() ? T.get(c, "card.nameOnCard") : holder);
        String expiry = exp.getText().toString();
        prevExp.setText(expiry.isEmpty() ? "MM/YY" : expiry);
    }

    /** Port of addCard: validateCard, then addPaymentMethod with the masked label and expiry. */
    private void addCard() {
        Context c = requireContext();
        AppStore s = store(this);
        String expText = exp.getText().toString();
        Validation.CardInput input = new Validation.CardInput(name.getText().toString(),
                number.getText().toString(), expText, cvc.getText().toString());
        Validation.CardResult res = Validation.validateCard(input, new Date(), translator(c));
        if (!res.valid) {
            setError(numberError, res.errors.get("number"));
            setError(expError, res.errors.get("exp"));
            setError(cvcError, res.errors.get("cvc"));
            setError(nameError, res.errors.get("name"));
            return;
        }
        String brand = res.brand.getLabel();
        PaymentMethod pm = new PaymentMethod("c" + System.currentTimeMillis(),
                brand + " •••• " + res.last4,
                T.get(c, "card.expires", expText.trim()),
                PaymentKind.CARD, null, Boolean.TRUE);
        s.addPaymentMethod(pm);
        notice(contentOf(this), "toast.cardAdded", brand);
        dismiss();
    }

    private static void setError(TextView view, String message) {
        if (message == null || message.isEmpty()) {
            view.setVisibility(View.GONE);
        } else {
            view.setText(message);
            view.setVisibility(View.VISIBLE);
        }
    }
}
