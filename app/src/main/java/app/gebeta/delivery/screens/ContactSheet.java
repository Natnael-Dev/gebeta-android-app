package app.gebeta.delivery.screens;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import app.gebeta.delivery.GebetaApp;
import app.gebeta.delivery.MainActivity;
import app.gebeta.delivery.R;
import app.gebeta.delivery.i18n.T;
import app.gebeta.delivery.screens.AccountGroupSupport.Row;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.DialogSpec;
import app.gebeta.delivery.state.Screen;

/**
 * Port of the React 'contact' sheet (SheetHost.tsx), opened by the tracking call flow. The courier
 * name and stats are the React literals. Message opens the courier chat. Call confirms and toasts.
 */
public final class ContactSheet extends BottomSheetDialogFragment {

    public static final String TAG = "contact";

    /** Shows the sheet once. */
    public static void show(FragmentManager fm) {
        if (fm.findFragmentByTag(TAG) == null) {
            new ContactSheet().show(fm, TAG);
        }
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        return inflater.inflate(R.layout.sheet_contact, container, false);
    }

    @Override
    public void onViewCreated(View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        // Posted so the Material container's own surface is set first and this paper replaces it.
        view.post(() -> AccountGroupSupport.applySheetPaper(requireDialog(), requireContext()));
        // Activity context, not the application one: the rows need the app theme attributes.
        final Context ctx = requireContext();
        final AppStore store = ((GebetaApp) requireActivity().getApplication()).store();
        final MainActivity host = (MainActivity) requireActivity();

        setText(view, R.id.sheet_title, T.get(ctx, "tracking.contactCourier"));
        TextView close = view.findViewById(R.id.sheet_close);
        close.setText(AccountGroupSupport.G_CLOSE);
        close.setContentDescription(T.get(ctx, "common.close"));
        AccountGroupSupport.styleGlassCircle(close);
        close.setOnClickListener(v -> dismiss());

        setText(view, R.id.contact_avatar, "DM");
        setText(view, R.id.contact_label, T.get(ctx, "tracking.yourCourier"));
        setText(view, R.id.contact_name, "Dawit M.");
        setText(view, R.id.contact_stats, T.get(ctx, "tracking.courierStats"));
        // React .courier-avatar: 135deg butter to amber gradient, ink initials.
        android.graphics.drawable.GradientDrawable avatar = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                new int[] {AccountGroupSupport.color(ctx, R.color.gebeta_butter), 0xFFF0A73C});
        avatar.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        view.findViewById(R.id.contact_avatar).setBackground(avatar);

        LinearLayout list = view.findViewById(R.id.contact_list);
        list.removeAllViews();
        AccountGroupSupport.addRows(ctx, list,
                new Row(AccountGroupSupport.G_MESSAGE, "cobalt", T.get(ctx, "tracking.sendMessage"))
                        .detail(T.get(ctx, "tracking.repliesFast"))
                        .onClick(() -> {
                            dismiss();
                            store.openChat("courier", null);
                            host.nav().go(Screen.CHAT);
                        }),
                new Row(AccountGroupSupport.G_PHONE, "butter", T.get(ctx, "tracking.callCourier"))
                        .detail(T.get(ctx, "tracking.privateNumber"))
                        .onClick(() -> {
                            dismiss();
                            store.confirm(new DialogSpec(
                                    "tracking.callTitle",
                                    "tracking.callMessage",
                                    new Object[0],
                                    "common.ok",
                                    false,
                                    () -> AccountGroupSupport.toast(ctx, "tracking.callToast")));
                        }));
    }

    private static void setText(View root, int id, String text) {
        ((TextView) root.findViewById(id)).setText(text);
    }
}
