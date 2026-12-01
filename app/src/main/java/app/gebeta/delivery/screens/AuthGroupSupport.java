package app.gebeta.delivery.screens;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.regex.Pattern;

import app.gebeta.delivery.R;
import app.gebeta.delivery.domain.Profile;
import app.gebeta.delivery.domain.Storage;
import app.gebeta.delivery.i18n.T;
import app.gebeta.delivery.state.AppStore;
import app.gebeta.delivery.state.Screen;
import app.gebeta.delivery.ui.BaseScreen;

/**
 * Helpers shared by the AuthGroup screens (splash, welcome, onboarding, location and the auth
 * forms). Other groups keep their own helpers.
 */
public final class AuthGroupSupport {

    /** React: /^\S+@\S+\.\S+$/ applied to the trimmed email. */
    static final Pattern EMAIL = Pattern.compile("\\S+@\\S+\\.\\S+");

    private AuthGroupSupport() {
    }

    public static float dp(Context c, float v) {
        return v * c.getResources().getDisplayMetrics().density;
    }

    public static int dpi(Context c, float v) {
        return Math.round(dp(c, v));
    }

    /** Resolves a drawable by its resource name (PORT_SPEC naming). Returns 0 when missing. */
    public static int drawableId(Context c, String name) {
        if (name == null || name.isEmpty()) {
            return 0;
        }
        return c.getResources().getIdentifier(name, "drawable", c.getPackageName());
    }

    /** Sets an image by resource name. A missing name leaves a plain placeholder colour. */
    public static void setImage(ImageView view, String name) {
        int id = drawableId(view.getContext(), name);
        if (id == 0) {
            view.setImageDrawable(null);
            view.setBackgroundColor(0xFFE7E1D2);
        } else {
            view.setImageResource(id);
        }
    }

    public static String pick(String primary, String fallback) {
        return primary != null && !primary.isEmpty() ? primary : fallback;
    }

    /** Port of ui.tsx money(): "Br 1,234" for whole numbers, two decimals otherwise. */
    public static String money(double n) {
        boolean whole = n == Math.rint(n);
        DecimalFormat f = new DecimalFormat(whole ? "#,##0" : "#,##0.00",
                DecimalFormatSymbols.getInstance(Locale.US));
        f.setRoundingMode(RoundingMode.HALF_UP);
        return "Br " + f.format(n);
    }

