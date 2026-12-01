package app.gebeta.delivery.screens;

import android.Manifest;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.Notices;
import app.gebeta.delivery.screens.AccountGroupSupport.Row;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * Port of Notifications (src/screens/AccountScreens.tsx): four toggles stored through
 * AppStore.setNotices, plus the send-test row. The test posts a real local notification. On
 * Android 13+ the POST_NOTIFICATIONS permission is requested at runtime first.
 */
public final class NotificationsScreen extends BaseScreen implements AppStore.Listener {

    private View root;
    private ActivityResultLauncher<String> permissionLauncher;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        permissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (!isAdded()) {
                        return;
                    }
                    if (granted) {
                        sendTest();
                    } else {
                        AccountGroupSupport.toast(requireContext(), "toast.enableNotices");
                    }
                });
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.screen_notifications, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle state) {
        super.onViewCreated(view, state);
        root = view;
        AccountGroupSupport.bindTopbar(view, t("notifications.title"), store().isRtl(), () -> nav().back());
        ((TextView) view.findViewById(R.id.screen_title)).setText(t("notifications.title"));
        ((TextView) view.findViewById(R.id.notif_label_orders)).setText(t("notifications.ordersGroup"));
        ((TextView) view.findViewById(R.id.notif_label_discovery)).setText(t("notifications.discoveryGroup"));
        TextView test = view.findViewById(R.id.notif_test);
        test.setText(AccountGroupSupport.G_BELL + "  " + t("notifications.sendTest"));
        test.setOnClickListener(v -> sendTest());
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

    private void render() {
        Notices n = store().getNotices();
        LinearLayout orders = root.findViewById(R.id.notif_orders_list);
        orders.removeAllViews();
        AccountGroupSupport.addRows(requireContext(), orders,
                new Row(AccountGroupSupport.G_ORDERS, "tomato", t("notifications.orderUpdates"))
                        .detail(t("notifications.orderUpdatesDetail"))
                        .toggle(n.orders)
                        .onClick(() -> flip(0)),
                new Row(AccountGroupSupport.G_MESSAGE, "cobalt", t("notifications.courierMsgs"))
                        .detail(t("notifications.courierMsgsDetail"))
                        .toggle(n.courier)
                        .onClick(() -> flip(1)));

        LinearLayout discovery = root.findViewById(R.id.notif_discovery_list);
        discovery.removeAllViews();
        AccountGroupSupport.addRows(requireContext(), discovery,
                new Row(AccountGroupSupport.G_SPARKLE, "butter", t("notifications.picks"))
                        .detail(t("notifications.picksDetail"))
                        .toggle(n.picks)
                        .onClick(() -> flip(2)),
                new Row(AccountGroupSupport.G_GIFT, "ink", t("notifications.offers"))
                        .detail(t("notifications.offersDetail"))
                        .toggle(n.offers)
                        .onClick(() -> flip(3)));
    }

    /** Port of flip(k): toggles one notice and writes the whole set back. */
    private void flip(int index) {
        Notices n = store().getNotices();
        store().setNotices(new Notices(
                index == 0 ? !n.orders : n.orders,
                index == 1 ? !n.courier : n.courier,
                index == 2 ? !n.picks : n.picks,
                index == 3 ? !n.offers : n.offers));
    }

    /**
     * Port of test(): posts a local notification. If the permission is missing on Android 13+,
     * asks for it first and posts when granted.
     */
    private void sendTest() {
        Context ctx = requireContext();
        if (AccountGroupSupport.noticesAllowed(ctx)) {
            AccountGroupSupport.postNotification(ctx, t("app.name"), t("notifications.testBody"));
            AccountGroupSupport.toast(ctx, "toast.testNoticeSent");
            return;
        }
        if (Build.VERSION.SDK_INT >= 33
                && androidx.core.content.ContextCompat.checkSelfPermission(ctx,
                Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        AccountGroupSupport.toast(ctx, "toast.enableNotices");
    }
}
