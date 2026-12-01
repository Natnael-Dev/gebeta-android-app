package app.gebeta.delivery.screens;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.card.MaterialCardView;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.Address;
import app.gebeta.delivery.data.Catalog;
import app.gebeta.delivery.domain.Dish;
import app.gebeta.delivery.domain.Order;
import app.gebeta.delivery.domain.Orders;
import app.gebeta.delivery.domain.Profile;
import app.gebeta.delivery.domain.Restaurant;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * Port of src/screens/HomeScreen.tsx. A tab screen; MainActivity draws the tab bar. The filters
 * sheet belongs to Discovery and is stubbed with a dialog here.
 */
public class HomeScreen extends BaseScreen implements AppStore.Listener {

    private static final long TICK_MS = 1000L;
    private static final int COLOR_INK = 0xFF15140F;
    private static final int COLOR_PAPER = 0xFFFFFDF8;
    private static final int COLOR_TOMATO = 0xFFFF4423;
    private static final int COLOR_GREEN = 0xFF1FA45A;
    private static final int COLOR_BUTTER = 0xFFF5D547;
    private static final int COLOR_HAIR = 0x2415140F;
    private static final int COLOR_MEDIA = 0xFFE7E1D2;
    private static final int POPULAR_COUNT = 5;
    private static final int FAST_MAX_MINUTES = 25;

