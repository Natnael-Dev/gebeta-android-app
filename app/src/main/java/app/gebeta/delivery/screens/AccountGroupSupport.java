package app.gebeta.delivery.screens;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import app.gebeta.delivery.MainActivity;
import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.Address;
import app.gebeta.delivery.domain.Draft;
import app.gebeta.delivery.domain.Profile;
import app.gebeta.delivery.i18n.T;
import app.gebeta.delivery.nav.Navigator;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * Helpers shared by the account screens (AccountGroup). Keeps the row/tile/avatar/topbar views,
 * money and initials formatting, the one-shot location fix, local notifications and image
 * compression for the profile photo.
 */
public final class AccountGroupSupport {

    // Text glyphs stand in for React's icon registry (no Android icon drawables exist yet).
    public static final String G_BACK = "←";
    public static final String G_CHEVRON = "›";
    public static final String G_CLOSE = "✕";
    public static final String G_CHECK = "✓";
    public static final String G_PLUS = "+";
    public static final String G_EDIT = "✎";
    public static final String G_GEAR = "⚙";
    public static final String G_ORDERS = "≡";
    public static final String G_HEART = "♥";
    public static final String G_PIN = "⌖";
    public static final String G_CARD = "▭";
    public static final String G_BELL = "♪";
    public static final String G_TRANSLATE = "Aa";
    public static final String G_HELP = "?";
    public static final String G_MESSAGE = "✉";
    public static final String G_REPORT = "!";
    public static final String G_LOGOUT = "⎋";
    public static final String G_USER = "◉";
    public static final String G_SPARKLE = "✦";
    public static final String G_GIFT = "❀";
    public static final String G_LOCATE = "◎";
    public static final String G_PHONE = "☏";
    /** Fill-weight address icons (React SavedAddresses uses weight fill). Keys, not drawn text. */
    public static final String G_HOME_FILL = "home_fill";
    public static final String G_BAG_FILL = "bag_fill";
    public static final String G_PIN_FILL = "pin_fill";
    public static final String G_SEARCH = "⌕";

    static final String CHANNEL_ID = "gebeta_notices";
    static final long LOCATION_MAX_AGE_MS = 120_000L;
    static final long LOCATION_TIMEOUT_MS = 10_000L;

    private AccountGroupSupport() {
    }

    // ==== Formatting ========================================================================

    /** Port of the React FAQ list (i18n.ts getLocalizedFaqs): pairs of [question, answer]. */
    public static String[][] faqs(Context ctx) {
        String[][] out = new String[5][2];
        for (int i = 0; i < 5; i++) {
            out[i][0] = T.get(ctx, "faq.q" + (i + 1));
            out[i][1] = T.get(ctx, "faq.a" + (i + 1));
        }
        return out;
    }

    public static Address copyAddress(Address a, String label, String line1, String line2,
                                      String apt, String instructions) {
        return new Address(a.id, label, line1, line2, apt, instructions);
    }

    /** Draft with a new address; keeps returnTo and isNew. */
    public static Draft withDraftAddress(Draft d, Address next) {
        return new Draft(next, d.returnTo, d.isNew);
    }

    public static int drawableId(Context ctx, String name) {
        if (name == null || name.isEmpty()) return 0;
        return ctx.getResources().getIdentifier(name, "drawable", ctx.getPackageName());
    }

    // ==== Layout helpers ====================================================================

    static GradientDrawable shape(Context ctx, int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(color);
        d.setCornerRadius(BaseScreen.dp(ctx, radiusDp));
        return d;
    }

    static GradientDrawable oval(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        return d;
    }

    /**
     * React .sheet: paper at 94 percent with 34dp top corners, replacing the Material surface.
     * Call from onStart, after the dialog has been shown.
     */
    static void applySheetPaper(android.app.Dialog dialog, Context ctx) {
        View sheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
        if (sheet == null) {
            return;
        }
        float r = 34f * ctx.getResources().getDisplayMetrics().density;
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(0xF0F8F5EC);
        d.setCornerRadii(new float[] {r, r, r, r, 0, 0, 0, 0});
        sheet.setBackground(d);
    }

    static int color(Context ctx, int res) {
        return ContextCompat.getColor(ctx, res);
    }

