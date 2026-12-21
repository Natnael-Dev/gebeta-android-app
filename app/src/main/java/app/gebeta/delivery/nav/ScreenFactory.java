package app.gebeta.delivery.nav;

import androidx.fragment.app.Fragment;

/**
 * Maps a React screen id (src/domain/types.ts Screen union) to its fragment class.
 * Convention: id "order-detail" -> app.gebeta.delivery.screens.OrderDetailScreen.
 * Ids with no class yet produce a clear error instead of a silent blank screen.
 */
public final class ScreenFactory {

    private static final String PACKAGE = "app.gebeta.delivery.screens.";

    private ScreenFactory() {
    }

    private static String classNameFor(String id) {
        StringBuilder sb = new StringBuilder();
        boolean upper = true;
        for (char c : id.toCharArray()) {
            if (c == '-') {
                upper = true;
            } else if (upper) {
                sb.append(Character.toUpperCase(c));
                upper = false;
            } else {
                sb.append(c);
            }
        }
        return PACKAGE + sb + "Screen";
    }

    public static Fragment create(String id) {
        String className = classNameFor(id);
        try {
            Class<?> cls = Class.forName(className);
            return (Fragment) cls.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("No screen class for id '" + id + "' (" + className + ")", e);
        }
    }
}
