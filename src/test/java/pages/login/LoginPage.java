package pages.login;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Log;

import java.util.List;

/**
 * Everything on the way into the app:
 * Welcome ("Get Started") → sign-in options (Google / Microsoft / Apple / "Continue with Email")
 * → email login form (Email, Password + eye toggle, Forgot Password?, Log In, Create an Account).
 * Also knows how to tell that the user is logged in (Home greeting) and how to log out (avatar → Log Out).
 */
public class LoginPage extends BasePage {

    // Welcome and sign-in options
    private static final By GET_STARTED = desc("Get Started");
    private static final By CONTINUE_WITH_EMAIL = desc("Continue with Email");
    private static final By CONNECT_WITH_GOOGLE = desc("Connect with Google");

    // Email login form
    private static final By EMAIL_FIELD = text("Email");
    private static final By LOG_IN_BUTTON = desc("Log In");
    private static final By FORGOT_PASSWORD = desc("Forgot Password?");
    private static final By PASSWORD_EYE = AppiumBy.xpath(
            "(//android.widget.EditText)[2]/../android.view.ViewGroup[@clickable='true']");
    // The error appears in place of the "Forgot Password?" link row
    private static final By ERROR_MESSAGE = AppiumBy.androidUIAutomator(
            "new UiSelector().textMatches(\"(?i).*(invalid|wrong|went wrong|error|incorrect).*\")");

    // Forgot Password screen
    private static final By SEND_OTP = desc("Send OTP");