    /** Glass circle style: paper fill with a hairline, as in shell.css .glass-circle. */
    public static void styleGlassCircle(View v) {
        Context ctx = v.getContext();
        GradientDrawable d = oval(color(ctx, R.color.gebeta_paper));
        d.setStroke(BaseScreen.dp(ctx, 1), color(ctx, R.color.gebeta_hair_2));
        v.setBackground(d);
    }

    /** Topbar from React Header(): back button, centred title, spacer. Root is the included view. */
    public static void bindTopbar(View root, String title, boolean rtl, Runnable onBack) {
        ImageView back = root.findViewById(R.id.topbar_back);
        TextView titleView = root.findViewById(R.id.topbar_title);
        back.setRotation(rtl ? 180f : 0f);
        back.setContentDescription(T.get(root.getContext(), "common.back"));
        styleGlassCircle(back);
        back.setOnClickListener(v -> onBack.run());
        titleView.setText(title);
    }

    /** One row of a card list (React Row). Built from item_account_row.xml. */
    public static final class Row {
        final String glyph;
        final String tone;
        final String title;
        String detail;
        String value;
        String action;
        Runnable onClick;
        Runnable onAction;
        boolean danger;
        boolean chevron = true;
        boolean hasToggle;
        boolean toggleOn;
        boolean hasRadio;
        boolean radioOn;
        String logo;

        /** glyph null means no icon box. tone: tomato, cobalt, butter, ink or null. */
        public Row(String glyph, String tone, String title) {
            this.glyph = glyph;
            this.tone = tone;
            this.title = title;
        }

        public Row detail(String d) {
            this.detail = d;
            return this;
        }

        public Row value(String v) {
            this.value = v;
            return this;
        }

        public Row action(String label, Runnable r) {
            this.action = label;
            this.onAction = r;
            return this;
        }

        public Row danger() {
            this.danger = true;
            this.chevron = false;
            return this;
        }

        /** Rows that are whole-row selectors without a disclosure chevron (React .select-row). */
        public Row noChevron() {
            this.chevron = false;
            return this;
        }

        public Row toggle(boolean on) {
            this.hasToggle = true;
            this.toggleOn = on;
            this.chevron = false;
            return this;
        }

        public Row radio(boolean on) {
            this.hasRadio = true;
            this.radioOn = on;
            this.chevron = false;
            return this;
        }

        public Row onClick(Runnable r) {
            this.onClick = r;
            return this;
        }

        /** Payment brand key (PaymentMethod.logo); replaces the icon tile, as React's row-logo does. */
        public Row logo(String brandKey) {
            this.logo = brandKey;
            return this;
        }
    }

