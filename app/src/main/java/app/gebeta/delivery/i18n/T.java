package app.gebeta.delivery.i18n;

import android.content.Context;

/**
 * Runtime lookup for i18n keys. Replaces createT(dict) from src/i18n.ts.
 *
 * Keys are resolved to R.string through getIdentifier (dots become underscores). An unknown key
 * returns the key itself, like the TS fallback. Pass an Activity context, or a context created with
 * the chosen locale (see AppStore.localizedContext), so the right values-* folder is used.
 */
public final class T {

    private T() {
    }

    /** Port of t(key, vars). Args fill %1$s, %2$s, ... in order. */
    public static String get(Context c, String key, Object... args) {
        int id = c.getResources().getIdentifier(Strings.resourceName(key), "string", c.getPackageName());
        if (id == 0) return key;
        return Strings.format(c.getString(id), args);
    }

    /**
     * Port of plural(t, count, singularKey, pluralKey, vars). The count is passed as %1$s, and any
     * args follow as %2$s and onwards.
     */
    public static String plural(Context c, String oneKey, String manyKey, int count, Object... args) {
        Object[] all = new Object[args == null ? 1 : args.length + 1];
        all[0] = count;
        if (args != null) System.arraycopy(args, 0, all, 1, args.length);
        return get(c, Strings.pluralKey(oneKey, manyKey, count), all);
    }
}
