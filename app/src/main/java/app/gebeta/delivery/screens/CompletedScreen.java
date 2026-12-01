package app.gebeta.delivery.screens;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.Order;
import app.gebeta.delivery.domain.OrderStatus;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.state.Toast;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * React Completed: delivered badge, title, time, 5-star rating. Once a star is picked it shows
 * the word, the tags, an optional note and the submit that thanks the viewer and goes home.
 */
public final class CompletedScreen extends BaseScreen {

    private final AppStore.Listener listener = this::render;
    private final Set<String> tags = new HashSet<>();
    private boolean staticBound;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_completed, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Context c = requireContext();
        AppStore s = store();

        FrameLayout checkSlot = view.findViewById(R.id.completed_check_slot);
        checkSlot.addView(new TrackingGroupSupport.CheckMark(c),
                new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT));

        FrameLayout art = view.findViewById(R.id.completed_art);
        art.setBackground(TrackingGroupSupport.rect(TrackingGroupSupport.IMAGE_PLACEHOLDER,
                TrackingGroupSupport.dp(c, 28), 0, 0));
        TrackingGroupSupport.clipToBackground(art);

        ((TextView) view.findViewById(R.id.completed_note_label)).setText(t("review_anythingElse"));
        ((EditText) view.findViewById(R.id.completed_note)).setHint(t("review_placeholder"));
        Button submit = view.findViewById(R.id.completed_submit);
        submit.setText(t("review_submit"));
        Button doneReview = view.findViewById(R.id.completed_done_review);
        doneReview.setText(t("completed_done"));
        doneReview.setOnClickListener(v -> nav().resetTo(Screen.HOME));

        Button rate = view.findViewById(R.id.completed_rate);
        rate.setText(t("tracking_rateOrder"));
        rate.setOnClickListener(v -> nav().go(Screen.REVIEW));

        Button done = view.findViewById(R.id.completed_done);
        done.setText(t("completed_done"));
        done.setOnClickListener(v -> nav().resetTo(Screen.HOME));

        // React mount effect: an order still active when this screen opens is delivered now.
        Order o = currentOrder(s);
        if (o != null) {
            if (o.status == OrderStatus.ACTIVE) s.completeOrder(o.id);
            TrackingGroupSupport.haptic(view);
        }
        staticBound = true;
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

    private Order currentOrder(AppStore s) {
        return s.getOrderById(s.getTrackingId());
    }

    private void render() {
        View root = getView();
        if (root == null || !isAdded() || !staticBound) return;
        Context c = requireContext();
        AppStore s = store();
        Order o = currentOrder(s);

        LinearLayout empty = root.findViewById(R.id.completed_empty);
        ScrollView scroll = root.findViewById(R.id.completed_scroll);
        if (o == null) {
            scroll.setVisibility(View.GONE);
            empty.setVisibility(View.VISIBLE);
            TrackingGroupSupport.bindTopbar(root, t("orders_title"), () -> nav().back());
            TrackingGroupSupport.bindEmpty(root, "≡", t("tracking_noActiveTitle"),
                    t("tracking_noActiveText"), t("confirm_backHome"), () -> nav().resetTo(Screen.HOME));
            return;
        }
        empty.setVisibility(View.GONE);
        scroll.setVisibility(View.VISIBLE);

        long ts = o.deliveredAt != null ? o.deliveredAt : o.placedAt;
        String time = "";
        if (ts > 0) {
            Locale locale = Locale.forLanguageTag(s.getLanguageCode());
            time = DateFormat.getTimeInstance(DateFormat.SHORT, locale).format(new Date(ts));
        }
        String kicker = t("status_delivered") + (time.isEmpty() ? "" : " · " + time);
        ((TextView) root.findViewById(R.id.completed_kicker)).setText(kicker);
        ((TextView) root.findViewById(R.id.completed_title)).setText(t("completed_title"));

        String note = o.deliveryNote != null && !o.deliveryNote.isEmpty()
                ? o.deliveryNote
                : (s.getDeliveryNote() != null && !s.getDeliveryNote().isEmpty()
                        ? s.getDeliveryNote()
                        : t("stage_deliveredDetail"));
        ((TextView) root.findViewById(R.id.completed_lede)).setText(note);

        ImageView image = root.findViewById(R.id.completed_image);
        TrackingGroupSupport.setImage(image, TrackingGroupSupport.firstItemImage(o));

        final int rating = s.getReviewRating();
        TrackingGroupSupport.buildStars(root.findViewById(R.id.completed_stars), rating, 30,
                value -> s.setReviewRating(value));

        LinearLayout review = root.findViewById(R.id.completed_review);
        LinearLayout actions = root.findViewById(R.id.completed_actions);
        if (rating > 0) {
            review.setVisibility(View.VISIBLE);
            actions.setVisibility(View.GONE);
            ((TextView) root.findViewById(R.id.completed_rating_word)).setText(t("review_word" + rating));
            TrackingGroupSupport.buildTagGrid(root.findViewById(R.id.completed_tags), tags, this::render);
            Button submit = root.findViewById(R.id.completed_submit);
            submit.setOnClickListener(v -> {
                s.markReviewed(o.id, rating);
                s.setReviewRating(0);
                s.toast("toast_reviewThanks", Toast.Tone.SUCCESS);
                nav().resetTo(Screen.HOME);
            });
        } else {
            review.setVisibility(View.GONE);
            actions.setVisibility(View.VISIBLE);
        }
    }
}
