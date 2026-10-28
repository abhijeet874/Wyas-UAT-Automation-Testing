package pages.loginflows;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Log;

import java.util.List;

/**
 * Password reset, started from the email login form:
 * `Forgot Password?` → "Forgot Password" (email box, `Send OTP`) → "OTP Verification" (6 one-digit boxes,
 * `Continue`; a wrong code shows "Incorrect OTP entered") → "Create New Password" (New, Confirm, `Continue`)
 * → "Password Updated" / "Your password has been successfully changed" → `Done` → Welcome screen.
 * The OTP email's subject is "Your Oneverse password reset OTP".
 */
public class ForgotPasswordPage extends BasePage {

    public static final String RESET_MAIL_SUBJECT = "password reset OTP";

    private static final By FORGOT_PASSWORD_LINK = desc("Forgot Password?");
    // "Forgot your password?" since app 1.0.8 ("Forgot Password" before)
    private static final By FORGOT_PASSWORD_TITLE = AppiumBy.androidUIAutomator("new UiSelector().descriptionMatches(\"Forgot (your )?[Pp]assword[?]?\")");
    private static final By SEND_OTP = desc("Send OTP");
    private static final By OTP_TITLE = AppiumBy.xpath("//*[@text='OTP Verification' or @content-desc='Verify your email' or @text='Verify your email' or @content-desc='Check your inbox' or @text='Check your inbox'] "
            + "| //android.view.ViewGroup[starts-with(@content-desc,'Verify') and contains(@content-desc,'OTP')]"); // "Verify your email" (sign-up) / "Check your inbox" (password reset) since app 1.0.8
    private static final By OTP_ERROR = text("Incorrect OTP entered");
    private static final By CONTINUE = desc("Continue");
    // "Create a new password" since app 1.0.8 ("Create New Password" before)
    private static final By CREATE_NEW_PASSWORD = AppiumBy.xpath("//*[@text='Create New Password' or @content-desc='Create a new password' "
            + "or @text='Create a new password']");
    private static final By PASSWORD_UPDATED = text("Password Updated");
    private static final By DONE = desc("Done");
    private static final By FIELD = className("android.widget.EditText");

    /** From the email login form: Forgot Password? → email → Send OTP → OTP Verification. */
    public void requestResetFor(String email) {
        Log.info("Forgot Password for " + email);
        tap(FORGOT_PASSWORD_LINK);
        if (!appears(FORGOT_PASSWORD_TITLE, 10)) {
            throw new IllegalStateException("The Forgot Password screen did not open. On screen: " + describeScreen());
        }
        waitForVisible(FIELD).sendKeys(email);
        tap(SEND_OTP);
        if (!appears(OTP_TITLE, 30)) {
            throw new IllegalStateException("No OTP Verification screen after Send OTP. On screen: " + describeScreen());
        }
    }

    /** Types the code box by box (each box takes one digit) and taps Continue. */
    public void enterOtp(String code) {
        waitForVisible(OTP_TITLE);
        List<WebElement> boxes = driver.findElements(FIELD);
        for (int i = 0; i < code.length(); i++) {
            boxes.get(i).clear();
            boxes.get(i).sendKeys(String.valueOf(code.charAt(i)));
        }
        tap(CONTINUE);
    }

    public boolean isOtpErrorShown() {
        return appears(OTP_ERROR, 10);
    }

    public boolean isStillOnOtpScreen() {
        return isVisible(OTP_TITLE);
    }

    public boolean isCreateNewPasswordShown() {
        return appears(CREATE_NEW_PASSWORD, 20);
    }

    /** Create New Password: same value in New and Confirm → Continue. */
    public void setNewPassword(String password) {
        Log.info("Setting a new password");
        List<WebElement> fields = driver.findElements(FIELD);
        fields.get(0).sendKeys(password);
        fields.get(1).sendKeys(password);
        tap(CONTINUE);
    }

    public boolean isPasswordUpdatedShown() {
        return appears(PASSWORD_UPDATED, 20);
    }

    public void tapDone() {
        tap(DONE);
    }
}
