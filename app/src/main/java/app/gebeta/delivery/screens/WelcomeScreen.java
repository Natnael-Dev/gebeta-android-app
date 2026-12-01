package app.gebeta.delivery.screens;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

import app.gebeta.delivery.R;
import app.gebeta.delivery.data.Catalog;
import app.gebeta.delivery.i18n.Languages;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

/** Port of Welcome in AuthScreens.tsx: hero photo, language pills and the two entry actions. */
public class WelcomeScreen extends BaseScreen {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle saved) {
        return inflater.inflate(R.layout.screen_welcome, container, false);
    }

    @Override
    public void onViewCreated(View v, Bundle saved) {
        super.onViewCreated(v, saved);
        Context ctx = requireContext();

        AuthGroupSupport.setImage((ImageView) v.findViewById(R.id.welcome_bg),
                Catalog.CAMPAIGN_ETHIOPIAN);

        // Top and bottom shading, as in welcome::after.
        GradientDrawable shade = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {0x6B0F0E0A, 0x00000000, 0x94000000});
        v.findViewById(R.id.welcome_shade).setBackground(shade);

        FrameLayout brandSlot = v.findViewById(R.id.welcome_brand_slot);
        AuthGroupSupport.BrandMarkView brand = new AuthGroupSupport.BrandMarkView(ctx);
        brand.setInk(0xFFFFFFFF);
        brandSlot.addView(brand, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        ((TextView) v.findViewById(R.id.welcome_app_name)).setText(t("app.name"));
        ((TextView) v.findViewById(R.id.welcome_city)).setText(t("app.cityEst"));

        buildLanguagePills(v.findViewById(R.id.welcome_lang));

        v.findViewById(R.id.welcome_card).setBackground(
                AuthGroupSupport.shape(0xE615140F, AuthGroupSupport.dp(ctx, 34f), 0x1FFFFFFF,
                        AuthGroupSupport.dpi(ctx, 1f)));

        ((TextView) v.findViewById(R.id.welcome_kicker)).setText(t("welcome.kicker"));
        ((TextView) v.findViewById(R.id.welcome_title1)).setText(t("welcome.titleLine1"));
        ((TextView) v.findViewById(R.id.welcome_title2)).setText(t("welcome.titleLine2"));
        ((TextView) v.findViewById(R.id.welcome_subtitle)).setText(t("welcome.subtitle"));

        Button getStarted = v.findViewById(R.id.welcome_get_started);
        getStarted.setText(t("welcome.getStarted"));
        getStarted.setOnClickListener(x -> nav().go(Screen.ONBOARDING));

        Button haveAccount = v.findViewById(R.id.welcome_have_account);
        haveAccount.setText(t("welcome.haveAccount"));
        haveAccount.setOnClickListener(x -> nav().go(Screen.LOGIN));
    }

    /** One pill per language, the active one in butter. Same labels as LANG_PILLS. */
    private void buildLanguagePills(LinearLayout box) {
        Context ctx = requireContext();
        int pad = AuthGroupSupport.dpi(ctx, 4f);
        box.setPadding(pad, pad, pad, pad);
        box.setBackground(AuthGroupSupport.shape(0x66000000, AuthGroupSupport.dp(ctx, 999f),
                0x26FFFFFF, AuthGroupSupport.dpi(ctx, 1f)));
        box.setContentDescription(t("language.title"));

        String active = store().getLanguageCode();
        for (Languages.Meta meta : Languages.ALL) {
            boolean on = meta.code.equals(active);
            TextView pill = new TextView(ctx);
            pill.setText(pillLabel(meta.code));
            pill.setContentDescription(meta.name);
            pill.setGravity(Gravity.CENTER);
            pill.setMinWidth(AuthGroupSupport.dpi(ctx, 44f));
            pill.setMinHeight(AuthGroupSupport.dpi(ctx, 44f));
            pill.setPadding(AuthGroupSupport.dpi(ctx, 8f), 0, AuthGroupSupport.dpi(ctx, 8f), 0);
            pill.setTextSize(11f);
            pill.setTypeface(Typeface.DEFAULT_BOLD);
            pill.setTextColor(on ? 0xFF15140F : 0xD9FFFFFF);
            pill.setBackground(on
                    ? AuthGroupSupport.shape(0xFFF5D547, AuthGroupSupport.dp(ctx, 999f), 0, 0)
                    : AuthGroupSupport.shape(0x00000000, AuthGroupSupport.dp(ctx, 999f), 0, 0));
            pill.setOnClickListener(x -> store().setLanguage(meta.code));
            box.addView(pill, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
    }

    /** LANG_PILLS in AuthScreens.tsx; unknown codes use the upper-case code. */
    private static String pillLabel(String code) {
        switch (code) {
            case "en":
                return "EN";
            case "am":
                return "አማ";
            case "om":
                return "OM";
            case "ti":
                return "ትግ";
            case "fr":
                return "FR";
            case "ar":
                return "AR";
            default:
                return code.toUpperCase(Locale.ROOT);
        }
    }
}
