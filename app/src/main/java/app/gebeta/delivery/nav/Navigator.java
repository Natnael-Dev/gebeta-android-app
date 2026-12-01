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

    public Bundle currentArgs() {
        return current == null ? null : current.args;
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
