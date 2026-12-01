package app.gebeta.delivery.screens;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.HashSet;
import java.util.Set;

import app.gebeta.delivery.R;
import app.gebeta.delivery.data.Catalog;
import app.gebeta.delivery.domain.Order;
import app.gebeta.delivery.domain.Restaurant;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.state.Toast;
import app.gebeta.delivery.ui.BaseScreen;

/** React Review: order art, 5-star rating with its word, tags, note, and the sticky submit. */
public final class ReviewScreen extends BaseScreen {

    private final AppStore.Listener listener = this::render;
    private final Set<String> tags = new HashSet<>();
    private boolean staticBound;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_review, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Context c = requireContext();
        ImageView art = view.findViewById(R.id.review_art);
        art.setBackground(TrackingGroupSupport.oval(TrackingGroupSupport.IMAGE_PLACEHOLDER, 0, 0));
        TrackingGroupSupport.clipToBackground(art);

        ((TextView) view.findViewById(R.id.review_title)).setText(t("review_howWasIt"));
        ((TextView) view.findViewById(R.id.review_note_label)).setText(t("review_anythingElse"));
        ((EditText) view.findViewById(R.id.review_note)).setHint(t("review_placeholder"));
        staticBound = c != null;
    }

    @Override
    public void onStart() {
        super.onStart();
        store().addListener(listener);
        render();
    }

    @Override
    public void onStop() {
        store().removeListener(listener);
        super.onStop();
    }

    private void render() {
        View root = getView();
        if (root == null || !isAdded() || !staticBound) return;
        AppStore s = store();

        TrackingGroupSupport.bindTopbar(root, t("review_title"), () -> nav().back());

        Order o = s.getOrderById(s.getTrackingId());
        if (o == null) o = s.getOrderById(s.getDetailId());
        final Order order = o;
        Restaurant r = order != null ? Catalog.findRestaurant(order.restaurantId) : null;

        ImageView art = root.findViewById(R.id.review_art);
        if (order != null) {
            art.setVisibility(View.VISIBLE);
            TrackingGroupSupport.setImage(art, TrackingGroupSupport.firstItemImage(order));
        } else {
            art.setVisibility(View.GONE);
        }
        ((TextView) root.findViewById(R.id.review_restaurant)).setText(r != null ? r.getName() : "");

        final int rating = s.getReviewRating();
        TrackingGroupSupport.buildStars(root.findViewById(R.id.review_stars), rating, 34,
                value -> s.setReviewRating(value));
        ((TextView) root.findViewById(R.id.review_word)).setText(
                rating > 0 ? t("review_word" + rating) : t("review_tapToRate"));

        TrackingGroupSupport.buildTagGrid(root.findViewById(R.id.review_tags), tags, this::render);

        Button submit = root.findViewById(R.id.review_submit);
        submit.setText(t("review_submit"));
        boolean enabled = rating > 0;
        submit.setEnabled(enabled);
        submit.setAlpha(enabled ? 1f : 0.4f);
        submit.setOnClickListener(v -> {
            if (order != null) s.markReviewed(order.id, s.getReviewRating());
            s.setReviewRating(0);
            s.toast("toast_reviewThanks", Toast.Tone.SUCCESS);
            nav().resetTo(Screen.HOME);
        });
    }
}
