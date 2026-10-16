package pages.recordingdetails;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Log;

/**
 * One recording's screen: title, meta line "<date> | <time>", length ("38s", "2m 57s"), source ("Note" / "Call"),
 * ⋮ menu (unlabeled, top right) → `Rename`, `Share Transcript` (on the Notes tab: `Share Notes`), `Share`,
 * `Delete Recording`. Rename pop-up "Rename Recording": one box pre-filled with the original name
 * ("2026-10-15 16:09:49" = the device file's name), `Cancel` / `Rename`. Delete pop-up "Delete Recording?":
 * tick boxes "Delete from cloud" (ticked) and "Delete from Oneverse Device" (not ticked), `Cancel` / `Delete`.
 */
public class RecordingDetailsPage extends BasePage {

    private static final By META = AppiumBy.xpath("//android.widget.TextView[contains(@text,' | ')]");
    private static final By LENGTH = AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"^(\\d+m )?\\d+s$\")");
    private static final By SOURCE = AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"^(Note|Call)$\")");
    private static final By RENAME_BOX = className("android.widget.EditText");
    private static final By DELETE_DIALOG = text("Delete Recording?");
    private static final By DEVICE_TICK = AppiumBy.xpath(
            "//android.view.ViewGroup[@content-desc='Delete from Oneverse Device']/android.view.ViewGroup[1]");

    /** Opens the recording whose Home card label contains this text (the label end survives renames). */
    public void open(String labelPart) {
        tap(AppiumBy.xpath("//android.view.ViewGroup[contains(@content-desc,'" + labelPart + "')]"));
        if (!appears(META, 15)) {
            throw new IllegalStateException("The recording did not open. On screen: " + describeScreen());
        }
    }

    public String title() {
        return waitForVisible(AppiumBy.xpath(
                "//android.widget.TextView[contains(@text,' | ')]/preceding::android.widget.TextView[1]")).getText();
    }

    public String meta() {
        return waitForVisible(META).getText();
    }

    /** Length in seconds from "38s" / "2m 57s". */
    public int lengthSeconds() {
        String t = waitForVisible(LENGTH).getText();
        int seconds = 0;
        for (String part : t.split(" ")) {
            seconds += part.endsWith("m") ? Integer.parseInt(part.replace("m", "")) * 60 : Integer.parseInt(part.replace("s", ""));
        }
        return seconds;
    }

    public String source() {
        return waitForVisible(SOURCE).getText();
    }

    public void openMenu() {
        for (int attempt = 0; attempt < 2 && !isVisible(desc("Rename")); attempt++) {
            tapCentre(unlabeledTopRight());
            appears(desc("Rename"), 5);
        }
        if (!isVisible(desc("Rename"))) {
            throw new IllegalStateException("The ⋮ menu did not open. On screen: " + describeScreen());
        }
    }

    public boolean menuHas(String item) {
        return isVisible(desc(item));
    }

    public void closeMenu() {
        driver.navigate().back();
    }

    public void openTranscriptTab() {
        tap(AppiumBy.xpath("(//android.view.ViewGroup[@content-desc='Files'])[last()]"));
        tap(desc("Transcript"));
    }

    /** Bottom Files tab → Transcript; true when it says "No Transcript Yet". */
    public boolean filesSaysNoTranscriptYet() {
        tap(AppiumBy.xpath("(//android.view.ViewGroup[@content-desc='Files'])[last()]"));
        tap(desc("Transcript"));
        return appears(text("No Transcript Yet"), 10);
    }

    /** ⋮ → Rename → reads the pre-filled original name → Cancel. */
    public String originalName() {
        openMenu();
        tap(desc("Rename"));
        String name = waitForVisible(RENAME_BOX).getText();
        tap(desc("Cancel"));
        return name;
    }

    public void rename(String newName) {
        Log.info("Renaming the recording to " + newName);
        openMenu();
        tap(desc("Rename"));
        WebElement box = waitForVisible(RENAME_BOX);
        box.clear();
        box.sendKeys(newName);
        tap(AppiumBy.xpath("(//android.view.ViewGroup[@content-desc='Rename'])[last()]"));
        appears(text(newName), 10);
    }

    private void openDeleteDialog() {
        openMenu();
        tap(desc("Delete Recording"));
        if (!appears(DELETE_DIALOG, 8)) {
            throw new IllegalStateException("The Delete Recording? pop-up did not open. On screen: " + describeScreen());
        }
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** ⋮ → Delete Recording → (optionally tick "Delete from Oneverse Device") → Delete. */
    public void deleteFromMenu(boolean alsoFromDevice) {
        Log.info("Deleting from the ⋮ menu" + (alsoFromDevice ? " (also from the device)" : ""));
        openDeleteDialog();
        if (alsoFromDevice) {
            // The device option is greyed out while the device is busy (e.g. just after Device Storage was read):
            // close the pop-up and try again for up to 30 s
            By deviceRow = desc("Delete from Oneverse Device");
            long end = System.currentTimeMillis() + 30_000;
            while (!Boolean.parseBoolean(waitForVisible(deviceRow).getAttribute("enabled"))) {
                if (System.currentTimeMillis() > end) {
                    throw new IllegalStateException("'Delete from Oneverse Device' stayed disabled for 30 s "
                            + "(is the device connected?). On screen: " + describeScreen());
                }
                Log.info("'Delete from Oneverse Device' is disabled, retrying in 5 s");
                tap(desc("Cancel"));
                disappears(DELETE_DIALOG, 5);
                pause(5000);
                openDeleteDialog();
            }
            setTickBox(DEVICE_TICK, true, "Delete from Oneverse Device");
        }
        tap(AppiumBy.xpath("(//android.view.ViewGroup[@content-desc='Delete'])[last()]"));
        disappears(DELETE_DIALOG, 10);
    }
}