    /** Port of initials() in Shared.tsx. */
    public static String initials(String name) {
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty()) {
            return "G";
        }
        StringBuilder sb = new StringBuilder();
        for (String part : clean.split("\\s+")) {
            if (!part.isEmpty()) {
                sb.appendCodePoint(part.codePointAt(0));
            }
        }
        String s = sb.toString();
        if (s.length() > 2) {
            s = s.substring(0, 2);
        }
        return s.toUpperCase(Locale.ROOT);
    }

    /** Port of profile.name.split(' ')[0]. */
    public static String firstName(String name) {
        if (name == null) {
            return "";
        }
        int i = name.indexOf(' ');
        return i < 0 ? name : name.substring(0, i);
    }

    /** Port of addressLabel() in Shared.tsx. */
    public static String addressLabel(Context c, String label) {
        if ("Home".equals(label)) {
            return T.get(c, "addresses.home");
        }
        if ("Work".equals(label)) {
            return T.get(c, "addresses.work");
        }
        if ("Other".equals(label)) {
            return T.get(c, "addresses.other");
        }
        return label;
    }

    /** Port of cuisineLabel() in Shared.tsx. */
    public static String cuisineLabel(Context c, String cuisine) {
        switch (cuisine) {
            case "All":
                return T.get(c, "cuisine.all");
            case "Ethiopian":
                return T.get(c, "cuisine.ethiopian");
            case "Japanese":
                return T.get(c, "cuisine.japanese");
            case "Italian":
                return T.get(c, "cuisine.italian");
            case "Pizza":
                return T.get(c, "cuisine.pizza");
            case "Healthy":
                return T.get(c, "cuisine.healthy");
            case "Grill":
                return T.get(c, "cuisine.grill");
            case "Bakery":
                return T.get(c, "cuisine.bakery");
            default:
                return cuisine;
        }
    }

    /** Port of priceTierLabel() in Shared.tsx. */
    public static String priceTierLabel(Context c, int price) {
        if (price == 1) {
            return T.get(c, "price.budget");
        }
        if (price == 2) {
            return T.get(c, "price.midrange");
        }
        if (price == 3) {
            return T.get(c, "price.premium");
        }
        return "";
    }

    /**
     * Platform toast. AppStore only exposes toasts raised by its own actions, so screen-level
     * toasts (auth, location errors) use the Android toast with the same localised text.
     */
    public static void toast(Context c, String text) {
        Toast.makeText(c, text, Toast.LENGTH_SHORT).show();
    }

    /** Rounded rectangle with optional stroke, used for pills, cards and circles. */
    public static GradientDrawable shape(int fill, float radiusPx, int strokeColor, int strokePx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radiusPx);
        if (strokePx > 0) {
            g.setStroke(strokePx, strokeColor);
        }
        return g;
    }

    /** Radial glow fading to transparent (React splash orbs). */
    public static GradientDrawable glow(Context c, int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        g.setGradientRadius(dp(c, radiusDp));
        g.setColors(new int[] {color, color & 0x00FFFFFF});
        return g;
    }

    public static void setShown(View v, boolean shown) {
        v.setVisibility(shown ? View.VISIBLE : View.GONE);
    }

    /**
     * The brand mark from the React BrandMark SVG (36 unit viewBox): a tomato dot, a half ring
     * with a 14 percent fill and a butter bar. Drawn on a Canvas, so no SVG asset is needed.
     */
    public static final class BrandMarkView extends View {
        private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path arc = new Path();
        private final RectF arcRect = new RectF(6.5f, 12f, 29.5f, 35f);
        private int ink = 0xFFFFFFFF;

        public BrandMarkView(Context c) {
            super(c);
            dot.setColor(0xFFFF4423);
            fill.setStyle(Paint.Style.FILL);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(2.4f);
            ring.setStrokeCap(Paint.Cap.ROUND);
            bar.setStyle(Paint.Style.STROKE);
            bar.setStrokeWidth(3.6f);
            bar.setStrokeCap(Paint.Cap.ROUND);
            bar.setColor(0xFFF5D547);
        }

        /** Sets the currentColor of the SVG (white on photos, paper on the ink splash). */
        public void setInk(int color) {
            ink = color;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float s = Math.min(getWidth(), getHeight()) / 36f;
            canvas.save();
            canvas.scale(s, s);
            canvas.drawCircle(18f, 7.5f, 2.7f, dot);
            arc.rewind();
            arc.moveTo(6.5f, 23.5f);
            arc.arcTo(arcRect, 180f, 180f);
            fill.setColor(ink);
            fill.setAlpha(36);
            canvas.drawPath(arc, fill);
            ring.setColor(ink);
            canvas.drawPath(arc, ring);
            canvas.drawLine(4.5f, 25.5f, 31.5f, 25.5f, bar);
            canvas.restore();
        }
    }

    /**
     * Shared body of the five auth forms (signup, login, forgot, otp, reset-password). Port of
     * AuthForm in AuthScreens.tsx. Each subclass names its Screen id and its layout.
     */
    public abstract static class AuthFormBase extends BaseScreen {

        private static final int RESEND_SECONDS = 30;
        private static final long SUBMIT_DELAY_MS = 160L;
        private static final long TICK_MS = 1000L;

        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Runnable submitRunnable = this::completeSubmit;
        private final Runnable resendTick = this::tickResend;
        private final EditText[] otpBoxes = new EditText[4];
        private boolean loading;
        private boolean otpUpdating;
        private boolean passwordRevealed;
        private boolean confirmRevealed;
        private int resendLeft = RESEND_SECONDS;
        private String ctaText = "";

        private View back;
        private TextView title;
        private TextView sub;
        private View nameField;
        private View emailField;
        private View passwordField;
        private View confirmField;
        private TextView nameLabel;
        private TextView emailLabel;
        private TextView passwordLabel;
        private TextView confirmLabel;
        private EditText nameEt;
        private EditText emailEt;
        private EditText passwordEt;
        private EditText confirmEt;
        private TextView nameError;
        private TextView emailError;
        private TextView passwordError;
        private TextView confirmError;
        private ImageView passwordToggle;
        private ImageView confirmToggle;
        private View otpGroup;
        private TextView otpHint;
        private TextView otpError;
        private TextView forgotLink;
        private Button submit;
        private ProgressBar submitProgress;
        private Button resend;
        private View socialGroup;
        private TextView divider;
        private Button google;
        private TextView switchText;
        private TextView switchAction;

        /** The Screen id this form serves (signup, login, forgot, otp, reset-password). */
        protected abstract String mode();

        /** The layout for this screen. */
        protected abstract int layoutRes();

        @Override
        public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle saved) {
            return inflater.inflate(layoutRes(), container, false);
        }

        @Override
        public void onViewCreated(View v, Bundle saved) {
            super.onViewCreated(v, saved);
            bind(v);
            setup();
        }

        @Override
        public void onDestroyView() {
            handler.removeCallbacksAndMessages(null);
            loading = false;
            super.onDestroyView();
        }

        private void bind(View v) {
            back = v.findViewById(R.id.auth_back);
            title = v.findViewById(R.id.auth_title);
            sub = v.findViewById(R.id.auth_sub);
            nameField = v.findViewById(R.id.auth_name_field);
            emailField = v.findViewById(R.id.auth_email_field);
            passwordField = v.findViewById(R.id.auth_password_field);
            confirmField = v.findViewById(R.id.auth_confirm_field);
            nameLabel = v.findViewById(R.id.auth_name_label);
            emailLabel = v.findViewById(R.id.auth_email_label);
            passwordLabel = v.findViewById(R.id.auth_password_label);
            confirmLabel = v.findViewById(R.id.auth_confirm_label);
            nameEt = v.findViewById(R.id.auth_name);
            emailEt = v.findViewById(R.id.auth_email);
            passwordEt = v.findViewById(R.id.auth_password);
            confirmEt = v.findViewById(R.id.auth_confirm);
            nameError = v.findViewById(R.id.auth_name_error);
            emailError = v.findViewById(R.id.auth_email_error);
            passwordError = v.findViewById(R.id.auth_password_error);
            confirmError = v.findViewById(R.id.auth_confirm_error);
            passwordToggle = v.findViewById(R.id.auth_password_toggle);
            confirmToggle = v.findViewById(R.id.auth_confirm_toggle);
            otpGroup = v.findViewById(R.id.auth_otp_group);
            otpBoxes[0] = v.findViewById(R.id.auth_otp_0);
            otpBoxes[1] = v.findViewById(R.id.auth_otp_1);
            otpBoxes[2] = v.findViewById(R.id.auth_otp_2);
            otpBoxes[3] = v.findViewById(R.id.auth_otp_3);
            otpHint = v.findViewById(R.id.auth_otp_hint);
            otpError = v.findViewById(R.id.auth_otp_error);
            forgotLink = v.findViewById(R.id.auth_forgot_link);
            submit = v.findViewById(R.id.auth_submit);
            submitProgress = v.findViewById(R.id.auth_submit_progress);
            resend = v.findViewById(R.id.auth_resend);
            socialGroup = v.findViewById(R.id.auth_social_group);
            divider = v.findViewById(R.id.auth_divider_text);
            google = v.findViewById(R.id.auth_google);
            switchText = v.findViewById(R.id.auth_switch_text);
            switchAction = v.findViewById(R.id.auth_switch_action);
        }

        private void setup() {
            String m = mode();
            boolean signup = Screen.SIGNUP.equals(m);
            boolean login = Screen.LOGIN.equals(m);
            boolean forgot = Screen.FORGOT.equals(m);
            boolean otp = Screen.OTP.equals(m);
            boolean reset = Screen.RESET_PASSWORD.equals(m);

            back.setOnClickListener(v -> {
                if (nav().hasHistory()) {
                    nav().back();
                } else {
                    nav().replace(Screen.WELCOME);
                }
            });

            // Copy, as in the AuthForm copy map.
            if (signup) {
                setCopy("auth.signupTitle", "auth.signupSub", "auth.signupCta");
            } else if (login) {
                setCopy("auth.loginTitle", "auth.loginSub", "auth.loginCta");
            } else if (forgot) {
                setCopy("auth.forgotTitle", "auth.forgotSub", "auth.forgotCta");
            } else if (otp) {
                String authEmail = nonNull(store().getAuthEmail());
                String target = firstNonEmpty(text(emailEt).trim(), authEmail.trim(),
                        store().getProfile().email);
                setCopy("auth.otpTitle", null, "auth.otpCta");
                sub.setText(t("auth.otpSub", target));
            } else {
                setCopy("auth.resetTitle", "auth.resetSub", "auth.resetCta");
            }

            // signup: name, email, password. login: email, password. forgot: email only.
            // reset: the two password fields. otp: the code boxes and a resend link.
            setShown(nameField, signup);
            setShown(emailField, !otp && !reset);
            setShown(passwordField, signup || login || reset);
            setShown(confirmField, reset);
            setShown(otpGroup, otp);
            setShown(otpHint, otp);
            setShown(otpError, false);
            setShown(forgotLink, login);
            setShown(resend, otp);
            setShown(socialGroup, signup || login);

            nameLabel.setText(t("auth.fullName"));
            nameEt.setHint(t("auth.namePlaceholder"));
            emailLabel.setText(t("auth.email"));
            emailEt.setHint(t("auth.emailPlaceholder"));
            passwordLabel.setText(t(reset ? "auth.newPassword" : "auth.password"));
            passwordEt.setHint(t("auth.pwPlaceholder"));
            confirmLabel.setText(t("auth.confirmPassword"));
            confirmEt.setHint(t("auth.confirmPlaceholder"));
            passwordToggle.setContentDescription(t("ui.showPassword"));
            confirmToggle.setContentDescription(t("ui.showPassword"));
            forgotLink.setText(t("auth.forgotLink"));
            forgotLink.setOnClickListener(v -> nav().go(Screen.FORGOT));

            emailEt.setText(nonNull(store().getAuthEmail()));
            emailEt.setSelection(emailEt.length());

            if (signup || login) {
                divider.setText(t("auth.orDivider"));
                google.setText(t("auth.continueGoogle"));
                google.setOnClickListener(v -> handleSocial());
                if (signup) {
                    switchText.setText(t("auth.alreadyMember"));
                    switchAction.setText(t("auth.loginCta"));
                    switchAction.setOnClickListener(v -> nav().replace(Screen.LOGIN));
                } else {
                    switchText.setText(t("auth.newToGebeta"));
                    switchAction.setText(t("auth.signupCta"));
                    switchAction.setOnClickListener(v -> nav().replace(Screen.SIGNUP));
                }
            }

            nameEt.addTextChangedListener(watch(() -> nameError.setVisibility(View.GONE)));
            emailEt.addTextChangedListener(watch(() -> {
                store().setAuthEmail(text(emailEt));
                emailError.setVisibility(View.GONE);
            }));
            passwordEt.addTextChangedListener(watch(() -> passwordError.setVisibility(View.GONE)));
            confirmEt.addTextChangedListener(watch(() -> confirmError.setVisibility(View.GONE)));
            passwordToggle.setOnClickListener(v -> {
                passwordRevealed = !passwordRevealed;
                reveal(passwordEt, passwordToggle, passwordRevealed);
            });
            confirmToggle.setOnClickListener(v -> {
                confirmRevealed = !confirmRevealed;
                reveal(confirmEt, confirmToggle, confirmRevealed);
            });

            if (otp) {
                setupOtp();
                startResendCountdown();
                resend.setOnClickListener(v -> {
                    startResendCountdown();
                    toast(requireContext(), t("auth.resendToast"));
                });
            }

            submit.setOnClickListener(v -> submit());
        }

        private void setCopy(String titleKey, String subKey, String ctaKey) {
            title.setText(t(titleKey));
            if (subKey != null) {
                sub.setText(t(subKey));
            }
            ctaText = t(ctaKey);
            submit.setText(ctaText);
        }

        private void setupOtp() {
            otpBoxes[0].post(() -> otpBoxes[0].requestFocus());
            for (int n = 0; n < 4; n++) {
                final int index = n;
                final EditText box = otpBoxes[n];
                box.setContentDescription(t("auth.digitLabel", String.valueOf(n + 1)));
                box.addTextChangedListener(new TextWatcher() {
                    @Override
                    public void beforeTextChanged(CharSequence s, int a, int b, int c) {
                    }

                    @Override
                    public void onTextChanged(CharSequence s, int a, int b, int c) {
                    }

                    @Override
                    public void afterTextChanged(Editable e) {
                        onOtpChanged(index, e.toString());
                    }
                });
                box.setOnKeyListener((v, keyCode, event) -> {
                    if (keyCode == KeyEvent.KEYCODE_DEL && event.getAction() == KeyEvent.ACTION_DOWN
                            && text(box).isEmpty() && index > 0) {
                        otpBoxes[index - 1].requestFocus();
                    }
                    return false;
                });
            }
        }

        /** Port of typeCode(). A pasted or multi-digit value spreads over the boxes. */
        private void onOtpChanged(int n, String value) {
            if (otpUpdating) {
                return;
            }
            String digits = value.replaceAll("\\D", "");
            otpUpdating = true;
            if (digits.length() > 1) {
                String next = digits.substring(0, Math.min(4, digits.length()));
                for (int k = 0; k < 4; k++) {
                    otpBoxes[k].setText(k < next.length() ? String.valueOf(next.charAt(k)) : "");
                }
                otpUpdating = false;
                otpBoxes[Math.min(3, next.length())].requestFocus();
                otpError.setVisibility(View.GONE);
                return;
            }
            if (!digits.equals(value)) {
                otpBoxes[n].setText(digits);
            }
            otpUpdating = false;
            otpError.setVisibility(View.GONE);
            if (!digits.isEmpty() && n < 3) {
                otpBoxes[n + 1].requestFocus();
            }
        }

        /** Port of the 30 s resend countdown effect. */
        private void startResendCountdown() {
            resendLeft = RESEND_SECONDS;
            updateResend();
            handler.removeCallbacks(resendTick);
            handler.postDelayed(resendTick, TICK_MS);
        }

        private void tickResend() {
            if (!isAdded() || resendLeft <= 0) {
                return;
            }
            resendLeft--;
            updateResend();
            if (resendLeft > 0) {
                handler.postDelayed(resendTick, TICK_MS);
            }
        }

        private void updateResend() {
            boolean waiting = resendLeft > 0;
            resend.setEnabled(!waiting);
            resend.setTextColor(ContextCompat.getColor(requireContext(),
                    waiting ? R.color.gebeta_muted : R.color.gebeta_cobalt));
            resend.setText(waiting
                    ? t("auth.resendIn", String.format(Locale.ROOT, "%02d", resendLeft))
                    : t("auth.resend"));
        }

        /** Port of handleSocial(): the Google button routes like the React form does. */
        private void handleSocial() {
            if (Screen.SIGNUP.equals(mode()) || store().getAddresses().isEmpty()) {
                nav().go(Screen.LOCATION);
            } else {
                nav().resetTo(Screen.HOME);
            }
        }

        private void reveal(EditText et, ImageView toggle, boolean revealed) {
            int pos = et.getSelectionEnd();
            et.setInputType(InputType.TYPE_CLASS_TEXT | (revealed
                    ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_TEXT_VARIATION_PASSWORD));
            et.setSelection(Math.max(0, Math.min(pos, et.length())));
            toggle.setImageResource(revealed ? R.drawable.ic_eye_off : R.drawable.ic_eye);
            toggle.setContentDescription(t(revealed ? "ui.hidePassword" : "ui.showPassword"));
        }

        /** Port of submit(): the same validation rules and keys as the React form. */
        private void submit() {
            if (loading) {
                return;
            }
            String m = mode();
            boolean signup = Screen.SIGNUP.equals(m);
            boolean forgot = Screen.FORGOT.equals(m);
            boolean otp = Screen.OTP.equals(m);
            boolean reset = Screen.RESET_PASSWORD.equals(m);

            hideErrors();
            boolean ok = true;
            if (otp) {
                if (codeValue().length() < 4) {
                    showError(otpError, t("auth.errCode"));
                    ok = false;
                }
            } else if (reset) {
                String pw = text(passwordEt);
                if (pw.length() < 8) {
                    showError(passwordError, t("auth.errPassword"));
                    ok = false;
                }
                if (!text(confirmEt).equals(pw)) {
                    showError(confirmError, t("auth.errConfirm"));
                    ok = false;
                }
            } else {
                if (signup && text(nameEt).trim().length() < 2) {
                    showError(nameError, t("auth.errName"));
                    ok = false;
                }
                if (!EMAIL.matcher(text(emailEt).trim()).matches()) {
                    showError(emailError, t("auth.errEmail"));
                    ok = false;
                }
                if (!forgot && text(passwordEt).length() < 8) {
                    showError(passwordError, t("auth.errPassword"));
                    ok = false;
                }
            }
            if (!ok) {
                return;
            }
            setLoading(true);
            handler.removeCallbacks(submitRunnable);
            handler.postDelayed(submitRunnable, SUBMIT_DELAY_MS);
        }

        /** Port of the submit timer callback: routes each form as React does. */
        private void completeSubmit() {
            if (!isAdded()) {
                return;
            }
            setLoading(false);
            String m = mode();
            AppStore s = store();
            String email = text(emailEt).trim();
            String name = text(nameEt).trim();
            Context ctx = requireContext();
            if (Screen.SIGNUP.equals(m)) {
                s.setAuthEmail(email);
                Profile cur = s.getProfile();
                s.setProfile(Storage.sanitizeProfile(name, email, cur.phone, cur.avatar));
                s.setOtpPurpose("signup");
                nav().go(Screen.OTP);
            } else if (Screen.FORGOT.equals(m)) {
                s.setAuthEmail(email);
                s.setOtpPurpose("forgot");
                nav().go(Screen.OTP);
            } else if (Screen.OTP.equals(m)) {
                nav().go("forgot".equals(s.getOtpPurpose())
                        ? Screen.RESET_PASSWORD
                        : Screen.LOCATION);
            } else if (Screen.RESET_PASSWORD.equals(m)) {
                passwordEt.setText("");
                confirmEt.setText("");
                toast(ctx, t("auth.pwUpdated"));
                nav().resetTo(Screen.LOGIN);
            } else {
                String first = firstName(s.getProfile().name);
                if (s.getAddresses().isEmpty()) {
                    nav().go(Screen.LOCATION);
                } else {
                    nav().resetTo(Screen.HOME);
                }
                toast(ctx, T.get(ctx, "toast.welcomeBack", first));
            }
        }

        private void setLoading(boolean on) {
            loading = on;
            submit.setEnabled(!on);
            submit.setText(on ? "" : ctaText);
            setShown(submitProgress, on);
        }

        private void hideErrors() {
            nameError.setVisibility(View.GONE);
            emailError.setVisibility(View.GONE);
            passwordError.setVisibility(View.GONE);
            confirmError.setVisibility(View.GONE);
            otpError.setVisibility(View.GONE);
        }

        private void showError(TextView view, String message) {
            view.setText(message);
            view.setVisibility(View.VISIBLE);
        }

        private String codeValue() {
            StringBuilder sb = new StringBuilder();
            for (EditText box : otpBoxes) {
                sb.append(text(box));
            }
            return sb.toString();
        }

        private static String text(EditText et) {
            return et == null || et.getText() == null ? "" : et.getText().toString();
        }

        private static String nonNull(String s) {
            return s == null ? "" : s;
        }

        private static String firstNonEmpty(String... values) {
            for (String v : values) {
                if (v != null && !v.isEmpty()) {
                    return v;
                }
            }
            return "";
        }

        private static TextWatcher watch(Runnable onChange) {
            return new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int a, int b, int c) {
                }

                @Override
                public void onTextChanged(CharSequence s, int a, int b, int c) {
                }

                @Override
                public void afterTextChanged(Editable e) {
                    onChange.run();
                }
            };
        }
    }
}
