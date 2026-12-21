package app.gebeta.delivery.screens;

import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.Locale;

import app.gebeta.delivery.MainActivity;
import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.ClubMetrics;
import app.gebeta.delivery.domain.Notices;
import app.gebeta.delivery.domain.Profile;
import app.gebeta.delivery.i18n.T;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.DialogSpec;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

import static app.gebeta.delivery.screens.AccountGroupSupport.G_BELL;
import static app.gebeta.delivery.screens.AccountGroupSupport.G_CARD;
import static app.gebeta.delivery.screens.AccountGroupSupport.G_EDIT;
import static app.gebeta.delivery.screens.AccountGroupSupport.G_GEAR;
import static app.gebeta.delivery.screens.AccountGroupSupport.G_HEART;
import static app.gebeta.delivery.screens.AccountGroupSupport.G_HELP;
import static app.gebeta.delivery.screens.AccountGroupSupport.G_LOGOUT;
import static app.gebeta.delivery.screens.AccountGroupSupport.G_MESSAGE;
import static app.gebeta.delivery.screens.AccountGroupSupport.G_ORDERS;
import static app.gebeta.delivery.screens.AccountGroupSupport.G_PIN;
import static app.gebeta.delivery.screens.AccountGroupSupport.G_REPORT;
import static app.gebeta.delivery.screens.AccountGroupSupport.G_TRANSLATE;
import static app.gebeta.delivery.screens.AccountGroupSupport.addRows;
import static app.gebeta.delivery.screens.AccountGroupSupport.addTiles;
import static app.gebeta.delivery.screens.AccountGroupSupport.bindAvatar;
import static app.gebeta.delivery.screens.AccountGroupSupport.iconFor;
import static app.gebeta.delivery.screens.AccountGroupSupport.styleGlassCircle;
import app.gebeta.delivery.screens.AccountGroupSupport.Row;
import app.gebeta.delivery.screens.AccountGroupSupport.Tile;

/** Port of Profile (src/screens/AccountScreens.tsx), the profile tab. */
public final class ProfileScreen extends BaseScreen implements AppStore.Listener {

