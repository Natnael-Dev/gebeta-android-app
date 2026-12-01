package app.gebeta.delivery.screens;

import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.gebeta.delivery.R;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.ui.BaseScreen;

/** React Report: pick one of six issue types, add optional detail, continue to support chat. */
public final class ReportScreen extends BaseScreen {

    private static final String[] ISSUE_KEYS = {
            "report_late", "report_missing", "report_wrong", "report_quality", "report_courier", "report_other"
    };

    private final AppStore.Listener listener = this::render;
    private int selected = -1;
    private boolean staticBound;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_report, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ((TextView) view.findViewById(R.id.report_heading)).setText(t("report_heading"));
        ((TextView) view.findViewById(R.id.report_detail_label)).setText(t("report_detailsLabel"));
        ((EditText) view.findViewById(R.id.report_detail)).setHint(t("report_detailsPlaceholder"));
        staticBound = true;
        TrackingGroupSupport.watchTopbarScroll(view, view.findViewById(R.id.report_scroll));
    }

    @Override
    public void onStart() {
        super.onStart();
        store().addListener(listener);
        render();
    }

    @Override
    public void onStop() {
        store().removeListener(listener);
        super.onStop();
    }

    private void render() {
        View root = getView();
        if (root == null || !isAdded() || !staticBound) return;
        Context c = requireContext();

        TrackingGroupSupport.bindTopbar(root, t("report_title"), () -> nav().back());

        LinearLayout issues = root.findViewById(R.id.report_issues);
        issues.removeAllViews();
        for (int i = 0; i < ISSUE_KEYS.length; i++) {
            if (i > 0) {
                // React .select-row::before starts at 62px.
                LinearLayout.LayoutParams hp = TrackingGroupSupport.lp(
                        LinearLayout.LayoutParams.MATCH_PARENT, TrackingGroupSupport.dp(c, 1));
                hp.setMarginStart(TrackingGroupSupport.dp(c, 62));
                issues.addView(TrackingGroupSupport.hairline(c), hp);
            }
            issues.addView(buildIssueRow(c, i));
        }

        Button cont = root.findViewById(R.id.report_continue);
        cont.setText(t("report_continue"));
        boolean enabled = selected >= 0;
        cont.setEnabled(enabled);
        cont.setAlpha(enabled ? 1f : 0.4f);
        cont.setOnClickListener(v -> {
            if (selected < 0) return;
            String issue = t(ISSUE_KEYS[selected]);
            String detail = ((EditText) getView().findViewById(R.id.report_detail)).getText().toString().trim();
            String first = detail.isEmpty() ? issue : issue + " — " + detail;
            store().openChat("general", first);
            nav().go(app.gebeta.delivery.state.Screen.CHAT);
        });
    }

    private View buildIssueRow(Context c, int index) {
        final int i = index;
        boolean on = selected == i;
        LinearLayout row = TrackingGroupSupport.box(c, LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(TrackingGroupSupport.dp(c, 44));
        int pad = TrackingGroupSupport.dp(c, 16);
        row.setPadding(pad, TrackingGroupSupport.dp(c, 13), pad, TrackingGroupSupport.dp(c, 13));
        row.setClickable(true);

        TextView radio = TrackingGroupSupport.text(c, on ? "✓" : "", 12,
                on ? TrackingGroupSupport.PAPER : TrackingGroupSupport.INK, R.font.space_grotesk_bold);
        radio.setGravity(Gravity.CENTER);
        radio.setBackground(on
                ? TrackingGroupSupport.oval(TrackingGroupSupport.INK, 0, 0)
                : TrackingGroupSupport.oval(TrackingGroupSupport.PAPER, TrackingGroupSupport.HAIR_STRONG,
                        TrackingGroupSupport.dp(c, 1)));
        row.addView(radio, new LinearLayout.LayoutParams(TrackingGroupSupport.dp(c, 22),
                TrackingGroupSupport.dp(c, 22)));

        LinearLayout texts = TrackingGroupSupport.box(c, LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tp.setMarginStart(TrackingGroupSupport.dp(c, 12));
        texts.setLayoutParams(tp);
        texts.addView(TrackingGroupSupport.text(c, t(ISSUE_KEYS[i]), 14.5f, TrackingGroupSupport.INK,
                R.font.space_grotesk_semibold));
        texts.addView(TrackingGroupSupport.text(c, t(ISSUE_KEYS[i] + "Desc"), 12f,
                TrackingGroupSupport.MUTED, R.font.space_grotesk_regular));
        row.addView(texts);

        row.setOnClickListener(v -> {
            TrackingGroupSupport.haptic(v);
            selected = i;
            render();
        });
        return row;
    }
}
