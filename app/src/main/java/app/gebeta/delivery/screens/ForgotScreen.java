package app.gebeta.delivery.screens;

import app.gebeta.delivery.R;
import app.gebeta.delivery.state.Screen;

/** Auth form screen "forgot". Shared body in AuthGroupSupport.AuthFormBase. */
public class ForgotScreen extends AuthGroupSupport.AuthFormBase {

    @Override
    protected String mode() {
        return Screen.FORGOT;
    }

    @Override
    protected int layoutRes() {
        return R.layout.screen_forgot;
    }
}
