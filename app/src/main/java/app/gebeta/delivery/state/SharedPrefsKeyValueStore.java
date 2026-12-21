package app.gebeta.delivery.state;

import android.content.Context;
import android.content.SharedPreferences;

/** SharedPreferences backing store. The file name is "gebeta_state", as in the port plan. */
public final class SharedPrefsKeyValueStore implements KeyValueStore {

    public static final String PREFS_NAME = "gebeta_state";

    private final SharedPreferences prefs;

    public SharedPrefsKeyValueStore(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    @Override
    public String getString(String key) {
        return prefs.getString(key, null);
    }

    @Override
    public void putString(String key, String value) {
        // commit() reports whether the write reached disk. apply() cannot report failure, and
        // AppStore marks a save as done, so a silently failed write would never be retried.
        prefs.edit().putString(key, value).commit();
    }
}
