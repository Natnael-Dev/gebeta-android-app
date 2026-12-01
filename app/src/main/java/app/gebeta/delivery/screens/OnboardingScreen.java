package app.gebeta.delivery.screens;

import android.content.Context;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.Locale;

import app.gebeta.delivery.R;
import app.gebeta.delivery.data.Catalog;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * Port of Onboarding in AuthScreens.tsx: three slides with stacked photos, progress, skip,
 * swipe (50 dp threshold, direction flips under RTL) and continue.
 */
public class OnboardingScreen extends BaseScreen {

    private static final int SLIDE_COUNT = 3;
    private static final float SWIPE_DP = 50f;

    /** slideDefs in AuthScreens.tsx. The "campaign" image is the Ethiopian campaign photo. */
    private static final class Slide {
        final String kicker;
        final String title;
        final String desc;
        final String sticker;
        final String[] images;

        Slide(String n, String[] images) {
            this.kicker = "onboarding." + n + "Kicker";
            this.title = "onboarding." + n + "Title";
            this.desc = "onboarding." + n + "Desc";
            this.sticker = "onboarding." + n + "Sticker";
            this.images = images;
        }
    }

    private static final Slide[] SLIDES = {
            new Slide("s1", new String[] {"campaign", "gursha-doro", "gursha-kitfo"}),
            new Slide("s2", new String[] {"gursha-tibs", "gursha-shiro", "gursha-buna"}),
            new Slide("s3", new String[] {"gursha-doro", "gursha-beyaynetu", "gursha-tibs"}),
    };

    private int index;
    private boolean tracking;
    private float downX;

    private View root;
    private Button back;
    private Button skip;
    private View[] segments;
    private ImageView[] images;
    private View[] cards;
    private TextView sticker;
    private TextView kicker;
    private TextView title;
    private TextView desc;
    private Button next;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle saved) {
        return inflater.inflate(R.layout.screen_onboarding, container, false);
    }

    @Override
    public void onViewCreated(View v, Bundle saved) {
        super.onViewCreated(v, saved);
        root = v.findViewById(R.id.ob_root);
        back = v.findViewById(R.id.ob_back);
        skip = v.findViewById(R.id.ob_skip);
        segments = new View[] {
                v.findViewById(R.id.ob_seg0), v.findViewById(R.id.ob_seg1), v.findViewById(R.id.ob_seg2)};
        images = new ImageView[] {
                v.findViewById(R.id.ob_img0), v.findViewById(R.id.ob_img1), v.findViewById(R.id.ob_img2)};
        cards = new View[] {
                v.findViewById(R.id.ob_card0), v.findViewById(R.id.ob_card1), v.findViewById(R.id.ob_card2)};
        sticker = v.findViewById(R.id.ob_sticker);
        kicker = v.findViewById(R.id.ob_kicker);
        title = v.findViewById(R.id.ob_title);
        desc = v.findViewById(R.id.ob_desc);
        next = v.findViewById(R.id.ob_next);

        Context ctx = requireContext();
        // Glass circle back button (React .glass-circle.small) instead of the pill background.
        back.setBackground(AuthGroupSupport.shape(0xF5FFFDF8, AuthGroupSupport.dp(ctx, 22f),
                0x1A15140F, AuthGroupSupport.dpi(ctx, 1f)));
        // Sticker pill (React .ob-sticker): paper fill, hairline border.
        sticker.setBackground(AuthGroupSupport.shape(0xEBFFFDF8, AuthGroupSupport.dp(ctx, 999f),
                0x2415140F, AuthGroupSupport.dpi(ctx, 1f)));

        skip.setText(t("common.skip"));
        skip.setOnClickListener(x -> finish());
        back.setOnClickListener(x -> {
            if (index > 0) {
                index--;
                render();
            }
        });
        next.setOnClickListener(x -> {
            if (index < SLIDE_COUNT - 1) {
                index++;
                render();
            } else {
                finish();
            }
        });
        root.setOnTouchListener((view, ev) -> onSwipe(ev));
        render();
    }

    private void render() {
        if (!isAdded() || root == null) {
            return;
        }
        Context ctx = requireContext();
        Slide slide = SLIDES[index];

        kicker.setText(String.format(Locale.ROOT, "0%d — %s", index + 1, t(slide.kicker)));
        title.setText(t(slide.title));
        desc.setText(t(slide.desc));
        // React sparkle icon (14px, tomato) in front of the sticker text.
        SpannableString sticky = new SpannableString("✦ " + t(slide.sticker));
        sticky.setSpan(new ForegroundColorSpan(0xFFFF4423), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sticker.setText(sticky);

        for (int n = 0; n < images.length; n++) {
            String id = slide.images[n];
            String drawable = "campaign".equals(id)
                    ? Catalog.CAMPAIGN_ETHIOPIAN
                    : Catalog.findDish(id).getImage();
            AuthGroupSupport.setImage(images[n], drawable);
        }

        // Stack rotations per slide (.ob-stack.s1 and .s2 in screens.css).
        cards[0].setRotation(index == 1 ? 5f : -7f);
        cards[1].setRotation(index == 1 ? -4f : 6f);
        cards[2].setRotation(index == 2 ? 3f : -2f);

        int ink = 0xFF15140F;
        int hair = 0x2415140F;
        for (int n = 0; n < segments.length; n++) {
            segments[n].setBackground(AuthGroupSupport.shape(n <= index ? ink : hair,
                    AuthGroupSupport.dp(ctx, 2f), 0, 0));
        }

        back.setVisibility(index > 0 ? View.VISIBLE : View.GONE);
        next.setText(index < SLIDE_COUNT - 1 ? t("common.continue") : t("onboarding.createAccount"));
    }

    /** Swipe handling, as in the React pointer handlers. Buttons take their own taps first. */
    private boolean onSwipe(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                tracking = true;
                downX = ev.getX();
                return true;
            case MotionEvent.ACTION_UP:
                if (!tracking) {
                    return false;
                }
                tracking = false;
                float sign = store().isRtl() ? -1f : 1f;
                float dx = (ev.getX() - downX) * sign;
                float threshold = AuthGroupSupport.dp(requireContext(), SWIPE_DP);
                if (dx < -threshold && index < SLIDE_COUNT - 1) {
                    index++;
                    render();
                } else if (dx < -threshold) {
                    finish();
                } else if (dx > threshold && index > 0) {
                    index--;
                    render();
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                tracking = false;
                return true;
            default:
                return tracking;
        }
    }

    /**
     * Port of finishIntroReplay() followed by the screen change it makes. The store decides the
     * target (signup, or the replay origin); the Navigator shows it.
     */
    private void finish() {
        store().finishIntroReplay();
        nav().go(store().getScreen());
    }
}
