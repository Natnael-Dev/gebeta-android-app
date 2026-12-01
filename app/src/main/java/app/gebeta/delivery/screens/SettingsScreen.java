package app.gebeta.delivery.screens;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.gebeta.delivery.MainActivity;
import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.PaymentMethod;
import app.gebeta.delivery.screens.AccountGroupSupport.Row;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.DialogSpec;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

/** Port of Settings (src/screens/AccountScreens.tsx). */
public final class SettingsScreen extends BaseScreen implements AppStore.Listener {

    private View root;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.screen_settings, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle state) {
        super.onViewCreated(view, state);
        root = view;
        AccountGroupSupport.bindTopbar(view, t("settings.title"), store().isRtl(), () -> nav().back());
        ((TextView) view.findViewById(R.id.screen_title)).setText(t("settings.title"));
        ((TextView) view.findViewById(R.id.settings_label_account)).setText(t("settings.account"));
        ((TextView) view.findViewById(R.id.settings_label_app)).setText(t("settings.app"));
        ((TextView) view.findViewById(R.id.settings_label_support)).setText(t("settings.support"));
        ((TextView) view.findViewById(R.id.settings_version)).setText(t("app.versionAndroid"));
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
        AppStore s = store();
        PaymentMethod active = null;
        for (PaymentMethod pm : s.getPayments()) {
            if (pm.id.equals(s.getPaymentId())) {
                active = pm;
            }
        }
        String activeDetail = active == null ? null : active.label;

        LinearLayout account = root.findViewById(R.id.settings_account_list);
        account.removeAllViews();
        AccountGroupSupport.addRows(requireContext(), account,
                new Row(AccountGroupSupport.G_USER, "ink", t("profile.editProfile"))
                        .detail(s.getProfile().email)
                        .onClick(() -> EditProfileSheet.show(getParentFragmentManager())),
                new Row(AccountGroupSupport.G_PIN, "tomato", t("profile.addresses"))
                        .value(String.valueOf(s.getAddresses().size()))
                        .onClick(() -> nav().go(Screen.SAVED_ADDRESSES)),
                new Row(AccountGroupSupport.G_CARD, "cobalt", t("checkout.paymentMethods"))
                        .logo(active == null ? null : active.logo)
                        .detail(activeDetail)
                        .value(String.valueOf(s.getPayments().size()))
                        .onClick(() -> nav().go(Screen.SAVED_PAYMENTS)));

        LinearLayout app = root.findViewById(R.id.settings_app_list);
        app.removeAllViews();
        AccountGroupSupport.addRows(requireContext(), app,
                new Row(AccountGroupSupport.G_BELL, "butter", t("profile.notifications"))
                        .onClick(() -> nav().go(Screen.NOTIFICATIONS)),
                new Row(AccountGroupSupport.G_TRANSLATE, "cobalt", t("profile.language"))
                        .value(s.getLanguageMeta().name)
                        .onClick(() -> nav().go(Screen.LANGUAGE)),
                new Row(AccountGroupSupport.G_SPARKLE, "ink", t("settings.replayIntro"))
                        .onClick(() -> {
                            s.openIntroReplay(Screen.SETTINGS);
                            nav().go(Screen.ONBOARDING);
                        }));

        LinearLayout support = root.findViewById(R.id.settings_support_list);
        support.removeAllViews();
        AccountGroupSupport.addRows(requireContext(), support,
                new Row(AccountGroupSupport.G_HELP, "cobalt", t("profile.helpCenter"))
                        .onClick(() -> nav().go(Screen.HELP)));

        LinearLayout signOut = root.findViewById(R.id.settings_signout_list);
        signOut.removeAllViews();
        final MainActivity host = main();
        AccountGroupSupport.addRows(requireContext(), signOut,
                new Row(AccountGroupSupport.G_LOGOUT, "tomato", t("profile.signOut"))
                        .danger()
                        .onClick(() -> s.confirm(new DialogSpec(
                                "profile.signOutTitle",
                                "profile.signOutMessage",
                                new Object[0],
                                "profile.signOut",
                                true,
                                () -> {
                                    s.signOut();
                                    host.nav().resetTo(Screen.WELCOME);
                                }))));
    }
}
