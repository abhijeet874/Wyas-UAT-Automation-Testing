package pages.login;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Log;

import java.util.List;

/**
 * Everything on the way into the app.
 * App 1.0.8 (2026-10-22): logged out = sign-in options ("Continue with Google / Microsoft / Apple", "Continue with
 * Email"; there is no Welcome / "Get Started" screen any more) → email login form ("Continue with email" header,
 * Email, Password + eye toggle, Forgot Password?, Log In, Create an Account). The FIRST login of an account (and
 * every new account) shows a new onboarding: intro ("Skip intro") → "Meet Oneverse." Continue → "What do you mainly
 * do?" → "What should we setup first?" (Speech & Typing / Device & Recording) → "Device: step n of 3" / "App: step n
 * of 7" steps ("Skip this step") → "Now for your recordings…" ("I'll do it later") → "All set…" ("Enter Oneverse").
 * {@link #finishOnboarding()} goes through it choosing Device & Recording and skipping the device pairing (a test
 * never pairs the device from a new account). Home: avatar button "Account and settings" opens My Profile.
 */
public class LoginPage extends BasePage {

    // Welcome and sign-in options
    private static final By GET_STARTED = desc("Get Started");
    private static final By CONTINUE_WITH_EMAIL = desc("Continue with Email");
    // "Continue with Google" since app 1.0.8 ("Connect with Google" before)
    private static final By CONNECT_WITH_GOOGLE = AppiumBy.androidUIAutomator(
            "new UiSelector().descriptionMatches(\"(Continue|Connect) with Google\")");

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
    // "Forgot your password?" since app 1.0.8 ("Forgot Password" before)
    private static final By FORGOT_TITLE = AppiumBy.androidUIAutomator("new UiSelector().descriptionMatches(\"Forgot (your )?[Pp]assword[?]?\")");

