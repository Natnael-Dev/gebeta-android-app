package app.gebeta.delivery.screens;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.gebeta.delivery.R;
import app.gebeta.delivery.i18n.Languages;
import app.gebeta.delivery.screens.AccountGroupSupport.Row;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * Port of Language (src/screens/AccountScreens.tsx). Picks one of the six languages and applies it
 * through AppStore.setLanguage. The locale change recreates the activity, so the confirmation
 * toast is shown with the new locale and then the screen goes back.
 */
public final class LanguageScreen extends BaseScreen {

    private View root;
    private String pick;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.screen_language, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle state) {
        super.onViewCreated(view, state);
        root = view;
        AppStore s = store();
        pick = s.getLanguageCode();

        AccountGroupSupport.bindTopbar(view, t("language.title"), s.isRtl(), () -> nav().back());
        ((TextView) view.findViewById(R.id.screen_title)).setText(t("language.title"));
        ((TextView) view.findViewById(R.id.language_note)).setText(t("language.note"));

        TextView save = view.findViewById(R.id.language_save);
        save.setText(t("common.save"));
        save.setOnClickListener(v -> apply());
        render();
    }

    private void render() {
        AppStore s = store();
        LinearLayout list = root.findViewById(R.id.language_list);
        list.removeAllViews();
        Row[] rows = new Row[Languages.ALL.size()];
        for (int i = 0; i < rows.length; i++) {
            final Languages.Meta meta = Languages.ALL.get(i);
            rows[i] = new Row(null, null, meta.name)
                    .detail(meta.english)
                    .radio(meta.code.equals(pick))
                    .onClick(() -> {
                        pick = meta.code;
                        render();
                    });
        }
        AccountGroupSupport.addRows(requireContext(), list, rows);

        TextView save = root.findViewById(R.id.language_save);
        boolean enabled = !pick.equals(s.getLanguageCode());
        save.setEnabled(enabled);
        save.setAlpha(enabled ? 1f : 0.5f);
    }

    /** Port of the save button: setLanguage, confirmation toast, then back. */
    private void apply() {
        if (pick == null || pick.equals(store().getLanguageCode())) {
            return;
        }
        String name = Languages.metaForCode(pick).name;
        store().setLanguage(pick);
        AccountGroupSupport.toast(store().localizedContext(), "toast.languageUpdated", name);
        nav().back();
    }
}
