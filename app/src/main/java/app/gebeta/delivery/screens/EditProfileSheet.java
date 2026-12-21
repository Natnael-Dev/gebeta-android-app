package app.gebeta.delivery.screens;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import app.gebeta.delivery.GebetaApp;
import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.Profile;
import app.gebeta.delivery.domain.Storage;
import app.gebeta.delivery.domain.Validation;
import app.gebeta.delivery.i18n.T;
import app.gebeta.delivery.state.AppStore;

/**
 * Port of the React 'edit-profile' sheet (SheetHost.tsx). Name, email and phone are validated
 * with the domain rules, then saved through AppStore.setProfile.
 */
public final class EditProfileSheet extends BottomSheetDialogFragment {

    public static final String TAG = "edit-profile";

    private ActivityResultLauncher<String> photoPicker;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private String avatar = "";

    /** Shows the sheet once. Safe to call from a screen. */
    public static void show(FragmentManager fm) {
        if (fm.findFragmentByTag(TAG) == null) {
            new EditProfileSheet().show(fm, TAG);
        }
    }

    @Override
    public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        photoPicker = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri == null || !isAdded()) {
                return;
            }
            // Decoding the photo takes time: do it off the main thread, then update the UI.
            Context appContext = requireContext().getApplicationContext();
            new Thread(() -> {
                String dataUrl = AccountGroupSupport.imageToDataUrl(appContext, uri);
                mainHandler.post(() -> {
                    if (dataUrl != null && isAdded()) {
                        avatar = dataUrl;
                        refreshAvatar();
                    }
                });
            }).start();
        });
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        return inflater.inflate(R.layout.sheet_edit_profile, container, false);
    }

    @Override
    public void onViewCreated(View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        Context ctx = requireContext();
        Profile p = store().getProfile();
        avatar = p.avatar == null ? "" : p.avatar;

        // Posted so the Material container's own surface is set first and this paper replaces it.
        view.post(() -> AccountGroupSupport.applySheetPaper(requireDialog(), requireContext()));
        setText(view, R.id.sheet_title, T.get(ctx, "profile.editProfile"));
        TextView close = view.findViewById(R.id.sheet_close);
        close.setText(AccountGroupSupport.G_CLOSE);
        close.setContentDescription(T.get(ctx, "common.close"));
        AccountGroupSupport.styleGlassCircle(close);
        close.setOnClickListener(v -> dismiss());

        ImageView camera = view.findViewById(R.id.sheet_camera);
        camera.setContentDescription(T.get(ctx, "editProfile.changePhoto"));
        AccountGroupSupport.styleGlassCircle(camera);
        camera.setOnClickListener(v -> photoPicker.launch("image/*"));

        TextView remove = view.findViewById(R.id.sheet_remove_photo);
        remove.setText(T.get(ctx, "editProfile.removePhoto"));
        remove.setOnClickListener(v -> {
            avatar = "";
            refreshAvatar();
        });

        setText(view, R.id.sheet_label_name, T.get(ctx, "auth.fullName"));
        setText(view, R.id.sheet_label_email, T.get(ctx, "auth.email"));
        setText(view, R.id.sheet_label_phone, T.get(ctx, "editProfile.phone"));
        ((EditText) view.findViewById(R.id.sheet_name)).setText(p.name);
        ((EditText) view.findViewById(R.id.sheet_email)).setText(p.email);
        ((EditText) view.findViewById(R.id.sheet_phone)).setText(p.phone);

        setText(view, R.id.sheet_save, T.get(ctx, "common.save"));
        view.findViewById(R.id.sheet_save).setOnClickListener(v -> save());
        refreshAvatar();
    }

    private void refreshAvatar() {
        View root = getView();
        if (root == null) {
            return;
        }
        String name = textOf(root, R.id.sheet_name);
        Profile preview = new Profile(name, "", "", avatar);
        AccountGroupSupport.bindAvatar(root.findViewById(R.id.sheet_avatar_box),
                root.findViewById(R.id.sheet_avatar_initials),
                root.findViewById(R.id.sheet_avatar_image), preview);
        root.findViewById(R.id.sheet_remove_photo).setVisibility(
                avatar.isEmpty() ? View.GONE : View.VISIBLE);
    }

    /** Port of saveProfile(): validate, sanitize, store.setProfile, toast, close. */
    private void save() {
        View root = getView();
        if (root == null) {
            return;
        }
        Context ctx = requireContext();
        String name = textOf(root, R.id.sheet_name);
        String email = textOf(root, R.id.sheet_email);
        String phone = textOf(root, R.id.sheet_phone);

        Validation.ProfileResult res = Validation.validateProfile(name, email, phone,
                key -> T.get(ctx, key));
        showError(root, R.id.sheet_error_name, res.valid ? null : res.errors.get("name"));
        showError(root, R.id.sheet_error_email, res.valid ? null : res.errors.get("email"));
        showError(root, R.id.sheet_error_phone, res.valid ? null : res.errors.get("phone"));
        if (!res.valid) {
            return;
        }

        Profile saved = Storage.sanitizeProfile(name, email, phone, avatar);
        store().setProfile(saved);
        AccountGroupSupport.toast(ctx, "toast.profileUpdated");
        dismiss();
    }

    private AppStore store() {
        return ((GebetaApp) requireActivity().getApplication()).store();
    }

    private static void setText(View root, int id, String text) {
        ((TextView) root.findViewById(id)).setText(text);
    }

    private static String textOf(View root, int id) {
        return ((EditText) root.findViewById(id)).getText().toString();
    }

    private static void showError(View root, int id, @Nullable String message) {
        TextView view = root.findViewById(id);
        if (message == null) {
            view.setText("");
            view.setVisibility(View.GONE);
        } else {
            view.setText(message);
            view.setVisibility(View.VISIBLE);
        }
    }
}
