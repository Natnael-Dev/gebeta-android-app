package app.gebeta.delivery;

import android.app.Application;

import app.gebeta.delivery.screens.AccountGroupSupport;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.SharedPrefsKeyValueStore;

/** Owns the single AppStore (the React store.ts equivalent) for the whole app process. */
public class GebetaApp extends Application {

    private AppStore store;

    @Override
    public void onCreate() {
        super.onCreate();
        store = new AppStore(this, new SharedPrefsKeyValueStore(this));
        // The store decides when an order is delivered and whether the orders notice is on. This
        // posts the notification only when the app is allowed to (Android 13+ runtime permission).
        store.setNotifier((title, body) -> {
            if (AccountGroupSupport.noticesAllowed(this)) {
                AccountGroupSupport.postNotification(this, title, body);
            }
        });
    }

    public AppStore store() {
        return store;
    }
}
