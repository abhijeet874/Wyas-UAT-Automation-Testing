package pages.tellonedictate;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import pages.tellonehome.TellOneHomePage;
import utils.Log;

/**
 * TellOne → `Dictate` → "Dictate with TellOne" (explored 2026-10-28): EditText "Dictated text" (typing works, so
 * Copy can be tested without speaking), Switch "Clean up filler words", a style chip (Formal / Casual / Very casual /
 * Excited; tapping it opens a small menu with the four), `Copy` (disabled while the box is empty), mic
 * `Start dictation` (speaking cannot be automated).
 */
public class TellOneDictatePage extends BasePage {

    private static final By TITLE = text("Dictate with TellOne");
    private static final By BOX = AppiumBy.xpath("//android.widget.EditText[@content-desc='Dictated text']");
    private static final By CLEANUP = desc("Clean up filler words");
    private static final By COPY = desc("Copy");
    private static final By MIC = desc("Start dictation");
    public static final String[] STYLES = {"Formal", "Casual", "Very casual", "Excited"};
    private static final By STYLE_CHIP = AppiumBy.xpath("(//android.view.ViewGroup[@content-desc='Formal' or @content-desc='Casual' "
            + "or @content-desc='Very casual' or @content-desc='Excited'])[1]");

    public void open() {
        new TellOneHomePage().open();
        tap(desc("Dictate"));
        if (!appears(TITLE, 10)) {
            throw new IllegalStateException("The Dictate screen did not open. On screen: " + describeScreen());
        }
    }

    public boolean showsAllParts() {
        return isVisible(BOX) && isVisible(CLEANUP) && isVisible(COPY) && isVisible(MIC) && isVisible(STYLE_CHIP);
    }

    public void type(String text) {
        WebElement box = waitForVisible(BOX);
        box.clear();
        if (!text.isEmpty()) {
            box.sendKeys(text);
        }
    }

    public boolean isCopyEnabled() {
        return Boolean.parseBoolean(waitForVisible(COPY).getAttribute("enabled"));
    }

    public void copy() {
        Log.info("Dictate: Copy");
        tap(COPY);
    }

    public String clipboard() {
        return driver.getClipboardText();
    }

    public String styleOnChip() {
        return waitForVisible(STYLE_CHIP).getAttribute("content-desc");
    }

    /** Opens the chip's menu and returns true when it lists all four styles. */
    public boolean openStyleMenuShowsAll() {
        tap(STYLE_CHIP);
        for (String s : STYLES) {
            if (!appears(desc(s), 3)) {
                return false;
            }
        }
        return true;
    }

    /** With the menu open, picks the style (the menu item is the last element with that label). */
    public void pickStyle(String style) {
        Log.info("Dictate: style chip → " + style);
        tap(AppiumBy.xpath("(//*[@content-desc='" + style + "'])[last()]"));
        pause(1000);
    }

    public void leave() {
        type("");
        tap(desc("Back"));
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
