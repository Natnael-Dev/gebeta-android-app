package app.gebeta.delivery.screens;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import app.gebeta.delivery.R;
import app.gebeta.delivery.i18n.T;
import app.gebeta.delivery.state.AppStore;

import static app.gebeta.delivery.screens.OrderingGroupSupport.chip;
import static app.gebeta.delivery.screens.OrderingGroupSupport.contentOf;
import static app.gebeta.delivery.screens.OrderingGroupSupport.lpMargin;
import static app.gebeta.delivery.screens.OrderingGroupSupport.notice;
import static app.gebeta.delivery.screens.OrderingGroupSupport.onTextChanged;
import static app.gebeta.delivery.screens.OrderingGroupSupport.store;

/** React SheetHost, instructions sheet: free text plus four presets, default 'Leave at the door'. */
public class InstructionsSheet extends BottomSheetDialogFragment {

    private static final String TAG = "ordering-instructions";
    private static final String[] PRESET_KEYS = {
            "instructions.p1", "instructions.p2", "instructions.p3", "instructions.p4"
    };

    private EditText input;
    private LinearLayout chips;

    public static void show(FragmentManager fm) {
        new InstructionsSheet().show(fm, TAG);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_instructions, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Context c = requireContext();
        AppStore s = store(this);

        ((TextView) view.findViewById(R.id.instr_title)).setText(T.get(c, "cart.deliveryInstructions"));
        view.findViewById(R.id.instr_close).setOnClickListener(v -> dismiss());
        ((TextView) view.findViewById(R.id.instr_label)).setText(T.get(c, "addresses.instructions"));

        input = view.findViewById(R.id.instr_input);
        input.setHint(T.get(c, "addresses.notesPlaceholder"));
        String note = s.getDeliveryNote();
        input.setText(note == null ? "" : note);
        chips = view.findViewById(R.id.instr_chips);
        input.addTextChangedListener(onTextChanged(this::rebuildChips));
        rebuildChips();

        Button save = view.findViewById(R.id.instr_save);
        save.setText(T.get(c, "common.save"));
        save.setOnClickListener(v -> {
            s.setDeliveryNote(input.getText().toString().trim());
            notice(contentOf(this), "toast.instructionsSaved");
            dismiss();
        });
    }

    /** Preset chips, the matching one is on (React .chip.on). */
    private void rebuildChips() {
        if (chips == null || input == null) return;
        Context c = requireContext();
        chips.removeAllViews();
        String current = input.getText().toString();
        // React wraps the chips two per row at phone width; content-sized pills with an 8dp gap.
        LinearLayout row = null;
        for (int i = 0; i < PRESET_KEYS.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(c);
                row.setOrientation(LinearLayout.HORIZONTAL);
                chips.addView(row, lpMargin(c, ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 0, 0, 0, 0));
            }
            final String preset = T.get(c, PRESET_KEYS[i]);
            TextView t = chip(c, preset, preset.equals(current), v -> input.setText(preset));
            row.addView(t, lpMargin(c, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    0, 0, 8, 8));
        }
    }
}