    /** Marquee pairs from the React Marquee call: Amharic, English. */
    private static final String[][] MARQUEE = {
            {"በያይነቱ", "Beyaynetu"},
            {"ዶሮ ወጥ", "Doro wot"},
            {"ክትፎ", "Kitfo"},
            {"ጥብስ", "Tibs"},
            {"ሽሮ", "Shiro"},
            {"ቡና", "Buna"},
            {"ራመን", "Ramen"},
            {"ፒዛ", "Pizza"},
    };

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!isAdded()) {
                return;
            }
            renderLive();
            handler.postDelayed(this, TICK_MS);
        }
    };

    private View root;
    private TextView addressLabel;
    private TextView addressLine;
    private TextView avatar;
    private TextView greeting;
    private TextView hero1;
    private TextView hero2;
    private TextView searchText;
    private View live;
    private View livePulse;
    private TextView liveEta;
    private TextView liveStage;
    private ImageView liveThumb;
    private View[] liveSegments;
    private LinearLayout cuisineRow;
    private LinearLayout popularRow;
    private LinearLayout quickList;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle saved) {
        return inflater.inflate(R.layout.screen_home, container, false);
    }

    @Override
    public void onViewCreated(View v, Bundle saved) {
        super.onViewCreated(v, saved);
        root = v;
        Context ctx = requireContext();

        v.findViewById(R.id.home_address).setOnClickListener(x -> nav().go(Screen.SAVED_ADDRESSES));
        addressLabel = v.findViewById(R.id.home_address_label);
        addressLine = v.findViewById(R.id.home_address_line);

        avatar = v.findViewById(R.id.home_avatar);
        avatar.setOnClickListener(x -> openTab(Screen.PROFILE));

        greeting = v.findViewById(R.id.home_greeting);
        hero1 = v.findViewById(R.id.home_hero1);
        hero2 = v.findViewById(R.id.home_hero2);
        hero1.setText(t("home.heroLine1"));
        hero2.setText(t("home.heroLine2"));

        searchText = v.findViewById(R.id.home_search_text);
        searchText.setText(t("home.searchPlaceholder"));
        v.findViewById(R.id.home_search_open).setOnClickListener(x -> openExplore(null, true));

        TextView filter = v.findViewById(R.id.home_filter);
        filter.setContentDescription(t("explore.filters"));
        filter.setOnClickListener(x -> showFiltersStub(ctx));

        live = v.findViewById(R.id.home_live);
        livePulse = v.findViewById(R.id.home_live_pulse);
        liveEta = v.findViewById(R.id.home_live_eta);
        liveStage = v.findViewById(R.id.home_live_stage);
        liveThumb = v.findViewById(R.id.home_live_thumb);
        liveSegments = new View[] {
                v.findViewById(R.id.home_live_seg0), v.findViewById(R.id.home_live_seg1),
                v.findViewById(R.id.home_live_seg2), v.findViewById(R.id.home_live_seg3)};
        live.setOnClickListener(x -> openActiveOrder());

        TextView marquee = v.findViewById(R.id.home_marquee);
        marquee.setText(marqueeText());

        cuisineRow = v.findViewById(R.id.home_cuisine_row);
        buildCuisineRail(ctx);

        setupFeature(v, R.id.home_gursha, R.id.home_gursha_img, R.id.home_gursha_kicker,
                R.id.home_gursha_headline, R.id.home_gursha_meta, R.id.home_gursha_arrow,
                R.id.home_gursha_title, R.id.home_gursha_detail,
                Catalog.CAMPAIGN_ETHIOPIAN, "home.gurshaTitle", "home.gurshaDetail",
                "home.editorsPick", "home.gurshaHeadline",
                "A shared injera platter with doro wot, misir, gomen, shiro and tibs",
                "gursha", "Gursha House · 20–30 ");
        setupFeature(v, R.id.home_heat, R.id.home_heat_img, R.id.home_heat_kicker,
                R.id.home_heat_headline, R.id.home_heat_meta, R.id.home_heat_arrow,
                R.id.home_heat_title, R.id.home_heat_detail,
                Catalog.CAMPAIGN_HEAT, "home.heatTitle", "home.heatDetail",
                "home.fromGrill", "home.heatHeadline",
                "Colorful plates of grilled chicken, noodles and salad",
                "smoke", "Smoke & Salt · 30–45 ");

        ((TextView) v.findViewById(R.id.home_popular_title)).setText(t("home.popularNearby"));
        Button seeAll = v.findViewById(R.id.home_see_all);
        seeAll.setText(t("common.seeAll"));
        seeAll.setOnClickListener(x -> openExplore(null, false));
        popularRow = v.findViewById(R.id.home_popular_row);

        ((TextView) v.findViewById(R.id.home_fast_title)).setText(t("home.fastFresh"));
        ((TextView) v.findViewById(R.id.home_fast_detail)).setText(t("home.fastFreshDetail"));
        quickList = v.findViewById(R.id.home_quick_list);
        buildQuickList(ctx);
    }

    @Override
    public void onStart() {
        super.onStart();
        store().addListener(this);
        TextView marquee = root.findViewById(R.id.home_marquee);
        marquee.setSelected(true);
        render();
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    @Override
    public void onStop() {
        handler.removeCallbacks(tick);
        store().removeListener(this);
        super.onStop();
    }

    @Override
    public void onStateChanged() {
        if (isAdded()) {
            render();
        }
    }

    private void render() {
        if (!isAdded() || root == null) {
            return;
        }
        Context ctx = requireContext();
        AppStore s = store();
        Address addr = s.getAddress();
        Profile p = s.getProfile();

        String label = addr == null ? "" : AuthGroupSupport.addressLabel(ctx, addr.label);
        ((TextView) root.findViewById(R.id.home_address_label))
                .setText(t("home.deliverTo") + " · " + label);
        addressLine.setText(addr == null ? "" : addr.line1);

        String ini = AuthGroupSupport.initials(p.name);
        avatar.setText(ini);
        avatar.setContentDescription(ini + " · " + t("nav.profile"));
        avatar.setBackground(AuthGroupSupport.shape(COLOR_BUTTER, AuthGroupSupport.dp(ctx, 999f), 0, 0));

        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greetKey = hour < 12 ? "home.morning" : hour < 18 ? "home.afternoon" : "home.evening";
        greeting.setText(t(greetKey) + ", " + AuthGroupSupport.firstName(p.name));

        renderLive();
        renderPopular(ctx, s);
    }

    /** The compact live order card (port of LiveOrder compact). Hidden without an active order. */
    private void renderLive() {
        if (!isAdded() || root == null) {
            return;
        }
        AppStore s = store();
        Order o = s.getActiveOrder();
        AuthGroupSupport.setShown(live, o != null);
        if (o == null) {
            return;
        }
        int st = s.stageOf(o);
        double elapsed = s.elapsedOf(o);
        Restaurant r = Catalog.findRestaurant(o.restaurantId);
        int mins = Orders.computeOrderEtaMinutes(o, r.getMinuteMin(), r.getMinuteMax(), elapsed);

        String eta;
        if (st >= 4) {
            eta = t("status.delivered");
        } else if (o.deliveryOption != null && o.deliveryOption == 2 && o.scheduleTime != null) {
            eta = t("tracking.scheduledFor", o.scheduleTime);
        } else {
            eta = t("tracking.arrivingIn") + " " + mins + " " + t("common.min");
        }
        liveEta.setText(eta);
        liveStage.setText(st >= 4 ? t("tracking.rateOrder") : stageTitle(st));

        livePulse.setBackground(AuthGroupSupport.shape(st >= 4 ? COLOR_GREEN : COLOR_TOMATO,
                AuthGroupSupport.dp(requireContext(), 999f), 0, 0));

        if (!o.items.isEmpty()) {
            String thumb = Catalog.thumbOf(o.items.get(0).getDishId());
            if (thumb == null || thumb.isEmpty()) {
                thumb = AuthGroupSupport.pick(o.items.get(0).getThumb(), o.items.get(0).getImage());
            }
            AuthGroupSupport.setImage(liveThumb, thumb);
        }

        for (int i = 0; i < liveSegments.length; i++) {
            int color = st > i ? COLOR_PAPER : st == i ? COLOR_TOMATO : 0x33FFFDF8;
            liveSegments[i].setBackground(AuthGroupSupport.shape(color,
                    AuthGroupSupport.dp(requireContext(), 2f), 0, 0));
        }
    }

    /** stageCopy in Shared.tsx, titles only. */
    private String stageTitle(int stage) {
        switch (stage) {
            case 0:
                return t("stage.confirmedTitle");
            case 1:
                return t("stage.preparingTitle");
            case 2:
                return t("stage.onWayTitle");
            case 3:
                return t("stage.nearTitle");
            default:
                return t("stage.deliveredTitle");
        }
    }

    private void openActiveOrder() {
        Order o = store().getActiveOrder();
        if (o == null) {
            return;
        }
        store().setTrackingId(o.id);
        nav().go(Screen.TRACKING);
    }

    /** React Marquee: local word in bold ink, English in small muted caps, a tomato sparkle between items. */
    private static CharSequence marqueeText() {
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder();
        for (String[] pair : MARQUEE) {
            int start = sb.length();
            sb.append(pair[0]);
            sb.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), start, sb.length(),
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.append(" ");
            int enStart = sb.length();
            sb.append(pair[1].toUpperCase(java.util.Locale.ROOT));
            sb.setSpan(new android.text.style.AbsoluteSizeSpan(10, true), enStart, sb.length(),
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.append("     ");
            int sparkle = sb.length();
            sb.append("✦");
            sb.setSpan(new android.text.style.ForegroundColorSpan(0xFFFF4423), sparkle, sb.length(),
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.append("     ");
        }
        return sb;
    }

    /** One circular photo per cuisine, from the first restaurant that serves it. */
    private void buildCuisineRail(Context ctx) {
        cuisineRow.removeAllViews();
        List<String> cuisines = Catalog.CUISINES.subList(1, Catalog.CUISINES.size());
        for (String cuisine : cuisines) {
            Restaurant r = firstWithCuisine(cuisine);
            if (r == null) {
                continue;
            }
            String image = r.getImage();
            if (!r.getMenu().isEmpty()) {
                Dish first = r.getMenu().get(0);
                image = AuthGroupSupport.pick(first.getThumb(), first.getImage());
            }

            LinearLayout item = new LinearLayout(ctx);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setClickable(true);
            item.setFocusable(true);
            item.setOnClickListener(x -> openExplore(cuisine, false));

            MaterialCardView circle = new MaterialCardView(ctx);
            circle.setRadius(AuthGroupSupport.dp(ctx, 33f));
            circle.setCardElevation(AuthGroupSupport.dp(ctx, 2f));
            circle.setStrokeWidth(AuthGroupSupport.dpi(ctx, 3f));
            circle.setStrokeColor(COLOR_PAPER);
            ImageView img = new ImageView(ctx);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setContentDescription(AuthGroupSupport.cuisineLabel(ctx, cuisine));
            AuthGroupSupport.setImage(img, image);
            circle.addView(img, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            int size = AuthGroupSupport.dpi(ctx, 66f);
            item.addView(circle, new LinearLayout.LayoutParams(size, size));

            TextView label = new TextView(ctx);
            label.setText(AuthGroupSupport.cuisineLabel(ctx, cuisine));
            label.setTextColor(COLOR_INK);
            label.setTextSize(13f);
            label.setGravity(Gravity.CENTER);
            label.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.space_grotesk_semibold));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    size, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = AuthGroupSupport.dpi(ctx, 8f);
            item.addView(label, lp);

            LinearLayout.LayoutParams itemLp = new LinearLayout.LayoutParams(
                    size, LinearLayout.LayoutParams.WRAP_CONTENT);
            itemLp.setMarginEnd(AuthGroupSupport.dpi(ctx, 14f));
            cuisineRow.addView(item, itemLp);
        }
    }

    private static Restaurant firstWithCuisine(String cuisine) {
        for (Restaurant r : Catalog.RESTAURANTS) {
            if (cuisine.equals(r.getCuisine())) {
                return r;
            }
        }
        return null;
    }

    /** Gursha editor's pick and Smoke and Salt feature cards: photo, caption and tap target. */
    private void setupFeature(View v, int cardId, int imgId, int kickerId, int headlineId,
                              int metaId, int arrowId, int titleId, int detailId,
                              String image, String titleKey, String detailKey, String kickerKey,
                              String headlineKey, String alt, String restaurantId, String metaPrefix) {
        Context ctx = requireContext();
        ((TextView) v.findViewById(titleId)).setText(t(titleKey));
        ((TextView) v.findViewById(detailId)).setText(t(detailKey));

        ImageView img = v.findViewById(imgId);
        img.setContentDescription(alt);
        AuthGroupSupport.setImage(img, image);

        ((TextView) v.findViewById(kickerId)).setText(t(kickerKey));
        ((TextView) v.findViewById(headlineId)).setText(t(headlineKey));
        ((TextView) v.findViewById(metaId)).setText(metaPrefix + t("common.min")
                + (restaurantId.equals("gursha")
                ? " · " + t("common.freeDelivery") : ""));

        TextView arrow = v.findViewById(arrowId);
        arrow.setBackground(AuthGroupSupport.shape(COLOR_BUTTER, AuthGroupSupport.dp(ctx, 999f), 0, 0));

        MaterialCardView card = v.findViewById(cardId);
        card.setOnClickListener(x -> openRestaurant(restaurantId));
    }

    /** Popular nearby: the first restaurants, with the live favourite state. */
    private void renderPopular(Context ctx, AppStore s) {
        popularRow.removeAllViews();
        List<String> favs = s.getFavoriteRestaurantIds();
        int count = Math.min(POPULAR_COUNT, Catalog.RESTAURANTS.size());
        for (int i = 0; i < count; i++) {
            Restaurant r = Catalog.RESTAURANTS.get(i);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    AuthGroupSupport.dpi(ctx, 252f), LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(AuthGroupSupport.dpi(ctx, 14f));
            popularRow.addView(buildRestaurantCard(ctx, r, favs.contains(r.getId())), lp);
        }
    }

    private View buildRestaurantCard(Context ctx, Restaurant r, boolean fav) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(x -> openRestaurant(r.getId()));

        FrameLayout media = new FrameLayout(ctx);
        MaterialCardView mediaCard = new MaterialCardView(ctx);
        mediaCard.setRadius(AuthGroupSupport.dp(ctx, 26f));
        mediaCard.setCardElevation(0f);
        mediaCard.setStrokeWidth(0);
        ImageView img = new ImageView(ctx);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        img.setContentDescription(r.getName());
        AuthGroupSupport.setImage(img, AuthGroupSupport.pick(r.getThumb(), r.getImage()));
        mediaCard.addView(img, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        media.addView(mediaCard, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, AuthGroupSupport.dpi(ctx, 204f)));

        TextView chip = new TextView(ctx);
        String chipText = r.getFee() != 0
                ? AuthGroupSupport.money(r.getFee()) + " " + t("costs.delivery").toLowerCase(Locale.ROOT)
                : t("common.freeDelivery");
        chip.setText(chipText);
        chip.setTextSize(11f);
        chip.setTextColor(COLOR_INK);
        int chipPadH = AuthGroupSupport.dpi(ctx, 11f);
        int chipPadV = AuthGroupSupport.dpi(ctx, 6f);
        chip.setPadding(chipPadH, chipPadV, chipPadH, chipPadV);
        chip.setBackground(AuthGroupSupport.shape(0xEBFFFDF8, AuthGroupSupport.dp(ctx, 999f),
                COLOR_HAIR, AuthGroupSupport.dpi(ctx, 1f)));
        FrameLayout.LayoutParams chipLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.START);
        int inset = AuthGroupSupport.dpi(ctx, 10f);
        chipLp.setMargins(inset, inset, inset, inset);
        media.addView(chip, chipLp);

        TextView favButton = new TextView(ctx);
        favButton.setText(fav ? "♥" : "♡");
        favButton.setTextSize(18f);
        favButton.setTextColor(fav ? COLOR_TOMATO : COLOR_INK);
        favButton.setGravity(Gravity.CENTER);
        favButton.setClickable(true);
        favButton.setFocusable(true);
        favButton.setBackground(AuthGroupSupport.shape(0xEBFFFDF8, AuthGroupSupport.dp(ctx, 999f),
                COLOR_HAIR, AuthGroupSupport.dpi(ctx, 1f)));
        favButton.setContentDescription(fav
                ? t("favorites.remove", r.getName())
                : t("favorites.save", r.getName()));
        favButton.setOnClickListener(x -> store().toggleFavoriteRestaurant(r.getId()));
        int fab = AuthGroupSupport.dpi(ctx, 44f);
        FrameLayout.LayoutParams favLp = new FrameLayout.LayoutParams(fab, fab, Gravity.TOP | Gravity.END);
        favLp.setMargins(0, AuthGroupSupport.dpi(ctx, 6f), AuthGroupSupport.dpi(ctx, 6f), 0);
        media.addView(favButton, favLp);
        card.addView(media);

        LinearLayout meta = new LinearLayout(ctx);
        meta.setOrientation(LinearLayout.HORIZONTAL);
        meta.setGravity(Gravity.TOP);
        LinearLayout.LayoutParams metaLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        metaLp.topMargin = AuthGroupSupport.dpi(ctx, 12f);
        card.addView(meta, metaLp);

        LinearLayout names = new LinearLayout(ctx);
        names.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(ctx);
        name.setText(r.getName());
        name.setTextSize(17f);
        name.setTextColor(COLOR_INK);
        name.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        TextView type = new TextView(ctx);
        type.setText(r.getType());
        type.setTextSize(12.5f);
        type.setTextColor(0xFF625E54);
        LinearLayout.LayoutParams typeLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        typeLp.topMargin = AuthGroupSupport.dpi(ctx, 3f);
        names.addView(name);
        names.addView(type, typeLp);
        meta.addView(names, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView rating = new TextView(ctx);
        rating.setText("★ " + formatNumber(r.getRating()));
        rating.setTextSize(12f);
        rating.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        rating.setTextColor(COLOR_INK);
        int rp = AuthGroupSupport.dpi(ctx, 9f);
        int rv = AuthGroupSupport.dpi(ctx, 5f);
        rating.setPadding(rp, rv, rp, rv);
        rating.setBackground(AuthGroupSupport.shape(0x0F15140F, AuthGroupSupport.dp(ctx, 999f), 0, 0));
        meta.addView(rating, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView time = new TextView(ctx);
        time.setText(r.getMinuteMin() + "–" + r.getMinuteMax() + " " + t("common.min")
                + "  ·  " + AuthGroupSupport.priceTierLabel(ctx, r.getPrice()));
        time.setTextSize(12f);
        time.setTextColor(0xFF625E54);
        LinearLayout.LayoutParams timeLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        timeLp.topMargin = AuthGroupSupport.dpi(ctx, 6f);
        card.addView(time, timeLp);

        return card;
    }

    /** Fast and fresh: restaurants that deliver within 25 minutes, one row each. */
    private void buildQuickList(Context ctx) {
        quickList.removeAllViews();
        boolean first = true;
        for (Restaurant r : Catalog.RESTAURANTS) {
            if (r.getMinuteMax() > FAST_MAX_MINUTES) {
                continue;
            }
            if (!first) {
                View divider = new View(ctx);
                divider.setBackgroundColor(COLOR_HAIR);
                quickList.addView(divider, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, AuthGroupSupport.dpi(ctx, 1f)));
            }
            first = false;

            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int pad = AuthGroupSupport.dpi(ctx, 12f);
            int padH = AuthGroupSupport.dpi(ctx, 14f);
            row.setPadding(padH, pad, padH, pad);
            row.setClickable(true);
            row.setFocusable(true);
            row.setOnClickListener(x -> openRestaurant(r.getId()));

            MaterialCardView thumbCard = new MaterialCardView(ctx);
            thumbCard.setRadius(AuthGroupSupport.dp(ctx, 15f));
            thumbCard.setCardElevation(0f);
            thumbCard.setStrokeWidth(0);
            ImageView thumb = new ImageView(ctx);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            AuthGroupSupport.setImage(thumb, AuthGroupSupport.pick(r.getThumb(), r.getImage()));
            thumbCard.addView(thumb, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            int size = AuthGroupSupport.dpi(ctx, 54f);
            row.addView(thumbCard, new LinearLayout.LayoutParams(size, size));

            LinearLayout texts = new LinearLayout(ctx);
            texts.setOrientation(LinearLayout.VERTICAL);
            TextView name = new TextView(ctx);
            name.setText(r.getName());
            name.setTextSize(14.5f);
            name.setTextColor(COLOR_INK);
            name.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            TextView type = new TextView(ctx);
            type.setText(r.getType());
            type.setTextSize(12f);
            type.setTextColor(0xFF625E54);
            texts.addView(name);
            texts.addView(type);
            LinearLayout.LayoutParams textsLp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            textsLp.setMarginStart(AuthGroupSupport.dpi(ctx, 12f));
            row.addView(texts, textsLp);

            LinearLayout timeBox = new LinearLayout(ctx);
            timeBox.setOrientation(LinearLayout.VERTICAL);
            timeBox.setGravity(Gravity.END);
            TextView minutes = new TextView(ctx);
            minutes.setText(r.getMinuteMin() + "–" + r.getMinuteMax());
            minutes.setTextSize(17f);
            minutes.setTextColor(COLOR_INK);
            minutes.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            minutes.setGravity(Gravity.END);
            TextView unit = new TextView(ctx);
            unit.setText(t("common.min"));
            unit.setTextSize(10f);
            unit.setTextColor(0xFF625E54);
            unit.setGravity(Gravity.END);
            timeBox.addView(minutes);
            timeBox.addView(unit);
            row.addView(timeBox, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            quickList.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
    }

    /** Opens a restaurant, in the store and on screen (React openRestaurant). */
    private void openRestaurant(String id) {
        store().openRestaurant(id);
        nav().go(Screen.RESTAURANT);
    }

    /** Opens the explore tab (React openExplore). A null cuisine means All. */
    private void openExplore(String cuisine, boolean focus) {
        store().openExplore(cuisine, focus);
        nav().switchTab(Screen.EXPLORE);
    }

    /** React a.tab(): the store clears explore focus for explore, then the tab is shown. */
    private void openTab(String id) {
        store().tab(id);
        nav().switchTab(id);
    }

    /** Stub: the filters sheet is provided by Discovery. Recorded as a gap in the report. */
    private void showFiltersStub(Context ctx) {
        new AlertDialog.Builder(ctx)
                .setTitle(t("explore.filters"))
                .setMessage("Filters are provided by Discovery. Not ported in this screen yet.")
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private static String formatNumber(double v) {
        if (v == Math.rint(v)) {
            return String.valueOf((long) v);
        }
        return String.valueOf(v);
    }
}
