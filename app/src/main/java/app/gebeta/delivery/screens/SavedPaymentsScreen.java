package app.gebeta.delivery.screens;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import app.gebeta.delivery.R;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.ui.BaseScreen;

import static app.gebeta.delivery.screens.OrderingGroupSupport.back;
import static app.gebeta.delivery.screens.OrderingGroupSupport.bindTopbar;
import static app.gebeta.delivery.screens.OrderingGroupSupport.renderPaymentStep;

/** React PaymentStep with manage=true (saved-payments): list, remove confirm, add card. */
public class SavedPaymentsScreen extends BaseScreen implements AppStore.Listener {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_saved_payments, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bindTopbar(view, t("checkout.paymentMethods"), v -> back(store(), nav()), null, null);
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
        renderPaymentStep(this, getView(), true);
    }
}
