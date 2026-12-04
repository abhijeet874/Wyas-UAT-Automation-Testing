package pages.login;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Log;

import java.util.List;

public class LoginPage extends BasePage {
    private static final By GET_STARTED = desc("Get Started");
    private static final By CONTINUE_WITH_EMAIL = desc("Continue with Email");

    private static final By CONNECT_WITH_GOOGLE = AppiumBy.androidUIAutomator(
            "new UiSelector().descriptionMatches(\"(Continue|Connect) with Google\")");

    private static final By EMAIL_FIELD = text("Email");
    private static final By LOG_IN_BUTTON = desc("Log In");
    private static final By FORGOT_PASSWORD = desc("Forgot Password?");
    private static final By PASSWORD_EYE = AppiumBy.xpath(
            "(//android.widget.EditText)[2]/../android.view.ViewGroup[@clickable='true']");

    private static final By ERROR_MESSAGE = AppiumBy.androidUIAutomator(
            "new UiSelector().textMatches(\"(?i).*(invalid|wrong|went wrong|error|incorrect).*\")");

    private static final By SEND_OTP = desc("Send OTP");

    private static final By FORGOT_TITLE = AppiumBy.androidUIAutomator("new UiSelector().descriptionMatches(\"Forgot (your )?[Pp]assword[?]?\")");