    // Screens a half-finished sign-up can leave the app on
    private static final By SIGN_UP_FORM = text("Full Name");
    private static final By OTP_SCREEN = text("OTP Verification");
    private static final By ONBOARDING = AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"[1-4] / 4\")");
    private static final By DEVICE_SETUP = text("Turn on the Device");
    private static final By SKIP = desc("Skip");

    // Logged in: the bottom "Home" tab only exists inside the app (stable even when the Home layout changes;
    // the old "Hello <name>" greeting was removed from Home on 2026-10-13), and the avatar labelled with the
    // first initial opens My Profile, which shows the account's name and email
    private static final By HOME_TAB = desc("Home");
    private static final By MY_PROFILE = text("My Profile");
    private static final By PROFILE_EMAIL = AppiumBy.xpath("(//android.widget.TextView[contains(@text,'@')])[1]");
    private static final By PROFILE_NAME = AppiumBy.xpath(
            "(//android.widget.TextView[contains(@text,'@')])[1]/preceding-sibling::android.widget.TextView[1]");
    private static final By AVATAR = AppiumBy.androidUIAutomator(
            "new UiSelector().clickable(true).descriptionMatches(\"^[A-Z]$\")");
    private static final By LOG_OUT = desc("Log Out");

    // ---- State ----

    /** Logged in = Home (bottom tabs) or My Profile is on screen. */
    public boolean isLoggedIn() {
        try {
            waitForFirstOf(15, HOME_TAB, MY_PROFILE);
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    /** True when Home itself (avatar + bottom tabs) is open, not another tab. */
    public boolean isOnHome() {
        return appears(HOME_TAB, 10) && appears(AVATAR, 5);
    }

    /** Opens My Profile from Home (closing first-visit tips; the avatar tap is retried once). */
    public void openProfile() {
        dismissTipIfShown();
        if (!isVisible(AVATAR) && isVisible(HOME_TAB)) {
            tap(HOME_TAB); // the avatar is only on the Home tab
        }
        for (int attempt = 0; attempt < 2 && !isVisible(MY_PROFILE); attempt++) {
            tap(AVATAR);
            appears(MY_PROFILE, 8);
        }
        // Seen 2026-10-13 with the "Hello <name>" Home layout: an element click on the avatar does nothing,
        // a plain tap on its centre works
        if (!isVisible(MY_PROFILE) && isVisible(AVATAR)) {
            org.openqa.selenium.Rectangle r = driver.findElement(AVATAR).getRect();
            driver.executeScript("mobile: clickGesture",
                    java.util.Map.of("x", r.x + r.width / 2, "y", r.y + r.height / 2));
            appears(MY_PROFILE, 8);
        }
        if (!isVisible(MY_PROFILE)) {
            throw new IllegalStateException("My Profile did not open from the avatar. On screen: " + describeScreen());
        }
    }

    /** Name and email shown on My Profile: [name, email]. Leaves My Profile open. */
    public String[] profileNameAndEmail() {
        openProfile();
        return new String[]{textOf(PROFILE_NAME), textOf(PROFILE_EMAIL)};
    }

    /** From My Profile back to Home. */
    public void closeProfile() {
        driver.navigate().back();
        if (!appears(HOME_TAB, 10)) {
            throw new IllegalStateException("Back from My Profile did not reach Home. On screen: " + describeScreen());
        }
    }

    public boolean isWelcomeScreenShown() {
        return appears(GET_STARTED, 15);
    }

    public boolean isEmailFormShown() {
        return appears(LOG_IN_BUTTON, 10) && isVisible(EMAIL_FIELD);
    }

    // ---- Getting to the email form ----

    /**
     * From wherever the app is (Home, Welcome, sign-in options, email form, Forgot Password),
     * ends on the email login form, logging out first if needed.
     */
    public LoginPage openEmailLoginForm() {
        for (int step = 0; step < 8; step++) {
            if (!isAppInFront()) {
                bringAppToFront();
            }
            By screen;
            try {
                screen = waitForFirstOf(20, LOG_IN_BUTTON, HOME_TAB, MY_PROFILE, GET_STARTED, CONNECT_WITH_GOOGLE,
                        SEND_OTP, SIGN_UP_FORM, OTP_SCREEN, ONBOARDING, DEVICE_SETUP);
            } catch (TimeoutException e) {
                throw new IllegalStateException("Could not recognise the screen while going to the email login form."
                        + " On screen: " + describeScreen());
            }
            if (screen == LOG_IN_BUTTON) {
                Log.info("On the email login form");
                return this;
            } else if (screen == HOME_TAB || screen == MY_PROFILE) {
                Log.info("Logged in (" + (screen == HOME_TAB ? "Home" : "My Profile") + "), logging out");
                logOut();
            } else if (screen == GET_STARTED) {
                Log.info("Welcome screen, tapping Get Started");
                tap(GET_STARTED);
            } else if (screen == CONNECT_WITH_GOOGLE) {
                Log.info("Sign-in options, tapping Continue with Email");
                tap(CONTINUE_WITH_EMAIL);
            } else if (screen == ONBOARDING || screen == DEVICE_SETUP) {
                Log.info("Unfinished onboarding from an earlier sign-up, tapping Skip");
                tap(SKIP);
            } else {
                Log.info("On " + (screen == SEND_OTP ? "Forgot Password" : screen == OTP_SCREEN ? "OTP Verification"
                        : "Create an Account") + ", going back");
                driver.navigate().back();
            }
        }
        throw new IllegalStateException("Could not reach the email login form after 8 screens. On screen: "
                + describeScreen());
    }

    /**
     * From wherever the app is, ends on the Welcome screen ("Get Started"), logging out first if needed.
     * Sign-in options, the email form and the other logged-out screens go back towards it.
     */
    public LoginPage openWelcomeScreen() {
        for (int step = 0; step < 8; step++) {
            if (!isAppInFront()) {
                bringAppToFront();
            }
            By screen;
            try {
                screen = waitForFirstOf(20, GET_STARTED, HOME_TAB, MY_PROFILE, ONBOARDING, DEVICE_SETUP,
                        CONNECT_WITH_GOOGLE, LOG_IN_BUTTON, SEND_OTP, SIGN_UP_FORM, OTP_SCREEN);
            } catch (TimeoutException e) {
                throw new IllegalStateException("Could not recognise the screen while going to the Welcome screen."
                        + " On screen: " + describeScreen());
            }
            if (screen == GET_STARTED) {
                Log.info("On the Welcome screen");
                return this;
            } else if (screen == HOME_TAB || screen == MY_PROFILE) {
                Log.info("Logged in, logging out");
                logOut();
            } else if (screen == ONBOARDING || screen == DEVICE_SETUP) {
                Log.info("Unfinished onboarding, tapping Skip");
                tap(SKIP);
            } else {
                driver.navigate().back();
            }
        }
        throw new IllegalStateException("Could not reach the Welcome screen. On screen: " + describeScreen());
    }

    public void tapGetStarted() {
        tap(GET_STARTED);
        waitForVisible(CONNECT_WITH_GOOGLE);
    }

    public void tapContinueWithEmail() {
        tap(CONTINUE_WITH_EMAIL);
        waitForVisible(LOG_IN_BUTTON);
    }

    /** True when the sign-in options screen shows this option (e.g. "Connect with Google"). */
    public boolean isSignInOptionShown(String option) {
        return appears(desc(option), 10);
    }

    public boolean isSignInOptionsScreenShown() {
        return appears(CONNECT_WITH_GOOGLE, 10) && !isVisible(LOG_IN_BUTTON);
    }

    /** Android Back from the email form. */
    public void goBack() {
        driver.navigate().back();
    }

    /**
     * Home avatar → My Profile → Log Out (no confirmation pop-up).
     * Right after launch Home can be visible before it accepts taps, so the avatar tap is retried once.
     * A brand-new account shows first-visit tips on Home; they are closed first.
     */
    public void logOut() {
        Log.info("Logging out (avatar → Log Out)");
        if (!isVisible(LOG_OUT)) {
            openProfile();
        }
        tap(LOG_OUT);
        // A brand-new account shows a tour card on My Profile that can swallow the tap: skip it and tap again,
        // as a plain tap on the button's centre
        for (int attempt = 0; attempt < 2 && !appears(GET_STARTED, 6); attempt++) {
            dismissTipIfShown();
            if (isVisible(LOG_OUT)) {
                org.openqa.selenium.Rectangle r = driver.findElement(LOG_OUT).getRect();
                driver.executeScript("mobile: clickGesture",
                        java.util.Map.of("x", r.x + r.width / 2, "y", r.y + r.height / 2));
            }
        }
        if (!appears(GET_STARTED, 10)) {
            throw new IllegalStateException("Log Out did not reach the Welcome screen. On screen: " + describeScreen());
        }
    }

    /**
     * Makes sure the app ends logged in as the test account from credentials.properties
     * (logging out whoever else is logged in). Used after scenarios that log out or sign up.
     */
    public void ensureTestAccountLoggedIn(String email, String password) {
        if (isLoggedIn()) {
            String shownEmail = profileNameAndEmail()[1];
            if (shownEmail.equalsIgnoreCase(email)) {
                Log.info("Test account " + email + " is logged in");
                closeProfile();
                return;
            }
            Log.info("Logged in as " + shownEmail + ", switching back to the test account");
            logOut();
        } else {
            Log.info("Logging the test account back in");
        }
        openEmailLoginForm();
        logIn(email, password);
        if (!isLoggedIn()) {
            throw new IllegalStateException("Could not log back in as the test account " + email
                    + ". On screen: " + describeScreen());
        }
    }

    // ---- Email form actions ----

    private List<WebElement> fields() {
        return driver.findElements(className("android.widget.EditText"));
    }

    private WebElement emailBox() {
        waitForVisible(className("android.widget.EditText"));
        return fields().get(0);
    }

    private WebElement passwordBox() {
        waitForVisible(className("android.widget.EditText"));
        return fields().get(1);
    }

    public LoginPage enterEmail(String email) {
        WebElement box = emailBox();
        box.clear();
        if (!email.isEmpty()) {
            box.sendKeys(email);
        }
        return this;
    }

    public LoginPage enterPassword(String password) {
        WebElement box = passwordBox();
        box.clear();
        if (!password.isEmpty()) {
            box.sendKeys(password);
        }
        return this;
    }

    public void tapLogIn() {
        tap(LOG_IN_BUTTON);
    }

    public void logIn(String email, String password) {
        Log.info("Logging in as " + email);
        enterEmail(email).enterPassword(password).tapLogIn();
    }

    public boolean isLogInEnabled() {
        return Boolean.parseBoolean(waitForVisible(LOG_IN_BUTTON).getAttribute("enabled"));
    }

    public String errorMessage() {
        return waitForVisible(ERROR_MESSAGE, 15).getText();
    }

    /** What the password box shows right now: dots while hidden, the real text when shown. */
    public String passwordBoxText() {
        return passwordBox().getText();
    }

    public void tapPasswordEye() {
        tap(PASSWORD_EYE);
    }

    public void tapForgotPassword() {
        tap(FORGOT_PASSWORD);
    }

    public boolean isForgotPasswordScreenShown() {
        return appears(desc("Forgot Password"), 10) && isVisible(SEND_OTP);
    }
}
