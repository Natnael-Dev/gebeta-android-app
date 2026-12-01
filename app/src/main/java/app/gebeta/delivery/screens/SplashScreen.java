package app.gebeta.delivery.screens;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import app.gebeta.delivery.R;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

/** Port of Splash in AuthScreens.tsx: advances to welcome after 900 ms or on tap. */
public class SplashScreen extends BaseScreen {

    private static final long AUTO_ADVANCE_MS = 900L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable autoAdvance = this::advance;
    private boolean advanced;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle saved) {
        return inflater.inflate(R.layout.screen_splash, container, false);
    }

    @Override
    public void onViewCreated(View v, Bundle saved) {
        super.onViewCreated(v, saved);
        v.findViewById(R.id.splash_root).setOnClickListener(x -> advance());

        v.findViewById(R.id.splash_orb1).setBackground(
                AuthGroupSupport.glow(requireContext(), 0x6BFF4423, 180f));
        v.findViewById(R.id.splash_orb2).setBackground(
                AuthGroupSupport.glow(requireContext(), 0x6B2448FF, 160f));
        v.findViewById(R.id.splash_orb3).setBackground(
                AuthGroupSupport.glow(requireContext(), 0x47F5D547, 110f));

        FrameLayout mark = v.findViewById(R.id.splash_mark);
        mark.setBackground(AuthGroupSupport.shape(0xFFF5D547, AuthGroupSupport.dp(requireContext(), 32f), 0, 0));
        AuthGroupSupport.BrandMarkView brand = new AuthGroupSupport.BrandMarkView(requireContext());
        brand.setInk(0xFF15140F);
        int size = AuthGroupSupport.dpi(requireContext(), 48f);
        mark.addView(brand, new FrameLayout.LayoutParams(size, size,
                android.view.Gravity.CENTER));

        ((TextView) v.findViewById(R.id.splash_wordmark)).setText(t("app.name"));
        ((TextView) v.findViewById(R.id.splash_tagline)).setText(t("app.tagline"));
    }

    @Override
    public void onStart() {
        super.onStart();
        if (!advanced) {
            handler.postDelayed(autoAdvance, AUTO_ADVANCE_MS);
        }
    }

    @Override
    public void onStop() {
        handler.removeCallbacks(autoAdvance);
        super.onStop();
    }

    private void advance() {
        if (advanced || !isAdded()) {
            return;
        }
        advanced = true;
        handler.removeCallbacks(autoAdvance);
        nav().replace(Screen.WELCOME);
    }
}
