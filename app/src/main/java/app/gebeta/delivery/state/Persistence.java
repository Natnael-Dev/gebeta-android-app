package app.gebeta.delivery.state;

import org.json.JSONException;
import org.json.JSONObject;

import app.gebeta.delivery.domain.Storage;

/**
 * Port of loadPersistedState and savePersistedState from src/domain/storage.ts.
 *
 * Load reads "gebeta.state.v1". If that key is absent, it reads the legacy "morsel.state.v1" once,
 * writes the migrated state to the new key, and returns it. A corrupt payload gives an empty state
 * and never throws. The corrupt text is first copied to "gebeta.state.v1.corrupt", so the next save
 * does not destroy it. Save never throws either: a quota or I/O failure is ignored, as in the TS.
 */
public final class Persistence {

    /** Suffix of the backup key that keeps a corrupt payload. */
    static final String CORRUPT_KEY_SUFFIX = ".corrupt";

    private Persistence() {
    }

    public static PersistedState load(KeyValueStore store) {
        if (store == null) return new PersistedState();
        try {
            String current = store.getString(Storage.STORAGE_KEY);
            if (current != null) {
                try {
                    return PersistedCodec.sanitize(new JSONObject(current));
                } catch (JSONException e) {
                    backUpCorrupt(store, current);
                    return new PersistedState();
                }
            }

            String legacy = store.getString(Storage.LEGACY_STORAGE_KEY);
            if (legacy == null) return new PersistedState();

            PersistedState migrated = PersistedCodec.sanitize(new JSONObject(legacy));
            try {
                store.putString(Storage.STORAGE_KEY, PersistedCodec.toJson(migrated));
            } catch (RuntimeException ignored) {
                // Quota or private-mode write failure during migration. The migrated state is still returned.
            }
            return migrated;
        } catch (Exception e) {
            return new PersistedState();
        }
    }

    public static void save(KeyValueStore store, PersistedState state) {
        if (store == null) return;
        try {
            store.putString(Storage.STORAGE_KEY, PersistedCodec.toJson(state));
        } catch (RuntimeException ignored) {
            // Quota or private-mode failure. Ignored, as in the TS.
        }
    }

    /** Keeps the unreadable text under a backup key. Failures here are ignored. */
    private static void backUpCorrupt(KeyValueStore store, String raw) {
        try {
            store.putString(Storage.STORAGE_KEY + CORRUPT_KEY_SUFFIX, raw);
        } catch (RuntimeException ignored) {
            // Broken store. Nothing else can be done here.
        }
    }
}
