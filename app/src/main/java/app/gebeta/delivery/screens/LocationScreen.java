package app.gebeta.delivery.screens;

import android.Manifest;
import android.annotation.SuppressLint;
import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.Address;
import app.gebeta.delivery.domain.Draft;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * Port of Location in AuthScreens.tsx: use the current position, or enter the address manually.
 * The current position is the last known fix from LocationManager (React asks for a fresh one).
 */
public class LocationScreen extends BaseScreen {

    private static final int REQ_LOCATION = 4410;

    private boolean loading;
    private TextView error;
    private ProgressBar progress;
    private Button useCurrent;
    private Button manual;
    private final List<Animator> radar = new ArrayList<>();

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle saved) {
        return inflater.inflate(R.layout.screen_location, container, false);
    }

    @Override
    public void onDestroyView() {
        for (Animator a : radar) {
            a.cancel();
        }
        radar.clear();
        super.onDestroyView();
    }

    /**
     * React .radar span keyframes (motion.css "radar"): scale 0.35 to 1.15 while fading out, 3 s
     * loop, rings offset by 1 s. Looping is per property so the ring restarts cleanly.
     */
    private void startRadar(View[] rings) {
        for (int n = 0; n < rings.length; n++) {
            View ring = rings[n];
            ring.setScaleX(0.35f);
            ring.setScaleY(0.35f);
            ring.setAlpha(1f);
            ObjectAnimator sx = ObjectAnimator.ofFloat(ring, View.SCALE_X, 0.35f, 1.15f);
            ObjectAnimator sy = ObjectAnimator.ofFloat(ring, View.SCALE_Y, 0.35f, 1.15f);
            ObjectAnimator fade = ObjectAnimator.ofFloat(ring, View.ALPHA, 1f, 0f);
            for (ObjectAnimator o : new ObjectAnimator[] {sx, sy, fade}) {
                o.setDuration(3000L);
                o.setStartDelay(n * 1000L);
                o.setRepeatCount(ObjectAnimator.INFINITE);
                o.setRepeatMode(ObjectAnimator.RESTART);
                o.setInterpolator(new AccelerateDecelerateInterpolator());
                o.start();
                radar.add(o);
            }
        }
    }

    @Override
    public void onViewCreated(View v, Bundle saved) {
        super.onViewCreated(v, saved);
        Context ctx = requireContext();

        int ringColor = 0x66FF4423;
        int stroke = AuthGroupSupport.dpi(ctx, 1.5f);
        View[] rings = new View[] {v.findViewById(R.id.loc_ring0), v.findViewById(R.id.loc_ring1),
                v.findViewById(R.id.loc_ring2)};
        for (View ringView : rings) {
            GradientDrawable ring = new GradientDrawable();
            ring.setShape(GradientDrawable.OVAL);
            ring.setColor(0x00000000);
            ring.setStroke(stroke, ringColor);
            ringView.setBackground(ring);
        }
        startRadar(rings);

        // Glass pin disc (React .radar i: glass-light, 68px).
        ImageView pin = v.findViewById(R.id.loc_pin);
        pin.setBackground(AuthGroupSupport.shape(0xE6FFFDF8, AuthGroupSupport.dp(ctx, 34f),
                0x1F15140F, AuthGroupSupport.dpi(ctx, 1f)));

        ((TextView) v.findViewById(R.id.loc_kicker)).setText(t("location.kicker"));
        ((TextView) v.findViewById(R.id.loc_title)).setText(t("location.title"));
        ((TextView) v.findViewById(R.id.loc_lede)).setText(t("location.subtitle"));

        error = v.findViewById(R.id.loc_error);
        error.setText(t("location.error"));
        progress = v.findViewById(R.id.loc_progress);

        useCurrent = v.findViewById(R.id.loc_use_current);
        useCurrent.setText(t("location.useCurrent"));
        setLocateIcon(true);
        useCurrent.setOnClickListener(x -> requestLocation());

        manual = v.findViewById(R.id.loc_manual);
        manual.setText(t("location.enterManual"));
        manual.setOnClickListener(x -> enterManually());
    }

    private void requestLocation() {
        if (loading) {
            return;
        }
        Context ctx = requireContext();
        boolean fine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        if (fine || coarse) {
            readPosition();
        } else {
            requestPermissions(new String[] {
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_LOCATION || !isAdded()) {
            return;
        }
        boolean granted = false;
        for (int r : grantResults) {
            if (r == PackageManager.PERMISSION_GRANTED) {
                granted = true;
            }
        }
        if (granted) {
            readPosition();
        } else {
            fail();
        }
    }

    @SuppressLint("MissingPermission")
    private void readPosition() {
        setLoading(true);
        Context ctx = requireContext();
        Location best = null;
        try {
            LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
            if (lm != null) {
                for (String provider : lm.getProviders(true)) {
                    Location l = lm.getLastKnownLocation(provider);
                    if (l != null && (best == null || l.getTime() > best.getTime())) {
                        best = l;
                    }
                }
            }
        } catch (SecurityException e) {
            best = null;
        }
        if (best == null) {
            fail();
        } else {
            succeed(best.getLatitude(), best.getLongitude());
        }
    }

    /** Port of the geolocation success callback: a draft Home address, then the map. */
    private void succeed(double lat, double lng) {
        if (!isAdded()) {
            return;
        }
        setLoading(false);
        String id = "a" + System.currentTimeMillis();
        String coords = String.format(Locale.ROOT, "%.4f, %.4f", lat, lng);
        Address address = new Address(id, "Home", t("location.currentArea"), coords, "", "");
        store().setDraft(new Draft(address, Screen.HOME, true));
        nav().go(Screen.ADDRESS_MAP);
    }

    /** Port of the geolocation error branch: inline message plus an error toast. */
    private void fail() {
        if (!isAdded()) {
            return;
        }
        setLoading(false);
        error.setVisibility(View.VISIBLE);
        AuthGroupSupport.toast(requireContext(), t("location.error"));
    }

    /** Port of startAddress('home'). The store picks address-search or address-edit. */
    private void enterManually() {
        store().startAddress(Screen.HOME, null);
        nav().go(store().getScreen());
    }

    /** React Icon "locate" (18px) before the label, shown only when not loading. */
    private void setLocateIcon(boolean on) {
        Context ctx = requireContext();
        if (useCurrent instanceof MaterialButton) {
            MaterialButton b = (MaterialButton) useCurrent;
            b.setIcon(on ? ContextCompat.getDrawable(ctx, R.drawable.ic_locate) : null);
            b.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
            b.setIconPadding(AuthGroupSupport.dpi(ctx, 8f));
            b.setIconSize(AuthGroupSupport.dpi(ctx, 18f));
        } else {
            useCurrent.setCompoundDrawablePadding(AuthGroupSupport.dpi(ctx, 8f));
            useCurrent.setCompoundDrawablesRelativeWithIntrinsicBounds(on ? R.drawable.ic_locate : 0, 0, 0, 0);
        }
    }

    private void setLoading(boolean on) {
        loading = on;
        useCurrent.setEnabled(!on);
        useCurrent.setText(on ? "" : t("location.useCurrent"));
        setLocateIcon(!on);
        AuthGroupSupport.setShown(progress, on);
        if (on) {
            error.setVisibility(View.GONE);
        }
    }
}
