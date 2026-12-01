package app.gebeta.delivery.screens;

import app.gebeta.delivery.R;
import app.gebeta.delivery.state.Screen;

/** Auth form screen "signup". Shared body in AuthGroupSupport.AuthFormBase. */
public class SignupScreen extends AuthGroupSupport.AuthFormBase {

    @Override
    protected String mode() {
        return Screen.SIGNUP;
    }

    @Override
    protected int layoutRes() {
        return R.layout.screen_signup;
    }
}
