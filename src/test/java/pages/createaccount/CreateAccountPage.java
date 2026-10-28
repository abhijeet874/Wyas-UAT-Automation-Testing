package pages.createaccount;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import pages.login.LoginPage;
import utils.Log;

import java.util.List;

/**
 * Sign-up flow: email login form → "Create an Account" → form (Full Name, Email, Password, Confirm Password,
 * "I Agree" tick, Sign Up) → "OTP Verification" (6 one-digit boxes, Continue)
 * → onboarding → Home. App 1.0.8: the new onboarding (LoginPage.finishOnboarding: role, Device & Recording, every
 * setup step skipped, no device pairing); older builds: 4 questions (Skip / Continue / Done) → "Turn on the Device".
 */
public class CreateAccountPage extends BasePage {

    // Form
    private static final By CREATE_AN_ACCOUNT_LINK = desc("Create an Account");
    private static final By FULL_NAME_LABEL = text("Full Name");
    private static final By SIGN_UP = desc("Sign Up");
    // The tick box has no label; it is the tappable item just before "I Agree to the"
    private static final By AGREE_TICK = AppiumBy.xpath(
            "//android.widget.TextView[@text='I Agree to the']/preceding-sibling::android.view.ViewGroup[1]");
    private static final By FORM_ERROR = AppiumBy.androidUIAutomator(
            "new UiSelector().textMatches(\"(?i).*(do not match|must be at least|already exists|invalid|went wrong).*\")");

    // OTP screen
    private static final By OTP_TITLE = AppiumBy.xpath("//*[@text='OTP Verification' or @content-desc='Verify your email' or @text='Verify your email' or @content-desc='Check your inbox' or @text='Check your inbox'] "
            + "| //android.view.ViewGroup[starts-with(@content-desc,'Verify') and contains(@content-desc,'OTP')]"); // "Verify your email" (sign-up) / "Check your inbox" (password reset) since app 1.0.8
    private static final By CONTINUE = desc("Continue");

    // Onboarding
    private static final By STEP_COUNTER = textMatches("[1-4] / 4");
    private static final By DONE = desc("Done");
    private static final By TURN_ON_DEVICE = text("Turn on the Device");
    private static final By SKIP = desc("Skip");

    /** From any screen (logs out if needed), opens the empty Create an Account form. */
    public CreateAccountPage open() {
        new LoginPage().openEmailLoginForm();
        Log.info("Opening Create an Account");
        tap(CREATE_AN_ACCOUNT_LINK);
        waitForVisible(FULL_NAME_LABEL);
        return this;
    }

    public boolean isFormShown() {
        return appears(FULL_NAME_LABEL, 10) && isVisible(SIGN_UP);
    }

    // ---- Form ----

    /** Fields in screen order: 0 Full Name, 1 Email, 2 Password, 3 Confirm Password. */
    private WebElement field(int index) {
        waitForVisible(className("android.widget.EditText"));
        List<WebElement> fields = driver.findElements(className("android.widget.EditText"));
        return fields.get(index);
    }

    private void type(int index, String value) {
        WebElement box = field(index);
        box.clear();
        if (!value.isEmpty()) {
            box.sendKeys(value);
        }
    }

    public CreateAccountPage fillForm(String fullName, String email, String password, String confirmPassword) {
        type(0, fullName);
        type(1, email);
        type(2, password);
        type(3, confirmPassword);
        return this;
    }

    /** Ticks "I Agree…" and checks the box really got ticked (a tap is sometimes lost on a slow phone). */
    public CreateAccountPage tickAgree() {
        setTickBox(AGREE_TICK, true, "I Agree to the Terms and Conditions & Privacy Policy");
        return this;
    }

    public boolean isSignUpEnabled() {
        return Boolean.parseBoolean(waitForVisible(SIGN_UP).getAttribute("enabled"));
    }

    public void tapSignUp() {
        tap(SIGN_UP);
    }

    public String formError() {
        return waitForVisible(FORM_ERROR, 15).getText();
    }

    // ---- OTP ----

    public boolean isOtpScreenShown() {
        return appears(OTP_TITLE, 20);
    }

    /** Each of the 6 boxes takes one digit, so the code is typed box by box. */
    public void enterOtp(String code) {
        waitForVisible(OTP_TITLE);
        Log.info("Typing the OTP into the 6 boxes");
        List<WebElement> boxes = driver.findElements(className("android.widget.EditText"));
        for (int i = 0; i < code.length(); i++) {
            boxes.get(i).sendKeys(String.valueOf(code.charAt(i)));
        }
        tap(CONTINUE);
    }

    // ---- Onboarding ----

    private static final By NEW_ONBOARDING = AppiumBy.xpath("//*[@content-desc='Skip intro' or @content-desc='Skip this step' "
            + "or @text='Meet Oneverse.' or @text='What do you mainly do?']");

    public boolean isOnboardingShown() {
        try {
            waitForFirstOf(30, NEW_ONBOARDING, STEP_COUNTER);
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    /** Answers the 4 questions with the given choices (one per step) and skips the device setup. */
    public void completeOnboarding(List<String> answers) {
        if (isVisible(NEW_ONBOARDING)) {
            new pages.login.LoginPage().finishOnboarding();
            return;
        }
        for (int step = 0; step < answers.size(); step++) {
            waitForVisible(textMatches((step + 1) + " / 4"));
            Log.info("Onboarding " + (step + 1) + "/4: choosing " + answers.get(step));
            tap(desc(answers.get(step)));
            tap(step == answers.size() - 1 ? DONE : CONTINUE);
        }
        skipDeviceSetup();
    }

    /** "Turn on the Device" asks to pair the hardware; skipped while no device is used. */
    public void skipDeviceSetup() {
        waitForVisible(TURN_ON_DEVICE, 20);
        Log.info("Skipping device setup");
        tap(SKIP);
    }

    private static By textMatches(String regex) {
        return AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"" + regex + "\")");
    }
}
