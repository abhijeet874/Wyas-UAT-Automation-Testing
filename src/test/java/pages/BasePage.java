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

    // ---- Unlabeled buttons, found by where they sit on screen ----

    /** Taps the centre of an element with a plain tap (some React Native buttons ignore element clicks). */
    protected void tapCentre(WebElement element) {
        org.openqa.selenium.Rectangle r = element.getRect();
        driver.executeScript("mobile: clickGesture", java.util.Map.of("x", r.x + r.width / 2, "y", r.y + r.height / 2));
    }

    /** The app's tappable elements without a label, e.g. icon-only buttons. */
    protected java.util.List<WebElement> unlabeledTappables() {
        return driver.findElements(AppiumBy.xpath("//android.view.ViewGroup[@package='" + Config.get("appPackage")
                + "' and @clickable='true' and (not(@content-desc) or @content-desc='')]"));
    }

    /** The unlabeled tappable on the same row as the element and to its right (e.g. the filter next to "All Recordings"). */
    protected WebElement unlabeledRightOf(By anchor) {
        org.openqa.selenium.Rectangle a = waitForVisible(anchor).getRect();
        WebElement best = null;
        for (WebElement e : unlabeledTappables()) {
            org.openqa.selenium.Rectangle r = e.getRect();
            boolean sameRow = r.y < a.y + a.height && r.y + r.height > a.y;
            if (sameRow && r.x > a.x + a.width / 2 && (best == null || r.x > best.getRect().x)) {
                best = e;
            }
        }
        if (best == null) {
            throw new IllegalStateException("No unlabeled button to the right of " + anchor + ". On screen: " + describeScreen());
        }
        return best;
    }

    /** The unlabeled ⋮ / icon button in the top-right corner of the screen. */
    protected WebElement unlabeledTopRight() {
        int width = driver.manage().window().getSize().width;
        WebElement best = null;
        for (WebElement e : unlabeledTappables()) {
            org.openqa.selenium.Rectangle r = e.getRect();
            if (r.y < 260 && r.x > width * 0.7 && r.width < width / 3 && (best == null || r.x > best.getRect().x)) {
                best = e;
            }
        }
        if (best == null) {
            throw new IllegalStateException("No button in the top-right corner. On screen: " + describeScreen());
        }
        return best;
    }

    /**
     * Sets a square tick box (React Native, no checked state in the page source) by tapping its centre and reading
     * the screenshot: a ticked box is filled dark, an empty one is white with a thin border.
     */
    protected void setTickBox(By box, boolean wanted, String name) {
        org.openqa.selenium.Rectangle r = waitForVisible(box).getRect();
        boolean ticked = isFilled(r);
        // a tap is sometimes lost on a busy pop-up: up to 3 tries, with time for the tick to be drawn
        for (int attempt = 0; attempt < 3 && ticked != wanted; attempt++) {
            driver.executeScript("mobile: clickGesture", java.util.Map.of("x", r.x + r.width / 2, "y", r.y + r.height / 2));
            pause(1200);
            ticked = isFilled(r);
        }
        if (ticked != wanted) {
            throw new IllegalStateException("Could not " + (wanted ? "tick" : "untick") + " '" + name + "'");
        }
        utils.Log.info("'" + name + "' is " + (wanted ? "ticked" : "unticked"));
    }

    /** True when most of the box's inner area is dark. */
    protected boolean isFilled(org.openqa.selenium.Rectangle box) {
        try {
            byte[] png = driver.getScreenshotAs(org.openqa.selenium.OutputType.BYTES);
            java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(png));
            int dark = 0;
            int total = 0;
            int inset = box.width / 4;
            for (int px = box.x + inset; px < box.x + box.width - inset; px += 2) {
                for (int py = box.y + inset; py < box.y + box.height - inset; py += 2) {
                    int rgb = image.getRGB(px, py);
                    total++;
                    if (((rgb >> 16 & 0xff) + (rgb >> 8 & 0xff) + (rgb & 0xff)) / 3 < 100) {
                        dark++;
                    }
                }
            }
            return total > 0 && dark * 100 / total > 40;
        } catch (java.io.IOException e) {
            return false;
        }
    }

    /** Package of the app in front (to tell the app from a browser or the Android share sheet). */
    public String frontApp() {
        return driver.getCurrentPackage();
    }

    /** Back to the app under test (after a browser or share sheet opened on top). */
    public void returnToApp() {
        for (int i = 0; i < 3 && !isAppInFront(); i++) {
            driver.navigate().back();
            pause(1000);
        }
        if (!isAppInFront()) {
            driver.activateApp(Config.get("appPackage"));
        }
    }

    /** Closes and reopens the app and waits until it shows any screen (logged in or not). */
    public void relaunchAppToAnyScreen() {
        utils.Log.info("Relaunching the app");
        String app = Config.get("appPackage");
        driver.terminateApp(app);
        driver.activateApp(app);
        if (!appears(AppiumBy.xpath("//*[@package='" + app + "' and (string-length(@text) > 0 "
                + "or string-length(@content-desc) > 0)]"), 20)) {
            throw new IllegalStateException("The app showed nothing after relaunching. On screen: " + describeScreen());
        }
        pause(2000); // the first screen can still switch (splash → Home / Welcome)
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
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
