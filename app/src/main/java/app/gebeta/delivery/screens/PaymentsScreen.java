package app.gebeta.delivery.screens;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import app.gebeta.delivery.R;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.ui.BaseScreen;

import static app.gebeta.delivery.screens.OrderingGroupSupport.back;
import static app.gebeta.delivery.screens.OrderingGroupSupport.bindTopbar;
import static app.gebeta.delivery.screens.OrderingGroupSupport.renderPaymentStep;

/** React PaymentStep (checkout step 2, not manage mode). */
public class PaymentsScreen extends BaseScreen implements AppStore.Listener {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_payments, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bindTopbar(view, t("checkout.title"), v -> back(store(), nav()), null, null);
        // React Header: the title only fades in once the page has scrolled.
        TextView topbarTitle = view.findViewById(R.id.topbar_title);
        topbarTitle.setAlpha(0f);
        ScrollView scroll = view.findViewById(R.id.pay_scroll);
        scroll.setOnScrollChangeListener((v, sx, sy, osx, osy) -> topbarTitle.setAlpha(sy > 0 ? 1f : 0f));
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
        render();
    }

    private void render() {
        if (!isAdded() || getView() == null) return;
        renderPaymentStep(this, getView(), false);
    }
}