    // Screens a half-finished sign-up can leave the app on
    private static final By SIGN_UP_FORM = text("Full Name");
    private static final By OTP_SCREEN = AppiumBy.xpath("//*[@text='OTP Verification' or @content-desc='Verify your email' or @text='Verify your email' or @content-desc='Check your inbox' or @text='Check your inbox'] "
            + "| //android.view.ViewGroup[starts-with(@content-desc,'Verify') and contains(@content-desc,'OTP')]"); // "Verify your email" (sign-up) / "Check your inbox" (password reset) since app 1.0.8
    private static final By ONBOARDING = AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"[1-4] / 4\")");
    private static final By DEVICE_SETUP = text("Turn on the Device");
    private static final By SKIP = desc("Skip");

    // New onboarding (app 1.0.8), shown at the first login of an account
    private static final By NEW_ONBOARDING = AppiumBy.xpath("//*[@content-desc='Skip intro' or @content-desc='Skip this step' "
            + "or @content-desc=\"I'll do it later\" or @content-desc='Enter Oneverse' or @text='Meet Oneverse.']");
    /** Role chosen on "What do you mainly do?". */
    public static final String ONBOARDING_ROLE = "Engineering / IT";

    // Logged in: the bottom "Home" tab only exists inside the app (stable even when the Home layout changes;
    // the old "Hello <name>" greeting was removed from Home on 2026-10-13), and the avatar labelled with the
    // first initial opens My Profile, which shows the account's name and email
    private static final By HOME_TAB = desc("Home");
    private static final By MY_PROFILE = text("My Profile");
    private static final By PROFILE_EMAIL = AppiumBy.xpath("(//android.widget.TextView[contains(@text,'@')])[1]");
    private static final By PROFILE_NAME = AppiumBy.xpath(
            "(//android.widget.TextView[contains(@text,'@')])[1]/preceding-sibling::android.widget.TextView[1]");
    // "Account and settings" since app 1.0.8 (the first initial, e.g. "A", before)
    private static final By AVATAR = AppiumBy.androidUIAutomator(
            "new UiSelector().clickable(true).descriptionMatches(\"^(Account and settings|[A-Z])$\")");
    private static final By LOG_OUT = desc("Log Out");

    // ---- State ----

    /** Logged in = Home (bottom tabs) or My Profile is on screen. */
    public boolean isLoggedIn() {
        try {
            if (waitForFirstOf(15, HOME_TAB, MY_PROFILE, NEW_ONBOARDING) == NEW_ONBOARDING) {
                finishOnboarding();
            }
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
        for (int attempt = 0; attempt < 3 && !isVisible(MY_PROFILE); attempt++) {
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

    /**
     * The logged-out start screen: the sign-in options since app 1.0.8 (the Welcome screen with "Get Started"
     * on older builds).
     */
    public boolean isWelcomeScreenShown() {
        try {
            waitForFirstOf(15, CONNECT_WITH_GOOGLE, GET_STARTED);
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    /**
     * Goes through the new onboarding (first login of an account): role → "Device & Recording" → skips every step,
     * including the device pairing → "I'll do it later" → "Enter Oneverse" → Home. Taps go straight to the elements
     * (BasePage.tap() would skip tour cards). Nothing to do when Home is already shown.
     */
    public void finishOnboarding() {
        Log.info("New onboarding on screen: choosing Device & Recording, skipping the setup steps");
        for (int step = 0; step < 30; step++) {
            By shown;
            try {
                shown = waitForFirstOf(15, HOME_TAB, NEW_ONBOARDING, CONTINUE);
            } catch (TimeoutException e) {
                throw new IllegalStateException("Stuck in the onboarding. On screen: " + describeScreen());
            }
            if (shown == HOME_TAB && !isVisible(NEW_ONBOARDING)) {
                Log.info("Onboarding done, Home is shown");
                return;
            }
            if (isVisible(desc("Enter Oneverse"))) {
                click(desc("Enter Oneverse"));
            } else if (isVisible(desc("I'll do it later"))) {
                click(desc("I'll do it later")); // "Now for your recordings…": do not connect a device
            } else if (isVisible(desc("Skip intro"))) {
                click(desc("Skip intro"));
            } else if (isVisible(text("What do you mainly do?"))) {
                Log.info("Onboarding: role " + ONBOARDING_ROLE);
                click(desc(ONBOARDING_ROLE));
                click(CONTINUE);
            } else if (isVisible(desc("Device & Recording")) && isVisible(desc("Speech & Typing"))) {
                Log.info("Onboarding: setting up Device & Recording first");
                click(desc("Device & Recording"));
                click(CONTINUE);
            } else if (isVisible(desc("Skip this step"))) {
                click(desc("Skip this step")); // device pairing and the Speech & Typing steps are not done by tests
            } else if (isVisible(text("Meet Oneverse.")) || isVisible(CONTINUE)) {
                click(CONTINUE);
            }
            pause(1500);
        }
        throw new IllegalStateException("The onboarding did not end within 30 screens. On screen: " + describeScreen());
    }

    private static final By CONTINUE = desc("Continue");

    private void click(By locator) {
        waitForVisible(locator).click();
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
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
                screen = waitForFirstOf(20, LOG_IN_BUTTON, NEW_ONBOARDING, HOME_TAB, MY_PROFILE, GET_STARTED,
                        CONNECT_WITH_GOOGLE, SEND_OTP, SIGN_UP_FORM, OTP_SCREEN, ONBOARDING, DEVICE_SETUP);
            } catch (TimeoutException e) {
                throw new IllegalStateException("Could not recognise the screen while going to the email login form."
                        + " On screen: " + describeScreen());
            }
            if (screen == LOG_IN_BUTTON) {
                Log.info("On the email login form");
                return this;
            } else if (screen == NEW_ONBOARDING) {
                finishOnboarding();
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
     * From wherever the app is, ends on the logged-out start screen (sign-in options since app 1.0.8, Welcome with
     * "Get Started" before), logging out first if needed.
     * Sign-in options, the email form and the other logged-out screens go back towards it.
     */
    public LoginPage openWelcomeScreen() {
        for (int step = 0; step < 8; step++) {
            if (!isAppInFront()) {
                bringAppToFront();
            }
            By screen;
            try {
                screen = waitForFirstOf(20, GET_STARTED, CONNECT_WITH_GOOGLE, NEW_ONBOARDING, HOME_TAB, MY_PROFILE,
                        ONBOARDING, DEVICE_SETUP, LOG_IN_BUTTON, SEND_OTP, SIGN_UP_FORM, OTP_SCREEN);
            } catch (TimeoutException e) {
                throw new IllegalStateException("Could not recognise the screen while going to the Welcome screen."
                        + " On screen: " + describeScreen());
            }
            if (screen == GET_STARTED || screen == CONNECT_WITH_GOOGLE) {
                Log.info(screen == GET_STARTED ? "On the Welcome screen" : "On the sign-in options (the start screen since app 1.0.8)");
                return this;
            } else if (screen == NEW_ONBOARDING) {
                finishOnboarding();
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
        scrollToLogOut();
        tap(LOG_OUT);
        // A brand-new account shows a tour card on My Profile that can swallow the tap: skip it and tap again,
        // as a plain tap on the button's centre
        for (int attempt = 0; attempt < 2 && !isWelcomeScreenShown(); attempt++) {
            dismissTipIfShown();
            if (isVisible(LOG_OUT)) {
                org.openqa.selenium.Rectangle r = driver.findElement(LOG_OUT).getRect();
                driver.executeScript("mobile: clickGesture",
                        java.util.Map.of("x", r.x + r.width / 2, "y", r.y + r.height / 2));
            }
        }
        if (!isWelcomeScreenShown()) {
            throw new IllegalStateException("Log Out did not reach the sign-in screen. On screen: " + describeScreen());
        }
    }

    /** My Profile can be taller than the screen (plan banners): scroll down until Log Out is shown. */
    private void scrollToLogOut() {
        if (appears(LOG_OUT, 3)) {
            return;
        }
        try {
            driver.findElement(AppiumBy.androidUIAutomator("new UiScrollable(new UiSelector().scrollable(true))"
                    + ".scrollIntoView(new UiSelector().description(\"Log Out\"))"));
        } catch (org.openqa.selenium.NoSuchElementException e) {
            org.openqa.selenium.Dimension size = driver.manage().window().getSize();
            driver.executeScript("mobile: swipeGesture", java.util.Map.of("left", size.width / 10, "top", size.height / 4,
                    "width", size.width * 8 / 10, "height", size.height / 2, "direction", "up", "percent", 0.9));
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
        return appears(FORGOT_TITLE, 10) && isVisible(SEND_OTP);
    }
}