    private static final By SIGN_UP_FORM = text("Full Name");
    private static final By OTP_SCREEN = AppiumBy.xpath("//*[@text='OTP Verification' or @content-desc='Verify your email' or @text='Verify your email' or @content-desc='Check your inbox' or @text='Check your inbox'] "
            + "| //android.view.ViewGroup[starts-with(@content-desc,'Verify') and contains(@content-desc,'OTP')]");
    private static final By ONBOARDING = AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"[1-4] / 4\")");
    private static final By DEVICE_SETUP = text("Turn on the Device");
    private static final By SKIP = desc("Skip");

    private static final By NEW_ONBOARDING = AppiumBy.xpath("//*[@content-desc='Skip intro' or @content-desc='Skip this step' "
            + "or @content-desc=\"I'll do it later\" or @content-desc='Enter Oneverse' or @text='Meet Oneverse.' "
            + "or @content-desc='Enter WYAS' or @text='Meet WYAS.']");

    public static final String ONBOARDING_ROLE = "Engineering / IT";

    private static final By MY_PROFILE = text("My Profile");
    private static final By PROFILE_EMAIL = AppiumBy.xpath("(//android.widget.TextView[contains(@text,'@')])[1]");
    private static final By PROFILE_NAME = AppiumBy.xpath(
            "(//android.widget.TextView[contains(@text,'@')])[1]/preceding-sibling::android.widget.TextView[1]");

    private static final By AVATAR = AppiumBy.androidUIAutomator(
            "new UiSelector().clickable(true).descriptionMatches(\"^(Account and settings.*|[A-Z])$\")");
    private static final By LOG_OUT = desc("Log Out");
    private static final By LOG_OUT_CONFIRM = AppiumBy.androidUIAutomator(
            "new UiSelector().clickable(true).description(\"Log out\")");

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

    public boolean isOnHome() {
        return appears(HOME_TAB, 10) && appears(AVATAR, 5);
    }

    public void openProfile() {
        dismissTipIfShown();
        if (!isVisible(AVATAR) && isVisible(HOME_TAB)) {
            tap(HOME_TAB);
        }
        for (int attempt = 0; attempt < 3 && !isVisible(MY_PROFILE); attempt++) {
            tap(AVATAR);
            appears(MY_PROFILE, 8);
        }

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

    public String[] profileNameAndEmail() {
        openProfile();
        return new String[]{textOf(PROFILE_NAME), textOf(PROFILE_EMAIL)};
    }

    public void closeProfile() {
        driver.navigate().back();
        if (!appears(HOME_TAB, 10)) {
            throw new IllegalStateException("Back from My Profile did not reach Home. On screen: " + describeScreen());
        }
    }

    public boolean isWelcomeScreenShown() {
        try {
            waitForFirstOf(15, CONNECT_WITH_GOOGLE, GET_STARTED);
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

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
            if (isVisible(ENTER_APP)) {
                click(ENTER_APP);
            } else if (isVisible(desc("I'll do it later"))) {
                click(desc("I'll do it later"));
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
                click(desc("Skip this step"));
            } else if (isVisible(MEET_SCREEN) || isVisible(CONTINUE)) {
                click(CONTINUE);
            }
            pause(1500);
        }
        throw new IllegalStateException("The onboarding did not end within 30 screens. On screen: " + describeScreen());
    }

    private static final By CONTINUE = desc("Continue");
    private static final By ENTER_APP = AppiumBy.androidUIAutomator("new UiSelector().descriptionMatches(\"Enter (Oneverse|WYAS)\")");
    private static final By MEET_SCREEN = AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"Meet (Oneverse|WYAS)[.]\")");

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

    public void signInWithGoogle(String googleEmail, int accountPosition) {
        tap(CONNECT_WITH_GOOGLE);
        waitForVisible(text("Choose an account"), 30);
        Log.info("Google account chooser open, choosing " + googleEmail);
        By account = AppiumBy.androidUIAutomator("new UiSelector().textContains(\"" + googleEmail + "\")");
        if (appears(account, 5)) {
            tap(account);
        } else {
            org.openqa.selenium.Dimension screen = driver.manage().window().getSize();
            int y = screen.height * (1030 + 190 * (accountPosition - 1)) / 2340;
            Log.info("Account rows are not exposed by the browser, tapping row " + accountPosition);
            driver.executeScript("mobile: clickGesture", java.util.Map.of("x", screen.width / 2, "y", y));
        }
        if (!isLoggedIn()) {
            throw new IllegalStateException("Google sign-in did not reach Home. On screen: " + describeScreen());
        }
    }

    public boolean isSignInOptionShown(String option) {
        return appears(desc(option), 10);
    }

    public boolean isSignInOptionsScreenShown() {
        return appears(CONNECT_WITH_GOOGLE, 10) && !isVisible(LOG_IN_BUTTON);
    }

    public void goBack() {
        driver.navigate().back();
    }

    public void logOut() {
        Log.info("Logging out (avatar → Log Out)");
        if (!isVisible(LOG_OUT)) {
            openProfile();
        }
        scrollToLogOut();
        tap(LOG_OUT);
        confirmLogOutIfAsked();

        for (int attempt = 0; attempt < 2 && !isWelcomeScreenShown(); attempt++) {
            dismissTipIfShown();
            if (isVisible(LOG_OUT_CONFIRM)) {
                tap(LOG_OUT_CONFIRM);
            } else if (isVisible(LOG_OUT)) {
                org.openqa.selenium.Rectangle r = driver.findElement(LOG_OUT).getRect();
                driver.executeScript("mobile: clickGesture",
                        java.util.Map.of("x", r.x + r.width / 2, "y", r.y + r.height / 2));
                confirmLogOutIfAsked();
            }
        }
        if (!isWelcomeScreenShown()) {
            throw new IllegalStateException("Log Out did not reach the sign-in screen. On screen: " + describeScreen());
        }
    }

    private void confirmLogOutIfAsked() {
        if (appears(LOG_OUT_CONFIRM, 5)) {
            Log.info("'Are you sure you want to log out?' on screen, tapping Log out");
            tap(LOG_OUT_CONFIRM);
        }
    }

    private void scrollToLogOut() {
        org.openqa.selenium.Dimension size = driver.manage().window().getSize();
        for (int swipe = 0; swipe < 4 && !appears(LOG_OUT, 2); swipe++) {
            driver.executeScript("mobile: swipeGesture", java.util.Map.of("left", size.width / 10, "top", size.height / 4,
                    "width", size.width * 8 / 10, "height", size.height / 2, "direction", "up", "percent", 0.9));
        }
    }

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
