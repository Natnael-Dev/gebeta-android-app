package app.gebeta.delivery.nav;

import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import java.util.ArrayList;
import java.util.List;

import app.gebeta.delivery.MainActivity;
import app.gebeta.delivery.R;

/**
 * Mirrors the React store's navigation (src/store.ts): a current screen id plus a
 * history stack. go() pushes, replace() does not, resetTo() and switchTab() clear history.
 * Screens are fragments; the class name is derived from the screen id (see ScreenFactory).
 */
public final class Navigator {

    public static final int HISTORY_LIMIT = 25; // React: history.slice(-24) plus the current item
    private static final String KEY_IDS = "navigator.ids";
    private static final String KEY_ARGS = "navigator.args";

    public static final class Entry {
        public final String id;
        public final Bundle args;

        Entry(String id, Bundle args) {
            this.id = id;
            this.args = args;
        }
    }

    private final MainActivity host;
    private final List<Entry> history = new ArrayList<>();
    private Entry current;

    public Navigator(MainActivity host) {
        this.host = host;
    }

    public String currentId() {
        return current == null ? null : current.id;
    }

    public boolean hasHistory() {
        return !history.isEmpty();
    }

    /** Opens a screen and keeps the current one on the history stack. */
    public void go(String id) {
        go(id, null);
    }

    public void go(String id, Bundle args) {
        if (current != null) {
            history.add(current);
            while (history.size() > HISTORY_LIMIT) {
                history.remove(0);
            }
        }
        show(new Entry(id, args));
    }

    /** Replaces the current screen without adding history. */
    public void replace(String id) {
        replace(id, null);
    }

    public void replace(String id, Bundle args) {
        show(new Entry(id, args));
    }

    /** Clears history and opens the screen. */
    public void resetTo(String id) {
        history.clear();
        show(new Entry(id, null));
    }

    /** Tab switch: clears history like the React switchTab(). */
    public void switchTab(String id) {
        resetTo(id);
    }

    /** Returns true if it handled the back press by moving to a previous screen. */
    public boolean back() {
        if (history.isEmpty()) {
            return false;
        }
        Entry previous = history.remove(history.size() - 1);
        show(previous);
        return true;
    }

    /**
     * Writes the back stack and the current screen into the activity's saved state, so a
     * configuration change (rotation) keeps the navigation. Fragments are restored by the
     * FragmentManager itself; this only restores which screen is current and what is behind it.
     */
    public void saveState(Bundle out) {
        ArrayList<String> ids = new ArrayList<>();
        ArrayList<Bundle> args = new ArrayList<>();
        for (Entry entry : history) {
            ids.add(entry.id);
            args.add(entry.args);
        }
        if (current != null) {
            ids.add(current.id);
            args.add(current.args);
        }
        out.putStringArrayList(KEY_IDS, ids);
        out.putParcelableArrayList(KEY_ARGS, args);
    }

    /** Restores the stack written by saveState(). Does not recreate the fragment. */
    public void restoreState(Bundle saved) {
        ArrayList<String> ids = saved.getStringArrayList(KEY_IDS);
        ArrayList<Bundle> args = saved.getParcelableArrayList(KEY_ARGS);
        if (ids == null || args == null || ids.isEmpty() || args.size() != ids.size()) {
            return;
        }
        history.clear();
        int last = ids.size() - 1;
        for (int i = 0; i < last; i++) {
            history.add(new Entry(ids.get(i), args.get(i)));
        }
        current = new Entry(ids.get(last), args.get(last));
        host.onScreenChanged(current.id);
    }

    private void show(Entry entry) {
        current = entry;
        Fragment fragment = ScreenFactory.create(entry.id);
        if (entry.args != null) {
            fragment.setArguments(entry.args);
        }
        FragmentManager fm = host.getSupportFragmentManager();
        fm.beginTransaction()
                .replace(R.id.screen_container, fragment, entry.id)
                .commitNow();
        host.onScreenChanged(entry.id);
    }
}
