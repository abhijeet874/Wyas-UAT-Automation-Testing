package pages.wordshome;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import pages.BasePage;
import utils.Log;

/**
 * Bottom `Words` tab (app 2.0.0, explored 2026-12-04; it was the `TellOne` tab in 1.0.8): "N words dictated", a bar
 * per day ("Mon, 0 words" …), "History" + its count, `Manage` (opens the dictation settings), `Filter`, and the
 * floating `+` labelled `Dictate`. A history card is a Button "WYAS mobile, 4:46pm: <text>" that opens a detail card
 * (`Delete` → "Delete this dictation?" `Cancel` / `Delete`). The weekly word total does not go down when an entry
 * is deleted.
 */
public class WordsHomePage extends BasePage {

    private static final By TAB = AppiumBy.xpath("//android.view.View[@content-desc='Words']");
    private static final By MANAGE = desc("Manage");
    private static final By SETTINGS_TITLE = desc("TellOne settings");

    public void open() {
        for (int attempt = 0; attempt < 3 && !isVisible(MANAGE); attempt++) {
            tap(TAB);
            appears(MANAGE, 5);
        }
        if (!appears(MANAGE, 5)) {
            throw new IllegalStateException("The Words tab did not open. On screen: " + describeScreen());
        }
        dismissTipIfShown();
    }

    /** Back on the Words tab from wherever the test left the app (a relaunch only when Back does not get there). */
    public void backToTab() {
        if (isVisible(MANAGE)) {
            return;
        }
        if (isVisible(desc("Back"))) {
            tap(desc("Back"));
            appears(MANAGE, 5);
        }
        if (!isVisible(MANAGE)) {
            relaunchApp();
            open();
        }
    }

    /** Deletes the first History entry whose text contains the part; false when none is listed. */
    public boolean deleteDictationContaining(String part) {
        backToTab();
        By entry = AppiumBy.xpath("//android.widget.Button[contains(@content-desc,\"" + part + "\")]");
        if (!appears(entry, 8)) {
            Log.info("Clean-up: no History entry contains '" + part + "'");
            return false;
        }
        Log.info("Clean-up: deleting the History entry containing '" + part + "'");
        tap(entry);
        tap(desc("Delete"));
        if (!appears(text("Delete this dictation?"), 8)) {
            throw new IllegalStateException("Delete did not ask 'Delete this dictation?'. On screen: " + describeScreen());
        }
        tap(AppiumBy.xpath("(//*[@content-desc='Delete'])[last()]"));
        disappears(entry, 10);
        return true;
    }

    public void openSettingsWithManage() {
        tap(MANAGE);
        if (!appears(SETTINGS_TITLE, 10)) {
            throw new IllegalStateException("Manage did not open the dictation settings. On screen: " + describeScreen());
        }
    }
}
