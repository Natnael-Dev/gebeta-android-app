package app.gebeta.delivery.screens;

import app.gebeta.delivery.R;
import app.gebeta.delivery.state.Screen;

/** Auth form screen "reset-password". Shared body in AuthGroupSupport.AuthFormBase. */
public class ResetPasswordScreen extends AuthGroupSupport.AuthFormBase {

    @Override
    protected String mode() {
        return Screen.RESET_PASSWORD;
    }

    @Override
    protected int layoutRes() {
        return R.layout.screen_reset_password;
    }
}
