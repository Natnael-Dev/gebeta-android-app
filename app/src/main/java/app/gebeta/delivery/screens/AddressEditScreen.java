package app.gebeta.delivery.screens;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import app.gebeta.delivery.MainActivity;
import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.Address;
import app.gebeta.delivery.domain.Draft;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.DialogSpec;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * Port of AddressEdit (src/screens/AccountScreens.tsx): label, street (min 3 characters), apt,
 * instructions, save, and delete with confirm. Edits go straight into the store draft, as React
 * does. The EditTexts are filled once, so store refreshes never reset the cursor.
 */
public final class AddressEditScreen extends BaseScreen implements AppStore.Listener {

    private static final String[] LABELS = {"Home", "Work", "Other"};

    private View root;
    private boolean binding;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.screen_address_edit, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle state) {
        super.onViewCreated(view, state);
        root = view;
        Draft d = store().getDraft();
        boolean isNew = d != null && d.isNew;
        AccountGroupSupport.bindTopbar(view,
                t(isNew ? "addresses.new" : "addresses.edit"),
                store().isRtl(),
                () -> nav().back());

        setText(R.id.screen_title, t("addresses.details"));
        setText(R.id.label_group, t("addresses.label"));
        setText(R.id.label_street, t("addresses.street"));
        setText(R.id.label_apt, t("addresses.apt"));
        setText(R.id.label_instructions, t("addresses.instructions"));
        setText(R.id.addr_edit, t("common.edit"));
        setText(R.id.address_delete, t("addresses.delete"));
        setText(R.id.address_save, t("addresses.save"));
        setText(R.id.seg_home, t("addresses.home"));
        setText(R.id.seg_work, t("addresses.work"));
        setText(R.id.seg_other, t("addresses.other"));

        TextView icon = view.findViewById(R.id.addr_icon);
        // React .row-icon tomato with the regular pin glyph, 18px, paper coloured.
        icon.setText(null);
        android.graphics.drawable.Drawable pin = requireContext().getDrawable(R.drawable.ic_acc_pin).mutate();
        pin.setTint(AccountGroupSupport.color(requireContext(), R.color.gebeta_paper));
        icon.setCompoundDrawablesWithIntrinsicBounds(pin, null, null, null);
        icon.setBackground(AccountGroupSupport.shape(requireContext(),
                AccountGroupSupport.color(requireContext(), R.color.gebeta_tomato), 11));

        view.findViewById(R.id.addr_summary).setOnClickListener(v -> nav().go(Screen.ADDRESS_MAP));
        view.findViewById(R.id.seg_home).setOnClickListener(v -> setLabel(LABELS[0]));
        view.findViewById(R.id.seg_work).setOnClickListener(v -> setLabel(LABELS[1]));
        view.findViewById(R.id.seg_other).setOnClickListener(v -> setLabel(LABELS[2]));

        EditText street = view.findViewById(R.id.field_street);
        EditText apt = view.findViewById(R.id.field_apt);
        EditText notes = view.findViewById(R.id.field_instructions);
        apt.setHint(t("addresses.aptPlaceholder"));
        notes.setHint(t("addresses.notesPlaceholder"));

        if (d != null) {
            binding = true;
            street.setText(d.address.line1);
            apt.setText(d.address.apt);
            notes.setText(d.address.instructions);
            binding = false;
        }

        street.addTextChangedListener(field(text -> {
            setVisible(R.id.error_street, false);
            updateDraft(a -> AccountGroupSupport.copyAddress(a, a.label, text, a.line2, a.apt, a.instructions));
        }));
        apt.addTextChangedListener(field(text ->
                updateDraft(a -> AccountGroupSupport.copyAddress(a, a.label, a.line1, a.line2, text, a.instructions))));
        notes.addTextChangedListener(field(text ->
                updateDraft(a -> AccountGroupSupport.copyAddress(a, a.label, a.line1, a.line2, a.apt, text))));

        view.findViewById(R.id.address_save).setOnClickListener(v -> {
            if (store().getDraft() == null) {
                nav().go(Screen.SAVED_ADDRESSES);
            } else {
                save();
            }
        });
        view.findViewById(R.id.address_delete).setOnClickListener(v -> confirmDelete());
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

    /** Refreshes the summary, label segment and delete button. Never touches the EditTexts. */
    private void render() {
        AppStore s = store();
        Draft d = s.getDraft();
        if (d == null) {
            setText(R.id.addr_line1, t("addresses.noLocation"));
            setText(R.id.addr_line2, t("addresses.find"));
            for (int id : new int[]{R.id.label_group, R.id.label_segment, R.id.label_street,
                    R.id.field_street, R.id.error_street, R.id.label_apt, R.id.field_apt,
                    R.id.label_instructions, R.id.field_instructions, R.id.address_delete}) {
                setVisible(id, false);
            }
            setText(R.id.address_save, t("addresses.title"));
            return;
        }
        Address a = d.address;
        setText(R.id.addr_line1, a.line1 == null || a.line1.isEmpty() ? t("addresses.noLocation") : a.line1);
        setText(R.id.addr_line2, a.line2 == null ? "" : a.line2);

        int selected = 0;
        for (int i = 0; i < LABELS.length; i++) {
            if (LABELS[i].equals(a.label)) {
                selected = i;
            }
        }
        styleSegment(R.id.seg_home, selected == 0);
        styleSegment(R.id.seg_work, selected == 1);
        styleSegment(R.id.seg_other, selected == 2);

        setVisible(R.id.address_delete, !d.isNew && s.getAddresses().size() > 1);
    }

    private void styleSegment(int id, boolean on) {
        TextView v = root.findViewById(id);
        v.setTextColor(AccountGroupSupport.color(requireContext(),
                on ? R.color.gebeta_ink : R.color.gebeta_muted));
        v.setTypeface(v.getTypeface(), on ? Typeface.BOLD : Typeface.NORMAL);
        v.setBackground(on
                ? AccountGroupSupport.shape(requireContext(),
                AccountGroupSupport.color(requireContext(), R.color.gebeta_paper), 999)
                : null);
    }

    private void setLabel(String label) {
        updateDraft(a -> AccountGroupSupport.copyAddress(a, label, a.line1, a.line2, a.apt, a.instructions));
    }

    private interface Edit {
        Address apply(Address a);
    }

    /** Applies an edit to the draft address, unless the change comes from a field refill. */
    private void updateDraft(Edit edit) {
        if (binding) {
            return;
        }
        Draft d = store().getDraft();
        if (d == null) {
            return;
        }
        store().setDraft(AccountGroupSupport.withDraftAddress(d, edit.apply(d.address)));
    }

    /** Port of the save click: street must be at least 3 characters, then saveAddress. */
    private void save() {
        Draft d = store().getDraft();
        if (d == null) {
            return;
        }
        if (d.address.line1 == null || d.address.line1.trim().length() < 3) {
            setText(R.id.error_street, t("addresses.streetErr"));
            setVisible(R.id.error_street, true);
            return;
        }
        final String returnTo = d.returnTo == null ? Screen.SAVED_ADDRESSES : d.returnTo;
        store().saveAddress();
        AccountGroupSupport.navigateBackTo((MainActivity) requireActivity(), returnTo);
    }

    /** Port of the delete link: confirm, then delete (store keeps one address), then go back. */
    private void confirmDelete() {
        Draft d = store().getDraft();
        if (d == null) {
            return;
        }
        final MainActivity host = (MainActivity) requireActivity();
        final String id = d.address.id;
        String label = AccountGroupSupport.addressLabel(requireContext(), d.address.label);
        String line1 = d.address.line1 == null ? "" : d.address.line1;
        store().confirm(new DialogSpec(
                "addresses.deleteConfirmTitle",
                "addresses.deleteConfirmMsg",
                new Object[]{label, line1},
                "common.delete",
                true,
                () -> {
                    store().deleteAddress(id);
                    host.nav().back();
                }));
    }

    private void setText(int id, String text) {
        ((TextView) root.findViewById(id)).setText(text);
    }

    private void setVisible(int id, boolean visible) {
        root.findViewById(id).setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    /** Text watcher that forwards to a callback unless the screen is refilling the fields. */
    private interface TextCallback {
        void onText(String text);
    }

    private TextWatcher field(TextCallback callback) {
        return new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!binding) {
                    callback.onText(s.toString());
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };
    }
}
