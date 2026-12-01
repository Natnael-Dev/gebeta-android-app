package app.gebeta.delivery.screens;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.Locale;

import app.gebeta.delivery.R;
import app.gebeta.delivery.data.Catalog;
import app.gebeta.delivery.data.Place;
import app.gebeta.delivery.domain.Address;
import app.gebeta.delivery.domain.Draft;
import app.gebeta.delivery.screens.AccountGroupSupport.Locator;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * Address pin confirmation (React AddressMap). The React screen is a prototype map with drag
 * gestures (D-18: no map in v1). This port keeps what does not need a map: the nudge pad moves
 * the pin in 40 px steps, using the same offset-to-place rule as React, the locate button sets
 * the current area with coordinates, and the card confirms the spot.
 */
public final class AddressMapScreen extends BaseScreen implements AppStore.Listener {

    private static final int STEP = 40;
    private static final int LIMIT = 120;

    private View root;
    private Locator locator;
    private int offX;
    private int offY;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        locator = new Locator(this);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.screen_address_map, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle state) {
        super.onViewCreated(view, state);
        root = view;

        TextView back = view.findViewById(R.id.map_back);
        back.setText(AccountGroupSupport.G_BACK);
        back.setContentDescription(t("common.back"));
        AccountGroupSupport.styleGlassCircle(back);
        back.setOnClickListener(v -> nav().back());

        TextView locate = view.findViewById(R.id.map_locate);
        locate.setText(null);
        locate.setCompoundDrawablesRelativeWithIntrinsicBounds(iconDrawable(R.drawable.ic_acc_locate), null, null, null);
        locate.setContentDescription(t("addresses.useCurrent"));
        AccountGroupSupport.styleGlassCircle(locate);
        locate.setOnClickListener(v -> useCurrentLocation());

        bindNudge(R.id.nudge_n, R.drawable.ic_nudge_up, " (N)", 0, -STEP);
        bindNudge(R.id.nudge_w, R.drawable.ic_nudge_left, " (W)", -STEP, 0);
        bindNudge(R.id.nudge_e, R.drawable.ic_nudge_right, " (E)", STEP, 0);
        bindNudge(R.id.nudge_s, R.drawable.ic_nudge_down, " (S)", 0, STEP);

        view.findViewById(R.id.map_confirm).setOnClickListener(v -> nav().go(Screen.ADDRESS_EDIT));
        ((TextView) view.findViewById(R.id.map_confirm)).setText(t("addresses.confirmLocation"));
        ((TextView) view.findViewById(R.id.map_kicker)).setText(t("addresses.deliveryPin"));
    }

    /** Vector icon tinted ink at 16dp (React arrow icons). */
    private android.graphics.drawable.Drawable iconDrawable(int res) {
        android.graphics.drawable.Drawable d = requireContext().getDrawable(res).mutate();
        d.setTint(AccountGroupSupport.color(requireContext(), R.color.gebeta_ink));
        return d;
    }

    private void bindNudge(int id, int res, String suffix, int dx, int dy) {
        TextView v = root.findViewById(id);
        v.setText(null);
        v.setCompoundDrawablesRelativeWithIntrinsicBounds(iconDrawable(res), null, null, null);
        v.setContentDescription(t("addresses.nudgeLabel") + suffix);
        AccountGroupSupport.styleGlassCircle(v);
        v.setOnClickListener(x -> nudge(dx, dy));
    }

    @Override
    public void onStart() {
        super.onStart();
        store().addListener(this);
        render();
    }

    @Override
    public void onStop() {
        locator.cancel();
        store().removeListener(this);
        super.onStop();
    }

    @Override
    public void onStateChanged() {
        if (isAdded() && root != null) {
            render();
        }
    }

    private void render() {
        Draft d = store().getDraft();
        String line1 = d == null ? "" : d.address.line1;
        String line2 = d == null ? "" : d.address.line2;
        ((TextView) root.findViewById(R.id.map_title)).setText(
                line1 == null || line1.isEmpty() ? t("addresses.chooseSpot") : line1);
        ((TextView) root.findViewById(R.id.map_subtitle)).setText(line2 == null ? "" : line2);
    }

    /** Port of nudge(): clamp the offset, then move the draft to the place at that offset. */
    private void nudge(int dx, int dy) {
        offX = clamp(offX + dx);
        offY = clamp(offY + dy);
        Draft d = store().getDraft();
        if (d == null) {
            return;
        }
        Place p = placeAt(offX, offY);
        store().setDraft(AccountGroupSupport.withDraftAddress(d,
                AccountGroupSupport.copyAddress(d.address, d.address.label, p.line1, p.line2,
                        d.address.apt, d.address.instructions)));
    }

    private void useCurrentLocation() {
        locator.request(new Locator.Callback() {
            @Override
            public void onFix(double lat, double lng) {
                if (!isAdded()) {
                    return;
                }
                offX = 0;
                offY = 0;
                Draft d = store().getDraft();
                if (d != null) {
                    Address a = d.address;
                    store().setDraft(AccountGroupSupport.withDraftAddress(d,
                            AccountGroupSupport.copyAddress(a, a.label, t("location.currentArea"),
                                    String.format(Locale.US, "%.4f, %.4f", lat, lng), a.apt, a.instructions)));
                }
            }

            @Override
            public void onError() {
                if (isAdded()) {
                    AccountGroupSupport.toast(requireContext(), "location.error");
                }
            }
        });
    }

    private static int clamp(int v) {
        return Math.max(-LIMIT, Math.min(LIMIT, v));
    }

    private static Place placeAt(int x, int y) {
        long idx = Math.abs(Math.round(x / (double) STEP)) + Math.abs(Math.round(y / (double) STEP));
        return Catalog.PLACES.get((int) (idx % Catalog.PLACES.size()));
    }
}
