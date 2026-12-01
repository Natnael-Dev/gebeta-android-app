package app.gebeta.delivery.screens;

import app.gebeta.delivery.R;
import app.gebeta.delivery.state.Screen;

/** Auth form screen "login". Shared body in AuthGroupSupport.AuthFormBase. */
public class LoginScreen extends AuthGroupSupport.AuthFormBase {

    @Override
    protected String mode() {
        return Screen.LOGIN;
    }

    @Override
    protected int layoutRes() {
        return R.layout.screen_login;
    }
}
