package app.gebeta.delivery.ui;

import androidx.fragment.app.Fragment;

import app.gebeta.delivery.GebetaApp;
import app.gebeta.delivery.MainActivity;
import app.gebeta.delivery.i18n.T;
import app.gebeta.delivery.nav.Navigator;
import app.gebeta.delivery.state.AppStore;

/** Common access for every screen fragment: the store, navigation and localised text. */
public abstract class BaseScreen extends Fragment {

    protected AppStore store() {
        return ((GebetaApp) requireActivity().getApplication()).store();
    }

    protected MainActivity main() {
        return (MainActivity) requireActivity();
    }

    protected Navigator nav() {
        return main().nav();
    }

    protected String t(String key, Object... args) {
        return T.get(requireContext(), key, args);
    }
}
