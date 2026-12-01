package app.gebeta.delivery.screens;

import app.gebeta.delivery.R;
import app.gebeta.delivery.state.Screen;

/** Auth form screen "otp". Shared body in AuthGroupSupport.AuthFormBase. */
public class OtpScreen extends AuthGroupSupport.AuthFormBase {

    @Override
    protected String mode() {
        return Screen.OTP;
    }

    @Override
    protected int layoutRes() {
        return R.layout.screen_otp;
    }
}
