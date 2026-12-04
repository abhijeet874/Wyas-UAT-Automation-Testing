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

public abstract class BasePage {
    protected final AndroidDriver driver = DriverManager.getDriver();

    protected static By desc(String label) {
        return AppiumBy.accessibilityId(label);
    }

    protected static By text(String visibleText) {
        return AppiumBy.androidUIAutomator("new UiSelector().text(\"" + visibleText + "\")");
    }

    protected static By textStartsWith(String prefix) {
        return AppiumBy.androidUIAutomator("new UiSelector().textStartsWith(\"" + prefix + "\")");
    }

    protected static By textEndsWith(String suffix) {
        return AppiumBy.androidUIAutomator("new UiSelector().textMatches(\".*" + suffix + "$\")");
    }

    protected static By descStartsWith(String prefix) {
        return AppiumBy.androidUIAutomator("new UiSelector().descriptionStartsWith(\"" + prefix + "\")");
    }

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

    protected static final By HOME_TAB = AppiumBy.androidUIAutomator(
            "new UiSelector().description(\"Home\").packageNameMatches(\"com.fastor7.one.*\")");
    private static final By TOUR_SKIP = AppiumBy.accessibilityId("Skip →");
    private static final By BUBBLE_PROMPT = AppiumBy.androidUIAutomator("new UiSelector().text(\"One last step\")");
    private static final By BUBBLE_PROMPT_NOT_NOW = AppiumBy.accessibilityId("Not now");

    private void closeBubblePromptIfShown() {
        if (isVisible(BUBBLE_PROMPT) && isVisible(BUBBLE_PROMPT_NOT_NOW)) {
            utils.Log.info("'One last step' dictation-bubble prompt on screen, tapping Not now");
            for (int attempt = 0; attempt < 3 && isVisible(BUBBLE_PROMPT); attempt++) {
                java.util.List<WebElement> buttons = driver.findElements(BUBBLE_PROMPT_NOT_NOW);
                if (buttons.isEmpty()) {
                    break;
                }
                tapCentre(buttons.get(0));
                disappears(BUBBLE_PROMPT, 3);
            }
            if (isVisible(BUBBLE_PROMPT)) {
                throw new IllegalStateException("Not now did not close the 'One last step' prompt. On screen: "
                        + describeScreen());
            }
        }
    }

    protected void tap(By locator) {
        for (int attempt = 1; ; attempt++) {
            try {
                if (!locator.equals(BUBBLE_PROMPT_NOT_NOW)) {
                    closeBubblePromptIfShown();
                }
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

    protected boolean isVisible(By locator) {
        return !driver.findElements(locator).isEmpty();
    }

    protected boolean appears(By locator, int seconds) {
        try {
            waitForVisible(locator, seconds);
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    public String describeScreen() {
        try {
            String front = driver.getCurrentPackage();
            java.util.List<String> parts = new java.util.ArrayList<>();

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

    public void relaunchApp() {
        utils.Log.info("Relaunching the app to see the saved state");
        String app = Config.get("appPackage");
        driver.terminateApp(app);
        driver.activateApp(app);
        if (!appears(HOME_TAB, 20)) {
            throw new IllegalStateException("Home did not come back after relaunching the app. On screen: "
                    + describeScreen());
        }
        dismissTipIfShown();
    }

    protected void tapCentre(WebElement element) {
        org.openqa.selenium.Rectangle r = element.getRect();
        driver.executeScript("mobile: clickGesture", java.util.Map.of("x", r.x + r.width / 2, "y", r.y + r.height / 2));
    }

    protected java.util.List<WebElement> unlabeledTappables() {
        return driver.findElements(AppiumBy.xpath("//android.view.ViewGroup[@package='" + Config.get("appPackage")
                + "' and @clickable='true' and (not(@content-desc) or @content-desc='')]"));
    }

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

    protected void setTickBox(By box, boolean wanted, String name) {
        org.openqa.selenium.Rectangle r = waitForVisible(box).getRect();
        boolean ticked = isFilled(r);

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

    public String frontApp() {
        return driver.getCurrentPackage();
    }

    public void returnToApp() {
        for (int i = 0; i < 3 && !isAppInFront(); i++) {
            driver.navigate().back();
            pause(1000);
        }
        if (!isAppInFront()) {
            driver.activateApp(Config.get("appPackage"));
        }
    }

    public void relaunchAppToAnyScreen() {
        utils.Log.info("Relaunching the app");
        String app = Config.get("appPackage");
        driver.terminateApp(app);
        driver.activateApp(app);
        if (!appears(AppiumBy.xpath("//*[@package='" + app + "' and (string-length(@text) > 0 "
                + "or string-length(@content-desc) > 0)]"), 20)) {
            throw new IllegalStateException("The app showed nothing after relaunching. On screen: " + describeScreen());
        }
        pause(2000);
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

    public void bringAppToFront() {
        utils.Log.info("App is not in front (" + driver.getCurrentPackage() + "), opening it again");
        driver.activateApp(Config.get("appPackage"));
    }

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

    public void dismissTipIfShown() {
        closeBubblePromptIfShown();
        if (appears(TOUR_SKIP, 2)) {
            utils.Log.info("App tour card on screen, tapping Skip →");
            driver.findElement(TOUR_SKIP).click();
        }
    }
}