    /** Appends rows to a card list, with a hairline between rows (React .row + .row::before). */
    public static void addRows(Context ctx, LinearLayout list, Row... rows) {
        LayoutInflater inflater = LayoutInflater.from(ctx);
        for (Row r : rows) {
            if (list.getChildCount() > 0) {
                View divider = new View(ctx);
                divider.setBackgroundColor(color(ctx, R.color.gebeta_hair));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, BaseScreen.dp(ctx, 1));
                lp.setMarginStart(BaseScreen.dp(ctx, 62));
                list.addView(divider, lp);
            }
            View row = inflater.inflate(R.layout.item_account_row, list, false);
            bindRow(ctx, row, r);
            list.addView(row);
        }
    }

    private static void bindRow(Context ctx, View v, Row r) {
        FrameLayout box = v.findViewById(R.id.row_icon_box);
        ImageView icon = v.findViewById(R.id.row_icon);
        TextView title = v.findViewById(R.id.row_title);
        TextView detail = v.findViewById(R.id.row_detail);
        TextView value = v.findViewById(R.id.row_value);
        TextView action = v.findViewById(R.id.row_action);
        TextView radio = v.findViewById(R.id.row_radio);
        FrameLayout toggle = v.findViewById(R.id.row_switch);
        ImageView chevron = v.findViewById(R.id.row_chevron);

        TextView logoText = v.findViewById(R.id.row_logo_text);
        String brand = brandText(r.logo);
        if (brand != null) {
            box.setVisibility(View.VISIBLE);
            GradientDrawable white = shape(ctx, Color.WHITE, 11);
            white.setStroke(BaseScreen.dp(ctx, 1), color(ctx, R.color.gebeta_hair_2));
            box.setBackground(white);
            icon.setVisibility(View.GONE);
            logoText.setText(brand);
            logoText.setVisibility(View.VISIBLE);
        } else if (r.glyph != null) {
            box.setVisibility(View.VISIBLE);
            box.setBackground(iconBackground(ctx, r.tone));
            icon.setVisibility(View.VISIBLE);
            logoText.setVisibility(View.GONE);
            // React Row uses the fill weight whenever a tone is set.
            icon.setImageDrawable(iconFor(ctx, r.glyph, iconTextColor(ctx, r.tone), r.tone != null));
        } else {
            box.setVisibility(View.GONE);
        }

        title.setText(r.title);
        title.setTextColor(color(ctx, r.danger ? R.color.gebeta_tomato_ink : R.color.gebeta_ink));

        if (r.detail != null) {
            detail.setText(r.detail);
            detail.setPadding(0, BaseScreen.dp(ctx, 2), 0, 0);
            detail.setVisibility(View.VISIBLE);
        } else {
            detail.setVisibility(View.GONE);
        }

        if (r.value != null) {
            value.setText(r.value);
            value.setVisibility(View.VISIBLE);
        } else {
            value.setVisibility(View.GONE);
        }

        if (r.action != null) {
            action.setText(r.action);
            action.setVisibility(View.VISIBLE);
            action.setOnClickListener(x -> {
                if (r.onAction != null) r.onAction.run();
            });
        } else {
            action.setVisibility(View.GONE);
        }

        if (r.hasRadio) {
            radio.setVisibility(View.VISIBLE);
            radio.setText("");
            Drawable check = r.radioOn ? iconFor(ctx, G_CHECK, color(ctx, R.color.white)) : null;
            if (check != null) {
                int s12 = BaseScreen.dp(ctx, 12);
                check.setBounds(0, 0, s12, s12);
            }
            radio.setCompoundDrawables(check, null, null, null);
            GradientDrawable d = oval(r.radioOn ? color(ctx, R.color.gebeta_ink) : color(ctx, R.color.gebeta_paper));
            if (!r.radioOn) {
                d.setStroke(BaseScreen.dp(ctx, 1), color(ctx, R.color.gebeta_hair_2));
            }
            radio.setBackground(d);
        } else {
            radio.setVisibility(View.GONE);
        }

        if (r.hasToggle) {
            // React .switch: 51x31 track, cobalt when on, 14% ink when off; knob travels 20dp.
            toggle.setVisibility(View.VISIBLE);
            toggle.setBackground(shape(ctx,
                    r.toggleOn ? color(ctx, R.color.gebeta_cobalt) : Color.argb(36, 21, 20, 15), 999));
            toggle.findViewById(R.id.row_switch_knob).setTranslationX(r.toggleOn ? BaseScreen.dp(ctx, 20) : 0);
            toggle.setClickable(false);
            toggle.setFocusable(false);
        } else {
            toggle.setVisibility(View.GONE);
        }

        chevron.setVisibility(r.chevron ? View.VISIBLE : View.GONE);

        v.setOnClickListener(x -> {
            if (r.onClick != null) r.onClick.run();
        });
    }

    /** Short brand label for a payment logo key; null when the key is not a known brand. */
    static String brandText(String key) {
        if (key == null) return null;
        if (key.equals("brand_cbe")) return "CBE";
        if (key.equals("brand_telebirr")) return "telebirr";
        if (key.equals("brand_visa")) return "VISA";
        if (key.equals("brand_mastercard")) return "MC";
        return null;
    }

    private static GradientDrawable iconBackground(Context ctx, String tone) {
        int bg;
        if ("tomato".equals(tone)) bg = color(ctx, R.color.gebeta_tomato);
        else if ("cobalt".equals(tone)) bg = color(ctx, R.color.gebeta_cobalt);
        else if ("butter".equals(tone)) bg = color(ctx, R.color.gebeta_butter);
        else if ("ink".equals(tone)) bg = color(ctx, R.color.gebeta_ink);
        else bg = Color.argb(15, 21, 20, 15);
        return shape(ctx, bg, 11);
    }

    /** Glyph key to the React icon name it stands for (see iconFor for the fill variant). */
    private static String iconName(String glyph) {
        if (glyph == null) return null;
        if (glyph.equals(G_GEAR)) return "gear";
        if (glyph.equals(G_EDIT)) return "edit";
        if (glyph.equals(G_ORDERS) || glyph.equals(G_REPORT)) return "receipt";
        if (glyph.equals(G_HEART)) return "heart";
        if (glyph.equals(G_PIN)) return "pin";
        if (glyph.equals(G_CARD)) return "card";
        if (glyph.equals(G_BELL)) return "bell";
        if (glyph.equals(G_TRANSLATE)) return "translate";
        if (glyph.equals(G_HELP)) return "help";
        if (glyph.equals(G_MESSAGE)) return "message";
        if (glyph.equals(G_PHONE)) return "phone";
        if (glyph.equals(G_LOCATE)) return "locate";
        if (glyph.equals(G_HOME_FILL)) return "home_fill";
        if (glyph.equals(G_BAG_FILL)) return "bag_fill";
        if (glyph.equals(G_PIN_FILL)) return "pin_fill";
        if (glyph.equals(G_LOGOUT)) return "logout";
        if (glyph.equals(G_USER)) return "user";
        if (glyph.equals(G_SPARKLE)) return "sparkle";
        if (glyph.equals(G_GIFT)) return "gift";
        if (glyph.equals(G_SEARCH)) return "search";
        if (glyph.equals(G_BACK)) return "back";
        if (glyph.equals(G_CHEVRON)) return "chevron";
        if (glyph.equals(G_PLUS)) return "plus";
        if (glyph.equals(G_CLOSE)) return "close";
        if (glyph.equals(G_CHECK)) return "check";
        return null;
    }

    /** Regular-weight icon for a glyph key used by Tile and the topbar; null when unmapped. */
    static Drawable iconFor(Context ctx, String glyph, int tint) {
        return iconFor(ctx, glyph, tint, false);
    }

    /** Icon for a glyph key. filled picks the React fill weight (the _fill drawable) when one exists. */
    static Drawable iconFor(Context ctx, String glyph, int tint, boolean filled) {
        String name = iconName(glyph);
        if (name == null) return null;
        int res = filled ? drawableId(ctx, "ic_acc_" + name + "_fill") : 0;
        if (res == 0) res = drawableId(ctx, "ic_acc_" + name);
        if (res == 0) return null;
        Drawable d = ctx.getDrawable(res).mutate();
        d.setTint(tint);
        return d;
    }

    private static int iconTextColor(Context ctx, String tone) {
        if ("butter".equals(tone)) return color(ctx, R.color.gebeta_ink);
        if ("ink".equals(tone)) return color(ctx, R.color.gebeta_paper);
        if (tone == null) return color(ctx, R.color.gebeta_ink);
        return color(ctx, R.color.white);
    }

    /** One tile of the 2-column grid (React .tile). */
    public static final class Tile {
        final String glyph;
        final String title;
        final String detail;
        final Runnable onClick;

        public Tile(String glyph, String title, String detail, Runnable onClick) {
            this.glyph = glyph;
            this.title = title;
            this.detail = detail;
            this.onClick = onClick;
        }
    }

    /** Lays tiles out two per row. Rows are rebuilt from scratch each time. */
    public static void addTiles(Context ctx, LinearLayout container, Tile... tiles) {
        container.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(ctx);
        for (int i = 0; i < tiles.length; i += 2) {
            LinearLayout rowView = new LinearLayout(ctx);
            rowView.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = BaseScreen.dp(ctx, 12);
            container.addView(rowView, rowLp);
            for (int j = i; j < i + 2; j++) {
                LinearLayout.LayoutParams cellLp = new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (j == i) cellLp.setMarginEnd(BaseScreen.dp(ctx, 12));
                if (j < tiles.length) {
                    Tile t = tiles[j];
                    View v = inflater.inflate(R.layout.item_account_tile, rowView, false);
                    ImageView icon = v.findViewById(R.id.tile_icon);
                    icon.setImageDrawable(iconFor(ctx, t.glyph, color(ctx, R.color.gebeta_butter)));
                    icon.setBackground(shape(ctx, color(ctx, R.color.gebeta_ink), 12));
                    ((TextView) v.findViewById(R.id.tile_title)).setText(t.title);
                    ((TextView) v.findViewById(R.id.tile_detail)).setText(t.detail);
                    v.setBackground(shape(ctx, color(ctx, R.color.gebeta_paper), 22));
                    v.setOnClickListener(x -> t.onClick.run());
                    rowView.addView(v, cellLp);
                } else {
                    rowView.addView(new View(ctx), cellLp);
                }
            }
        }
    }

    // ==== Avatar ============================================================================

    /** Fills the avatar box with the photo (a data: URL) or the initials. */
    public static void bindAvatar(FrameLayout box, TextView initialsView, ImageView image,
                                  Profile profile) {
        Context ctx = box.getContext();
        box.setBackground(oval(color(ctx, R.color.gebeta_butter)));
        box.setClipToOutline(true);
        box.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        Bitmap bmp = avatarBitmap(profile == null ? null : profile.avatar);
        if (bmp != null) {
            image.setImageBitmap(bmp);
            image.setVisibility(View.VISIBLE);
            initialsView.setVisibility(View.GONE);
        } else {
            image.setVisibility(View.GONE);
            initialsView.setText(BaseScreen.initials(profile == null ? "" : profile.name));
            initialsView.setVisibility(View.VISIBLE);
        }
    }

    static Bitmap avatarBitmap(String dataUrl) {
        if (dataUrl == null || !dataUrl.startsWith("data:")) return null;
        int comma = dataUrl.indexOf(',');
        if (comma < 0) return null;
        try {
            byte[] bytes = Base64.decode(dataUrl.substring(comma + 1), Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Port of utils/image.ts compressImageDataUrl: 256 px max side, JPEG 80. Null on failure. */
    public static String imageToDataUrl(Context ctx, Uri uri) {
        final int maxSide = 256;
        try {
            Bitmap src = decodeSampled(ctx, uri, maxSide);
            if (src == null) return null;
            float scale = Math.min(1f, (float) maxSide / Math.max(src.getWidth(), src.getHeight()));
            Bitmap scaled = Bitmap.createScaledBitmap(src,
                    Math.max(1, Math.round(src.getWidth() * scale)),
                    Math.max(1, Math.round(src.getHeight() * scale)), true);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            scaled.compress(Bitmap.CompressFormat.JPEG, 80, out);
            return "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
        } catch (IOException | SecurityException e) {
            return null;
        }
    }

    /**
     * Decodes an image without loading it at full size: first reads only the bounds, then decodes
     * at the largest power-of-two fraction whose longer side is still at least maxSide px.
     * Returns null when the URI has no readable image.
     */
    @Nullable
    static Bitmap decodeSampled(Context ctx, Uri uri, int maxSide) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            BitmapFactory.decodeStream(in, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

        BitmapFactory.Options decode = new BitmapFactory.Options();
        decode.inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, maxSide);
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            if (in == null) return null;
            return BitmapFactory.decodeStream(in, null, decode);
        }
    }

    /** Largest power-of-two sample size that keeps the longer side at or above target px. */
    static int sampleSizeFor(int width, int height, int target) {
        int sample = 1;
        while (Math.max(width, height) / (sample * 2) >= target) {
            sample *= 2;
        }
        return sample;
    }

    // ==== Toasts ============================================================================

    /**
     * Platform toast for the React a.toast() calls that the store does not own (profile saved,
     * language updated, notification test, location error). Store-owned toasts stay in AppStore.
     */
    public static void toast(Context ctx, String key, Object... args) {
        Toast.makeText(ctx, T.get(ctx, key, args), Toast.LENGTH_SHORT).show();
    }

    // ==== Navigation ========================================================================

    /**
     * After AppStore.saveAddress() the store returns to draft.returnTo and truncates its history.
     * Pops the Navigator back to that screen, or resets to it when it is not on the stack.
     */
    public static void navigateBackTo(MainActivity host, String screenId) {
        Navigator nav = host.nav();
        int guard = 0;
        while (!screenId.equals(nav.currentId()) && nav.hasHistory() && guard++ < 30) {
            nav.back();
        }
        if (!screenId.equals(nav.currentId())) {
            nav.resetTo(screenId);
        }
    }

    // ==== Location ==========================================================================

    /**
     * One-shot location fix for the React useGeolocation(). Asks for the location permission at
     * runtime, then takes the last fix if it is recent, or the next fix within 10 s. Calls back
     * on the main thread. Create it in onCreate so the permission launcher is registered in time.
     */
    public static final class Locator {

        public interface Callback {
            void onFix(double lat, double lng);

            void onError();
        }

        private final Fragment fragment;
        private final ActivityResultLauncher<String[]> permissionLauncher;
        private final Handler handler = new Handler(Looper.getMainLooper());
        private Callback pending;
        private LocationManager manager;
        private LocationListener listener;
        private final Runnable timeout = new Runnable() {
            @Override
            public void run() {
                fail();
            }
        };

        public Locator(Fragment fragment) {
            this.fragment = fragment;
            this.permissionLauncher = fragment.registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {
                        boolean granted = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION))
                                || Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                        if (granted) {
                            startFix();
                        } else {
                            fail();
                        }
                    });
        }

        public void request(Callback callback) {
            pending = callback;
            Context ctx = fragment.requireContext();
            boolean granted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED
                    || ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED;
            if (granted) {
                startFix();
            } else {
                permissionLauncher.launch(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION});
            }
        }

        /** Stops listening. Call from onStop or onDestroyView. */
        public void cancel() {
            stop();
            pending = null;
        }

        /**
         * The provider's last known fix, but only if it is at most LOCATION_MAX_AGE_MS old.
         * Shared by the address map and the location screen so both apply the same rule.
         * Null when there is no fix or it is stale. The caller must hold a location permission.
         */
        @SuppressLint("MissingPermission")
        @Nullable
        public static Location freshLastKnown(LocationManager manager, String provider) {
            Location last = manager.getLastKnownLocation(provider);
            if (last != null && System.currentTimeMillis() - last.getTime() < LOCATION_MAX_AGE_MS) {
                return last;
            }
            return null;
        }

        @SuppressLint("MissingPermission")
        private void startFix() {
            Context ctx = fragment.requireContext().getApplicationContext();
            manager = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
            if (manager == null) {
                fail();
                return;
            }
            String provider = null;
            if (manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                provider = LocationManager.GPS_PROVIDER;
            } else if (manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                provider = LocationManager.NETWORK_PROVIDER;
            }
            if (provider == null) {
                fail();
                return;
            }
            Location last = freshLastKnown(manager, provider);
            if (last != null) {
                succeed(last);
                return;
            }
            listener = new LocationListener() {
                @Override
                public void onLocationChanged(Location location) {
                    succeed(location);
                }

                @Override
                public void onStatusChanged(String p, int status, Bundle extras) {
                }

                @Override
                public void onProviderEnabled(String p) {
                }

                @Override
                public void onProviderDisabled(String p) {
                }
            };
            manager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper());
            handler.postDelayed(timeout, LOCATION_TIMEOUT_MS);
        }

        private void succeed(Location location) {
            Callback cb = pending;
            stop();
            pending = null;
            if (cb != null) {
                cb.onFix(location.getLatitude(), location.getLongitude());
            }
        }

        private void fail() {
            Callback cb = pending;
            stop();
            pending = null;
            if (cb != null) {
                cb.onError();
            }
        }

        private void stop() {
            handler.removeCallbacks(timeout);
            if (manager != null && listener != null) {
                manager.removeUpdates(listener);
            }
            listener = null;
        }
    }

    // ==== Local notifications ===============================================================

    /** True when the app may post notifications (Android 13+ also needs the runtime grant). */
    public static boolean noticesAllowed(Context ctx) {
        if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) {
            return false;
        }
        return Build.VERSION.SDK_INT < 33
                || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Posts a local notification (port of sendLocalNotification). Caller checks noticesAllowed. */
    @SuppressLint("MissingPermission")
    public static void postNotification(Context ctx, String title, String body) {
        if (Build.VERSION.SDK_INT >= 26) {
            android.app.NotificationManager nm =
                    (android.app.NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                android.app.NotificationChannel channel = new android.app.NotificationChannel(
                        CHANNEL_ID, T.get(ctx, "app.name"), android.app.NotificationManager.IMPORTANCE_DEFAULT);
                nm.createNotificationChannel(channel);
            }
        }
        NotificationCompat.Builder builder = new NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true);
        NotificationManagerCompat.from(ctx).notify(
                (int) (System.currentTimeMillis() % Integer.MAX_VALUE), builder.build());
    }
}
