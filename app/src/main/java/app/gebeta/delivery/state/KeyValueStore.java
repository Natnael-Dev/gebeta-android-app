package app.gebeta.delivery.state;

/**
 * Minimal string store. The production implementation is SharedPreferences. Tests use an in-memory
 * map. This mirrors the localStorage methods the TS storage layer needs (getItem and setItem).
 */
public interface KeyValueStore {

    /** Returns the stored value, or null when the key is absent. May throw on a broken store. */
    String getString(String key);

    /** Stores the value. May throw on a quota or I/O failure. Callers catch it. */
    void putString(String key, String value);
}
