package pages.tellonesettings;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import pages.login.LoginPage;
import pages.tellonehome.TellOneHomePage;
import utils.Config;
import utils.Log;

/**
 * "TellOne settings" (TellOne → `Manage`, or My Profile → `TellOne Settings`; explored 2026-10-28):
 * rows "Keyboard & bubble, Dictate in any app", "Languages, English[, Hindi…]", "Writing Styles, Casual",
 * Switch after "Auto cleanup", "Personal Dictionary, N words", and lower down Switches after
 * "Save dictation history" and "Auto-delete my history" (the switches have no label of their own).
 * Writing Styles sheet: RadioButtons "Formal, …" / "Casual, …" / "Very casual, …" / "Excited, …" + `Done`
 * (the chosen one is not marked checked; the row's label tells the style).
 * "Bubble & keyboard": Microphone `Allow`, "Turn on the dictation bubble" `Turn on` (in-app pop-up "Allow the
 * dictation bubble?" `Not now` / `Agree & continue` → Android Accessibility), Notifications, `Battery`,
 * "Oneverse keyboard (optional)" `Open` (→ Android "On-screen keyboard" settings).
 */
public class TellOneSettingsPage extends BasePage {

    protected static final By TITLE = desc("TellOne settings");
    private static final By STYLE_ROW = descStartsWith("Writing Styles, ");
    private static final By KEYBOARD_ROW = desc("Keyboard & bubble, Dictate in any app");
    private static final By BUBBLE_TITLE = desc("Bubble & keyboard");

    public TellOneSettingsPage openWithManage() {
        new TellOneHomePage().open();
        new TellOneHomePage().openSettingsWithManage();
        return this;
    }

    public TellOneSettingsPage openFromProfile() {
        new LoginPage().openProfile();
        tap(desc("TellOne Settings"));
        if (!appears(TITLE, 10)) {
            throw new IllegalStateException("My Profile → TellOne Settings did not open. On screen: " + describeScreen());
        }
        return this;
    }

    public boolean isOpen() {
        return appears(TITLE, 10);
    }

    /** Value of a row, e.g. rowValue("Writing Styles") → "Casual", rowValue("Languages") → "English, Hindi". */
    public String rowValue(String name) {
        scrollTo(name);
        String label = waitForVisible(descStartsWith(name + ", ")).getAttribute("content-desc");
        return label.substring(name.length() + 2);
    }

    public boolean hasRow(String name) {
        scrollTo(name);
        return isVisible(descStartsWith(name + ", "));
    }

    public void setStyle(String style) {
        Log.info("TellOne settings: Writing Styles → " + style);
        tap(STYLE_ROW);
        tap(AppiumBy.xpath("(//android.widget.RadioButton[starts-with(@content-desc,'" + style + ", ')])[1]"));
        tap(desc("Done"));
        appears(STYLE_ROW, 10);
    }

    // ---- switches (no label of their own: the first Switch after the label text) ----

    private By switchAfter(String label) {
        return AppiumBy.xpath("(//android.widget.TextView[@text='" + label + "']/following::android.widget.Switch)[1]");
    }

    public boolean isSwitchOn(String label) {
        scrollTo(label);
        if (!isVisible(switchAfter(label))) {
            // the label can sit at the bottom edge with its switch still below it
            driver.executeScript("mobile: scrollGesture", java.util.Map.of("left", 50, "top", 400, "width", 600,
                    "height", 800, "direction", "down", "percent", 0.4));
            pause(800);
        }
        return Boolean.parseBoolean(waitForVisible(switchAfter(label)).getAttribute("checked"));
    }

    /** False when the row is hidden (e.g. "Auto-delete my history" while Save dictation history is OFF). */
    public boolean hasSwitch(String label) {
        scrollTo(label);
        return isVisible(AppiumBy.xpath("//android.widget.TextView[@text='" + label + "']"));
    }

    public void setSwitch(String label, boolean on) {
        for (int attempt = 0; attempt < 3 && isSwitchOn(label) != on; attempt++) {
            Log.info("TellOne settings: '" + label + "' → " + (on ? "ON" : "OFF"));
            driver.findElement(switchAfter(label)).click();
            pause(1200);
        }
        if (isSwitchOn(label) != on) {
            throw new IllegalStateException("'" + label + "' did not turn " + (on ? "ON" : "OFF"));
        }
    }

    // ---- Bubble & keyboard ----

    public void openBubbleAndKeyboard() {
        scrollTo("Use everywhere");
        tap(KEYBOARD_ROW);
        if (!appears(BUBBLE_TITLE, 10)) {
            throw new IllegalStateException("Bubble & keyboard did not open. On screen: " + describeScreen());
        }
    }

    public boolean bubblePageShows(String text) {
        return appears(AppiumBy.xpath("//*[@text=\"" + text + "\" or @content-desc=\"" + text + "\"]"), 5);
    }

    /** `Turn on` → the app's own pop-up "Allow the dictation bubble?" → `Not now` (Accessibility is never changed). */
    public boolean turnOnShowsDisclosureAndNotNowCloses() {
        tap(desc("Turn on"));
        if (!appears(text("Allow the dictation bubble?"), 10)) {
            return false;
        }
        tap(desc("Not now"));
        return disappears(text("Allow the dictation bubble?"), 5) && isVisible(BUBBLE_TITLE);
    }

    /** `Open` (keyboard) → returns the Android screen's package, then goes back to the app. */
    public String openKeyboardSettingsAndComeBack() {
        tap(desc("Open"));
        long end = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < end && isAppInFront()) {
            pause(500);
        }
        String front = frontApp();
        Log.info("Keyboard 'Open' showed " + front);
        if (!isAppInFront()) {
            // Back from Android settings can land in another app (Chrome Downloads was seen), so close
            // the settings screen and bring Oneverse to the front directly
            if ("com.android.settings".equals(front)) {
                driver.terminateApp("com.android.settings");
            }
            driver.activateApp(Config.get("appPackage"));
            long back = System.currentTimeMillis() + 10_000;
            while (System.currentTimeMillis() < back && !isAppInFront()) {
                pause(500);
            }
        }
        return front;
    }

    // ---- helpers ----

    /** Scrolls the settings page until the text (or a label starting with it) is on screen. */
    protected void scrollTo(String text) {
        if (isVisible(AppiumBy.xpath("//*[@text='" + text + "' or starts-with(@content-desc,'" + text + "')]"))) {
            return;
        }
        try {
            driver.findElement(AppiumBy.androidUIAutomator("new UiScrollable(new UiSelector().scrollable(true))"
                    + ".scrollIntoView(new UiSelector().textStartsWith(\"" + text + "\"))"));
        } catch (org.openqa.selenium.NoSuchElementException e) {
            try {
                driver.findElement(AppiumBy.androidUIAutomator("new UiScrollable(new UiSelector().scrollable(true))"
                        + ".scrollIntoView(new UiSelector().descriptionStartsWith(\"" + text + "\"))"));
            } catch (org.openqa.selenium.NoSuchElementException ignored) {
                // the caller's wait reports what is missing
            }
        }
    }

    public void back() {
        tap(desc("Back"));
        pause(1000);
    }

    protected static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    protected WebElement field(By by) {
        return waitForVisible(by);
    }
}
