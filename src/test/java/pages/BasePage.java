package pages;

import driver.DriverManager;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import utils.Config;

import java.time.Duration;

/** Common helpers for all screens. Each app screen gets its own class that extends this one. */
public abstract class BasePage {

    protected final AndroidDriver driver = DriverManager.getDriver();

    /** Element by its accessibility label (content-desc), the most stable locator this app has. */
    protected static By desc(String label) {
        return AppiumBy.accessibilityId(label);
    }

    /** Element by its exact visible text. */
    protected static By text(String visibleText) {
        return AppiumBy.androidUIAutomator("new UiSelector().text(\"" + visibleText + "\")");
    }

    /** Element whose visible text starts with the given text (for text that may change at the end). */
    protected static By textStartsWith(String prefix) {
        return AppiumBy.androidUIAutomator("new UiSelector().textStartsWith(\"" + prefix + "\")");
    }

    /** Element whose visible text ends with the given plain text (e.g. " files"); no regex characters. */
    protected static By textEndsWith(String suffix) {
        return AppiumBy.androidUIAutomator("new UiSelector().textMatches(\".*" + suffix + "$\")");
    }

    /** Element whose accessibility label starts with the given text (e.g. folder card "Name, 0 items"). */
    protected static By descStartsWith(String prefix) {
        return AppiumBy.androidUIAutomator("new UiSelector().descriptionStartsWith(\"" + prefix + "\")");
    }

    /** First element of an Android widget class, e.g. "android.widget.EditText". */
    protected static By className(String androidClass) {
        return AppiumBy.className(androidClass);
    }

    protected WebElement waitForVisible(By locator) {
        return waitForVisible(locator, Config.getInt("explicitWait"));
    }

    protected WebElement waitForVisible(By locator, int seconds) {
        return new WebDriverWait(driver, Duration.ofSeconds(seconds))
                .until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    private static final By TOUR_SKIP = AppiumBy.accessibilityId("Skip →");

    /**
     * Taps the element. App-tour cards ("Skip →") show once per screen per account and block taps,
     * so one is closed first if it is on screen.
     */
    protected void tap(By locator) {
        // React Native re-renders often: if the element is replaced between finding and tapping, find it again
        for (int attempt = 1; ; attempt++) {
            try {
                if (!locator.equals(TOUR_SKIP) && isVisible(TOUR_SKIP)) {
                    utils.Log.info("App tour card on screen, tapping Skip →");
                    driver.findElement(TOUR_SKIP).click();
                }
                waitForVisible(locator).click();
                return;
            } catch (org.openqa.selenium.StaleElementReferenceException e) {
                if (attempt == 3) {
                    throw e;
                }
            }
        }
    }

    /** Returns at once (implicit wait is 0), so it is safe for "is it on screen right now?" checks. */
    protected boolean isVisible(By locator) {
        return !driver.findElements(locator).isEmpty();
    }

    /** Waits up to the given seconds for the element, returning false instead of failing. */
    protected boolean appears(By locator, int seconds) {
        try {
            waitForVisible(locator, seconds);
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    /** Short summary of what is on screen (first few texts/labels), for logs and error messages. */
    public String describeScreen() {
        try {
            String front = driver.getCurrentPackage();
            java.util.List<String> parts = new java.util.ArrayList<>();
            // Only the front app's own elements (multi-window mode also returns the status bar and keyboard)
            for (WebElement element : driver.findElements(AppiumBy.xpath("//*[@package='" + front
                    + "' and (string-length(@text) > 0 or string-length(@content-desc) > 0)]"))) {
                String label = element.getText().isEmpty() ? element.getAttribute("content-desc") : element.getText();
                if (label != null && !label.isBlank() && !parts.contains(label)) {
                    parts.add(label.length() > 40 ? label.substring(0, 40) + "…" : label);
                }
                if (parts.size() == 8) {
                    break;
                }
            }
            String where = Config.get("appPackage").equals(front) ? "" : "[" + front + "] ";
            return where + (parts.isEmpty() ? "blank screen (phone locked or app still loading?)" : String.join(" | ", parts));
        } catch (RuntimeException e) {
            return "could not read the screen: " + e.getMessage();
        }
    }

    /**
     * Closes and reopens the app, back on Home. Data changes (create / rename / move / delete) do not always show
     * on the open screen right away, so every check after such a change relaunches first.
     */
    public void relaunchApp() {
        utils.Log.info("Relaunching the app to see the saved state");
        String app = Config.get("appPackage");
        driver.terminateApp(app);
        driver.activateApp(app);
        if (!appears(AppiumBy.accessibilityId("Home"), 20)) {
            throw new IllegalStateException("Home did not come back after relaunching the app. On screen: "
                    + describeScreen());
        }
        dismissTipIfShown();
    }

    public boolean isAppInFront() {
        return Config.get("appPackage").equals(driver.getCurrentPackage());
    }

    /** Re-opens the app if something (e.g. a Back press) sent it to the background. */
    public void bringAppToFront() {
        utils.Log.info("App is not in front (" + driver.getCurrentPackage() + "), opening it again");
        driver.activateApp(Config.get("appPackage"));
    }

    /** Waits until one of the elements is on screen and returns that locator (e.g. "Home or Welcome screen?"). */
    protected By waitForFirstOf(int seconds, By... locators) {
        return new WebDriverWait(driver, Duration.ofSeconds(seconds)).until(d -> {
            for (By locator : locators) {
                if (!d.findElements(locator).isEmpty()) {
                    return locator;
                }
            }
            return null;
        });
    }

    /** Waits up to the given seconds for the element to leave the screen, returning false if it stays. */
    protected boolean disappears(By locator, int seconds) {
        try {
            return new WebDriverWait(driver, Duration.ofSeconds(seconds))
                    .until(ExpectedConditions.invisibilityOfElementLocated(locator));
        } catch (TimeoutException e) {
            return false;
        }
    }

    protected String textOf(By locator) {
        return waitForVisible(locator).getText();
    }

    /** First-visit tips ("Skip →" / "Continue →" / "Finish →") cover some screens; close them if shown. */
    public void dismissTipIfShown() {
        if (appears(TOUR_SKIP, 2)) {
            utils.Log.info("App tour card on screen, tapping Skip →");
            driver.findElement(TOUR_SKIP).click();
        }
    }
}
