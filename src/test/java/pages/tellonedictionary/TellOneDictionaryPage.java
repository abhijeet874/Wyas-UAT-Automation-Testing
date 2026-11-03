package pages.tellonedictionary;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.tellonesettings.TellOneSettingsPage;
import utils.Log;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * TellOne settings → "Personal Dictionary, N words" (explored 2026-10-28): search "Search your words...",
 * `Add word` → sheet with Switch "Fix how a word is heard", EditText "New word" (or, with the switch on,
 * "What TellOne writes now" + "What it should write"), `Add word` (disabled while empty). A word is listed as
 * Button "<word>" (or "<heard> written as <word>") with `Edit <word>` / `Delete <word>`; Delete asks
 * `No, cancel` / `Yes, delete`. No match: "No words match your search."; empty: "No words yet. …".
 */
public class TellOneDictionaryPage extends TellOneSettingsPage {

    private static final By PAGE_TITLE = desc("Personal Dictionary");
    private static final By NEW_WORD = AppiumBy.xpath("//android.widget.EditText[@content-desc='New word']");
    private static final By HEARD = AppiumBy.xpath("//android.widget.EditText[@content-desc='What TellOne writes now']");
    private static final By WRITE = AppiumBy.xpath("//android.widget.EditText[@content-desc='What it should write']");
    private static final By FIX_SWITCH = AppiumBy.xpath("//android.widget.Switch[@content-desc='Fix how a word is heard']");
    private static final By SHEET_ADD = AppiumBy.xpath("(//*[@content-desc='Add word'])[last()]");

    public void openDictionary() {
        scrollTo("Personal Dictionary");
        tap(descStartsWith("Personal Dictionary, "));
        if (!appears(PAGE_TITLE, 10)) {
            throw new IllegalStateException("Personal Dictionary did not open. On screen: " + describeScreen());
        }
    }

    /** From the settings row "Personal Dictionary, 3 words" → 3. */
    public int wordCount() {
        scrollTo("Personal Dictionary");
        String label = waitForVisible(descStartsWith("Personal Dictionary, ")).getAttribute("content-desc");
        Matcher m = Pattern.compile("(\\d+) words?").matcher(label);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    public void openAddSheet() {
        tap(desc("Add word"));
        if (!appears(FIX_SWITCH, 10)) {
            throw new IllegalStateException("The Add word sheet did not open. On screen: " + describeScreen());
        }
    }

    public boolean isSheetAddEnabled() {
        return Boolean.parseBoolean(waitForVisible(SHEET_ADD).getAttribute("enabled"));
    }

    public void addWord(String word) {
        Log.info("Personal Dictionary: adding " + word);
        openAddSheet();
        waitForVisible(NEW_WORD).sendKeys(word);
        tap(SHEET_ADD);
        appears(desc("Delete " + word), 10);
    }

    public void addHeardAs(String heard, String word) {
        Log.info("Personal Dictionary: adding '" + heard + "' written as '" + word + "'");
        openAddSheet();
        tap(FIX_SWITCH);
        waitForVisible(HEARD).sendKeys(heard);
        waitForVisible(WRITE).sendKeys(word);
        tap(SHEET_ADD);
        appears(desc("Delete " + word), 10);
    }

    public void closeSheet() {
        driver.navigate().back();
        if (isVisible(FIX_SWITCH)) {
            driver.navigate().back();
        }
        appears(PAGE_TITLE, 5);
    }

    public boolean lists(String label) {
        return appears(desc(label), 8);
    }

    public boolean hasDeleteFor(String word) {
        return appears(desc("Delete " + word), 5);
    }

    public void search(String text) {
        WebElement box = waitForVisible(AppiumBy.xpath("//android.widget.EditText"));
        box.clear();
        if (!text.isEmpty()) {
            box.sendKeys(text);
        }
        pause(1500);
    }

    public boolean showsNoMatch() {
        return appears(text("No words match your search."), 5);
    }

    public void delete(String word) {
        Log.info("Personal Dictionary: deleting " + word);
        tap(desc("Delete " + word));
        tap(desc("Yes, delete"));
        disappears(desc("Delete " + word), 10);
    }

    public void deleteIfListed(String word) {
        if (appears(desc("Delete " + word), 5)) {
            delete(word);
        }
    }
}