    private View root;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle state) {
        return inflater.inflate(R.layout.screen_profile, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle state) {
        super.onViewCreated(view, state);
        root = view;
        ImageView settings = view.findViewById(R.id.profile_settings);
        settings.setImageDrawable(iconFor(requireContext(), G_GEAR,
                ContextCompat.getColor(requireContext(), R.color.gebeta_ink)));
        settings.setContentDescription(t("profile.settings"));
        styleGlassCircle(settings);
        settings.setOnClickListener(v -> nav().go(Screen.SETTINGS));
        view.findViewById(R.id.profile_edit).setOnClickListener(
                v -> EditProfileSheet.show(getParentFragmentManager()));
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
        Profile profile = s.getProfile();
        ClubMetrics club = s.getClubMetrics();
        Notices notices = s.getNotices();
        int onCount = 0;
        if (notices.orders) onCount++;
        if (notices.courier) onCount++;
        if (notices.picks) onCount++;
        if (notices.offers) onCount++;
        int savedTotal = s.getFavoriteRestaurantIds().size() + s.getFavoriteDishIds().size();
        int ordersCount = s.getOrders().size();
        int addressCount = s.getAddresses().size();
        int walletCount = s.getPayments().size();

        bindAvatar(root.findViewById(R.id.profile_avatar_box),
                root.findViewById(R.id.profile_avatar_initials),
                root.findViewById(R.id.profile_avatar_image), profile);
        setText(R.id.profile_name, profile.name);
        setText(R.id.profile_email, profile.email);
        setText(R.id.profile_member_since, t("profile.memberSince"));
        TextView edit = root.findViewById(R.id.profile_edit);
        edit.setText(t("profile.editProfile"));
        Drawable pencil = iconFor(requireContext(), G_EDIT,
                ContextCompat.getColor(requireContext(), R.color.gebeta_ink));
        if (pencil != null) {
            int px = Math.round(15 * getResources().getDisplayMetrics().density);
            pencil.setBounds(0, 0, px, px);
        }
        edit.setCompoundDrawablesRelative(pencil, null, null, null);
        edit.setCompoundDrawablePadding(Math.round(7 * getResources().getDisplayMetrics().density));

        setText(R.id.stat_value_delivered, String.valueOf(club.deliveredCount));
        setText(R.id.stat_label_delivered, t("profile.delivered"));
        setText(R.id.stat_value_saved, String.valueOf(savedTotal));
        setText(R.id.stat_label_saved, t("profile.saved"));
        Double avg = s.getAverageRating();
        setText(R.id.stat_value_rating, avg != null ? String.format(Locale.US, "%.1f", avg) : "—");
        setText(R.id.stat_label_rating, t("profile.yourRating"));

        renderClub(club);

        LinearLayout tiles = root.findViewById(R.id.profile_tiles);
        addTiles(requireContext(), tiles,
                new Tile(G_ORDERS, t("nav.orders"), t("profile.ordersTotal", ordersCount),
                        () -> nav().go(Screen.HISTORY)),
                new Tile(G_HEART, t("nav.saved"),
                        T.plural(requireContext(), "profile.savedOne", "profile.savedCount", savedTotal),
                        () -> nav().switchTab(Screen.FAVORITES)),
                new Tile(G_PIN, t("profile.addresses"),
                        T.plural(requireContext(), "profile.addressOne", "profile.addressesCount", addressCount),
                        () -> nav().go(Screen.SAVED_ADDRESSES)),
                new Tile(G_CARD, t("profile.wallet"),
                        T.plural(requireContext(), "profile.walletOne", "profile.walletCount", walletCount),
                        () -> nav().go(Screen.SAVED_PAYMENTS)));

        setText(R.id.profile_prefs_label, t("profile.preferences"));
        LinearLayout prefs = root.findViewById(R.id.profile_prefs_list);
        prefs.removeAllViews();
        addRows(requireContext(), prefs,
                new Row(G_BELL, "butter", t("profile.notifications"))
                        .value(t("profile.noticesOn", onCount))
                        .onClick(() -> nav().go(Screen.NOTIFICATIONS)),
                new Row(G_TRANSLATE, "cobalt", t("profile.language"))
                        .value(s.getLanguageMeta().name)
                        .onClick(() -> nav().go(Screen.LANGUAGE)),
                new Row(G_GEAR, "ink", t("profile.settings"))
                        .onClick(() -> nav().go(Screen.SETTINGS)));

        setText(R.id.profile_support_label, t("profile.support"));
        LinearLayout support = root.findViewById(R.id.profile_support_list);
        support.removeAllViews();
        addRows(requireContext(), support,
                new Row(G_HELP, "cobalt", t("profile.helpCenter"))
                        .onClick(() -> nav().go(Screen.HELP)),
                new Row(G_MESSAGE, "butter", t("profile.chatWithUs"))
                        .detail(t("profile.chatRepliesIn"))
                        .onClick(() -> {
                            s.openChat("general", null);
                            nav().go(Screen.CHAT);
                        }),
                new Row(G_REPORT, "tomato", t("profile.reportIssue"))
                        .onClick(() -> nav().go(Screen.REPORT)));

        LinearLayout signOut = root.findViewById(R.id.profile_signout_list);
        signOut.removeAllViews();
        addRows(requireContext(), signOut,
                new Row(G_LOGOUT, "tomato", t("profile.signOut"))
                        .danger()
                        .onClick(this::confirmSignOut));

        setText(R.id.profile_version, t("app.versionAndroid"));
    }

    private void renderClub(ClubMetrics club) {
        setText(R.id.club_name, t("profile.clubName"));
        setText(R.id.club_tier, tierLabel(club.tier));
        setText(R.id.club_saved, BaseScreen.money(club.savedTotal) + " " + t("profile.clubSaved"));
        setText(R.id.club_subtitle, t("profile.clubSubtitle"));

        int pct = Math.max(0, Math.min(100, club.progressPct));
        View fill = root.findViewById(R.id.club_progress_fill);
        View rest = root.findViewById(R.id.club_progress_rest);
        fill.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, pct));
        rest.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 100 - pct));

        String foot = club.nextTier != null
                ? T.get(requireContext(), "profile.clubProgress", club.deliveredCount, club.targetOrders,
                tierLabel(club.nextTier))
                : t("profile.clubMaxTier");
        setText(R.id.club_next, foot);
        // No membership number is stored yet, so the line is hidden instead of showing a fake one.
        root.findViewById(R.id.club_number).setVisibility(View.GONE);
    }

    private String tierLabel(String tier) {
        if ("Platinum".equals(tier)) return t("club.platinum");
        if ("Gold".equals(tier)) return t("club.gold");
        return t("club.silver");
    }

    /** Port of signOut confirm: store clears the bag and goes to welcome, the navigator follows. */
    private void confirmSignOut() {
        final MainActivity host = main();
        store().confirm(new DialogSpec(
                "profile.signOutTitle",
                "profile.signOutMessage",
                new Object[0],
                "profile.signOut",
                true,
                () -> {
                    store().signOut();
                    host.nav().resetTo(Screen.WELCOME);
                }));
    }

    private void setText(int id, String text) {
        ((TextView) root.findViewById(id)).setText(text);
    }
}
