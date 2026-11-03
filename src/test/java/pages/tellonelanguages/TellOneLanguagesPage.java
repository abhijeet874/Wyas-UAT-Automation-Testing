package pages.tellonelanguages;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.tellonesettings.TellOneSettingsPage;
import utils.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * TellOne settings → "Languages, …" → sheet "Dictation Languages" (explored 2026-10-28): Switch
 * "Auto-detect language", search box "Search for any language...", a "Remove <name>" chip per chosen language,
 * CheckBoxes "English", "Hindi, (हिन्दी)", "Hinglish", … (many more are listed but only English, Hindi and Hinglish
 * are supported), `Save & Close` (disabled when no language is chosen). The sheet has no Back button: Android Back
 * closes it without saving.
 */
public class TellOneLanguagesPage extends TellOneSettingsPage {

    private static final By SHEET = text("Dictation Languages");
    private static final By SEARCH = AppiumBy.xpath("//android.widget.EditText[@content-desc='Search for any language']");
    private static final By SAVE = desc("Save & Close");
    private static final By AUTO_DETECT = AppiumBy.xpath("//android.widget.Switch[@content-desc='Auto-detect language']");

    public void openLanguages() {
        tap(descStartsWith("Languages, "));
        if (!appears(SHEET, 10)) {
            throw new IllegalStateException("Dictation Languages did not open. On screen: " + describeScreen());
        }
    }

    private static By checkbox(String name) {
        return AppiumBy.xpath("//android.widget.CheckBox[@content-desc='" + name + "' or starts-with(@content-desc,'" + name + ", ')]");
    }

    public boolean isChosen(String name) {
        return Boolean.parseBoolean(waitForVisible(checkbox(name)).getAttribute("checked"));
    }

    public void choose(String name, boolean on) {
        if (isChosen(name) != on) {
            Log.info("Languages: " + (on ? "choosing " : "removing ") + name);
            tap(checkbox(name));
            pause(700);
        }
    }

    public void removeWithChip(String name) {
        tap(desc("Remove " + name));
        pause(700);
    }

    public boolean isSaveEnabled() {
        return Boolean.parseBoolean(waitForVisible(SAVE).getAttribute("enabled"));
    }

    public void saveAndClose() {
        tap(SAVE);
        disappears(SHEET, 10);
    }

    public void closeWithoutSaving() {
        driver.navigate().back();
        if (!disappears(SHEET, 3)) {
            driver.navigate().back();
            disappears(SHEET, 5);
        }
    }

    public void search(String text) {
        WebElement box = waitForVisible(SEARCH);
        box.clear();
        if (!text.isEmpty()) {
            box.sendKeys(text);
        }
        pause(1000);
    }

    /** Names of the language CheckBoxes on screen, e.g. ["Hindi, (हिन्दी)", "Hinglish"]. */
    public List<String> listed() {
        List<String> names = new ArrayList<>();
        for (WebElement e : driver.findElements(AppiumBy.className("android.widget.CheckBox"))) {
            names.add(e.getAttribute("content-desc"));
        }
        return names;
    }

    public boolean isAutoDetectOn() {
        return Boolean.parseBoolean(waitForVisible(AUTO_DETECT).getAttribute("checked"));
    }

    public void setAutoDetect(boolean on) {
        for (int attempt = 0; attempt < 3 && isAutoDetectOn() != on; attempt++) {
            Log.info("Languages: Auto-detect language → " + (on ? "ON" : "OFF"));
            tap(AUTO_DETECT);
            pause(1000);
        }
    }
}
