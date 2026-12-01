package app.gebeta.delivery;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import app.gebeta.delivery.nav.Navigator;

/**
 * Single-activity shell, mirroring App.tsx. Screens are fragments.
 * Back handling follows React's handleHardwareBack: history first, then home, then a
 * double-press to exit.
 */
public class MainActivity extends AppCompatActivity {

    private static final long EXIT_WINDOW_MS = 2000L;

    private Navigator navigator;
    private long lastBackPress = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        navigator = new Navigator(this);
        bindTabs();
        if (savedInstanceState == null) {
            navigator.resetTo("splash");
        }
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleBack();
            }
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (navigator != null) {
            ((GebetaApp) getApplication()).store().flush();
        }
    }

    private long shownToastId = -1L;
    private final app.gebeta.delivery.state.AppStore.Listener toastListener = () -> showStoreToast();

    private void showStoreToast() {
        app.gebeta.delivery.state.Toast t = ((GebetaApp) getApplication()).store().getToast();
        if (t == null || t.id == shownToastId) {
            return;
        }
        shownToastId = t.id;
        String text = app.gebeta.delivery.i18n.T.get(this, t.messageKey, t.args);
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onStart() {
        super.onStart();
        ((GebetaApp) getApplication()).store().addListener(toastListener);
    }

    @Override
    protected void onStop() {
        ((GebetaApp) getApplication()).store().removeListener(toastListener);
        super.onStop();
    }

    public Navigator nav() {
        return navigator;
    }

    /** Called by the navigator after every screen change. Shows the tab bar only on tab screens. */
    public void onScreenChanged(String id) {
        View bar = findViewById(R.id.tab_bar);
        boolean isTab = "home".equals(id) || "explore".equals(id) || "orders".equals(id)
                || "favorites".equals(id) || "profile".equals(id);
        bar.setVisibility(isTab ? View.VISIBLE : View.GONE);
        if (isTab) {
            highlight(id);
        }
    }

    private void bindTabs() {
        bindTab(R.id.tab_home, "home");
        bindTab(R.id.tab_explore, "explore");
        bindTab(R.id.tab_orders, "orders");
        bindTab(R.id.tab_favorites, "favorites");
        bindTab(R.id.tab_profile, "profile");
        findViewById(R.id.tab_bag).setOnClickListener(v -> navigator.go("cart"));
    }

    private void bindTab(int viewId, String screenId) {
        findViewById(viewId).setOnClickListener(v -> navigator.switchTab(screenId));
    }

    private void highlight(String id) {
        int[] ids = {R.id.tab_home, R.id.tab_explore, R.id.tab_orders, R.id.tab_favorites, R.id.tab_profile};
        String[] names = {"home", "explore", "orders", "favorites", "profile"};
        for (int i = 0; i < ids.length; i++) {
            TextView tv = findViewById(ids[i]);
            boolean active = names[i].equals(id);
            tv.setTextColor(ContextCompat.getColor(this,
                    active ? R.color.gebeta_ink : R.color.gebeta_muted));
        }
    }

    private void handleBack() {
        if (navigator.back()) {
            return;
        }
        String id = navigator.currentId();
        if (id != null && !"home".equals(id) && !"splash".equals(id) && !"welcome".equals(id)) {
            navigator.resetTo("home");
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastBackPress < EXIT_WINDOW_MS) {
            finish();
        } else {
            lastBackPress = now;
            Toast.makeText(this, R.string.toast_pressBackExit, Toast.LENGTH_SHORT).show();
        }
    }
}
