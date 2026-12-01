package app.gebeta.delivery;

import android.app.Application;

import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.SharedPrefsKeyValueStore;

/** Owns the single AppStore (the React store.ts equivalent) for the whole app process. */
public class GebetaApp extends Application {

    private AppStore store;

    @Override
    public void onCreate() {
        super.onCreate();
        store = new AppStore(this, new SharedPrefsKeyValueStore(this));
    }

    public AppStore store() {
        return store;
    }
}
