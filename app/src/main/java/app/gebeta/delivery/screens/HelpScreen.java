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

import java.util.Locale;

import app.gebeta.delivery.R;
import app.gebeta.delivery.screens.AccountGroupSupport.Row;
import app.gebeta.delivery.screens.AccountGroupSupport.Tile;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

/** Port of Help (src/screens/AccountScreens.tsx): search over the FAQ, quick cards, FAQ entries. */
public final class HelpScreen extends BaseScreen {

    private View root;
    private String query = "";
    private String[][] faqs;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.screen_help, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle state) {
        super.onViewCreated(view, state);
        root = view;
        faqs = AccountGroupSupport.faqs(requireContext());
        AccountGroupSupport.bindTopbar(view, t("help.title"), store().isRtl(), () -> nav().back());

        ((TextView) view.findViewById(R.id.help_kicker)).setText(t("help.support"));
        ((TextView) view.findViewById(R.id.help_title)).setText(
                t("help.heroLine1") + "\n" + t("help.heroLine2"));

        TextView icon = view.findViewById(R.id.help_search_icon);
        icon.setText(AccountGroupSupport.G_SEARCH);
        EditText input = view.findViewById(R.id.help_search_input);
        input.setHint(t("help.searchPlaceholder"));
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s.toString();
                root.findViewById(R.id.help_search_clear).setVisibility(
                        query.isEmpty() ? View.GONE : View.VISIBLE);
                render();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        TextView clear = view.findViewById(R.id.help_search_clear);
        clear.setText(AccountGroupSupport.G_CLOSE);
        clear.setContentDescription(t("common.clear"));
        clear.setOnClickListener(v -> input.setText(""));

        LinearLayout tiles = view.findViewById(R.id.help_tiles);
        AccountGroupSupport.addTiles(requireContext(), tiles,
                new Tile(AccountGroupSupport.G_MESSAGE, t("profile.chatWithUs"), t("profile.chatRepliesIn"),
                        () -> {
                            store().openChat("general", null);
                            nav().go(Screen.CHAT);
                        }),
                new Tile(AccountGroupSupport.G_REPORT, t("profile.reportIssue"), t("report.missingDesc"),
                        () -> nav().go(Screen.REPORT)));

        render();
    }

    private void render() {
        if (root == null) {
            return;
        }
        String trimmed = query;
        String needle = query.toLowerCase(Locale.ROOT);
        LinearLayout results = root.findViewById(R.id.help_results_list);
        results.removeAllViews();

        int hitCount = 0;
        Row[] rows = new Row[faqs.length];
        for (int i = 0; i < faqs.length; i++) {
            String[] pair = faqs[i];
            if (!needle.isEmpty() && !(pair[0] + pair[1]).toLowerCase(Locale.ROOT).contains(needle)) {
                continue;
            }
            final int index = i;
            rows[hitCount++] = new Row(AccountGroupSupport.G_HELP, "ink", pair[0])
                    .onClick(() -> {
                        store().setFaqOpen(index);
                        nav().go(Screen.FAQ);
                    });
        }

        TextView label = root.findViewById(R.id.help_results_label);
        label.setText(trimmed.isEmpty() ? t("help.popular") : t("help.resultsCount", hitCount));

        View empty = root.findViewById(R.id.help_empty);
        if (hitCount > 0) {
            Row[] shown = new Row[hitCount];
            System.arraycopy(rows, 0, shown, 0, hitCount);
            AccountGroupSupport.addRows(requireContext(), results, shown);
            results.setVisibility(View.VISIBLE);
            empty.setVisibility(View.GONE);
        } else {
            results.setVisibility(View.GONE);
            empty.setVisibility(View.VISIBLE);
            ((TextView) root.findViewById(R.id.help_empty_title)).setText(t("help.noResultsTitle"));
            ((TextView) root.findViewById(R.id.help_empty_text)).setText(t("help.noResultsText"));
        }
    }
}
