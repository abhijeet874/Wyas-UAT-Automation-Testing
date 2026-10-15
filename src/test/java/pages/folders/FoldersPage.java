package pages.folders;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Log;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Folders tab and moving recordings into folders.
 * Create: `Folder` tab → `New` → "Enter Folder Name" → `Create`; card label "<name>, <n> items".
 * Inside a folder: "<n> files", ⋮ (unlabeled, last tappable in the title bar) → `Rename` / `Delete`
 * → "Delete <name> folder?" (+ "Also delete all <n> recordings") → `Delete Folder`.
 * Move: long-press a recording on Home → `Move or Drop File` → sheet "Move to Folder" → pick the folder → `Move`.
 */
public class FoldersPage extends BasePage {

    private static final By FOLDER_TAB = desc("Folder");
    private static final By HOME_TAB = desc("Home");
    private static final By NEW = desc("New");
    private static final By NAME_FIELD = className("android.widget.EditText");
    private static final By CREATE = desc("Create");
    private static final By CANCEL = desc("Cancel");
    private static final By DELETE_FOLDER = desc("Delete Folder");
    private static final By MOVE_OR_DROP = desc("Move or Drop File");
    private static final By MOVE_SHEET = text("Move to Folder");
    private static final By MOVE = desc("Move");

    private static By folderCard(String name) {
        return descStartsWith(name + ", ");
    }

    private static By menuOf(String folderName) {
        return AppiumBy.xpath("//android.view.ViewGroup[@content-desc='" + folderName + "']"
                + "/android.view.ViewGroup[@clickable='true'][last()]");
    }

    public void openFoldersTab() {
        // Inside a folder there are no bottom tabs: go back to the list first
        for (int i = 0; i < 3 && !isVisible(FOLDER_TAB); i++) {
            driver.navigate().back();
            appears(FOLDER_TAB, 3);
        }
        tap(FOLDER_TAB);
        if (!appears(NEW, 10)) {
            throw new IllegalStateException("The Folders tab did not open. On screen: " + describeScreen());
        }
    }

    public void createFolder(String name) {
        Log.info("Creating folder " + name);
        openNewFolderPopUp();
        waitForVisible(NAME_FIELD).sendKeys(name);
        tap(CREATE);
    }

    public void startFolderButCancel(String name) {
        openNewFolderPopUp();
        waitForVisible(NAME_FIELD).sendKeys(name);
        tap(CANCEL);
    }

    /** `New` sometimes ignores a tap made while the Folders list is still loading: tap again if needed. */
    private void openNewFolderPopUp() {
        for (int attempt = 0; attempt < 3; attempt++) {
            tap(NEW);
            if (appears(NAME_FIELD, 4)) {
                return;
            }
        }
        throw new IllegalStateException("The New Folder pop-up did not open. On screen: " + describeScreen());
    }

    public boolean isFolderListed(String name) {
        return appears(folderCard(name), 10);
    }

    public boolean isFolderGone(String name) {
        return disappears(folderCard(name), 10);
    }

    /** Number of items shown on the folder's card ("<name>, 1 items" → 1). */
    public int itemCount(String name) {
        String label = waitForVisible(folderCard(name)).getAttribute("content-desc");
        Matcher m = Pattern.compile(", (\\d+) items?").matcher(label);
        if (!m.find()) {
            throw new IllegalStateException("No item count on the folder card: " + label);
        }
        return Integer.parseInt(m.group(1));
    }

    public void openFolder(String name) {
        tap(folderCard(name));
        if (!appears(textMatchesRegex("\\d+ files?"), 10)) {
            throw new IllegalStateException("Folder " + name + " did not open. On screen: " + describeScreen());
        }
    }

    /** True if the open folder lists a recording with this name (labels there are "29 sec, <name>, <date>, <time>"). */
    public boolean folderContains(String recordingName) {
        return appears(AppiumBy.xpath("//android.view.ViewGroup[contains(@content-desc,'" + recordingName + "')]"), 10);
    }

    /** The ⋮ menu sometimes ignores a tap made while the folder screen is still loading: tap again if needed. */
    private void openMenu(String folderName) {
        for (int attempt = 0; attempt < 3; attempt++) {
            tap(menuOf(folderName));
            if (appears(desc("Delete"), 3)) {
                return;
            }
        }
        throw new IllegalStateException("The ⋮ menu of folder " + folderName + " did not open. On screen: "
                + describeScreen());
    }

    public void renameOpenFolder(String oldName, String newName) {
        Log.info("Renaming folder " + oldName + " → " + newName);
        openMenu(oldName);
        tap(desc("Rename"));
        WebElement field = waitForVisible(NAME_FIELD);
        field.clear();
        field.sendKeys(newName);
        tap(AppiumBy.xpath("(//android.view.ViewGroup[@content-desc='Save' or @content-desc='Rename' "
                + "or @content-desc='Update' or @content-desc='Done'])[last()]"));
    }

    /** ⋮ → Delete → confirm. With {@code alsoRecordings} the recordings inside are deleted too. */
    public void deleteOpenFolder(String name, boolean alsoRecordings) {
        Log.info("Deleting folder " + name + (alsoRecordings ? " with its recordings" : " (recordings kept)"));
        openMenu(name);
        tap(desc("Delete"));
        waitForVisible(text("Delete " + name + " folder?"));
        setAlsoDeleteRecordings(alsoRecordings);
        tap(DELETE_FOLDER);
        appears(NEW, 10);
    }

    /**
     * Sets the "Also delete all <n> recordings" tick box. NOTE (seen 2026-10-13): it is ALREADY TICKED by default when
     * the folder has recordings, so "keep the recordings" must untick it. Tapping the label does not toggle it; the
     * square at the row's left does. The state is read from a screenshot (a ticked box is filled dark).
     */
    private void setAlsoDeleteRecordings(boolean wanted) {
        By boxLocator = AppiumBy.xpath(
                "//android.view.ViewGroup[starts-with(@content-desc,'Also delete all')]/android.view.ViewGroup[1]");
        if (!appears(boxLocator, 3)) {
            return; // an empty folder may show no tick box
        }
        org.openqa.selenium.Rectangle r = driver.findElement(boxLocator).getRect();
        boolean ticked = isFilled(r);
        Log.info("'Also delete all recordings' is " + (ticked ? "ticked" : "not ticked") + " by default");
        for (int attempt = 0; attempt < 2 && ticked != wanted; attempt++) {
            driver.executeScript("mobile: clickGesture", Map.of("x", r.x + r.width / 2, "y", r.y + r.height / 2));
            pause(800);
            ticked = isFilled(r);
        }
        if (ticked != wanted) {
            throw new IllegalStateException("Could not " + (wanted ? "tick" : "untick")
                    + " 'Also delete all recordings' in the delete-folder pop-up");
        }
        Log.info("'Also delete all recordings' is now " + (wanted ? "ticked" : "unticked"));
    }

    /** True when most of the box's inner area is dark: an unticked box is white with a thin grey border. */
    private boolean isFilled(org.openqa.selenium.Rectangle box) {
        try {
            byte[] png = driver.getScreenshotAs(org.openqa.selenium.OutputType.BYTES);
            java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(png));
            int dark = 0;
            int total = 0;
            int inset = box.width / 4;
            for (int px = box.x + inset; px < box.x + box.width - inset; px += 2) {
                for (int py = box.y + inset; py < box.y + box.height - inset; py += 2) {
                    int rgb = image.getRGB(px, py);
                    int brightness = ((rgb >> 16 & 0xff) + (rgb >> 8 & 0xff) + (rgb & 0xff)) / 3;
                    total++;
                    if (brightness < 100) {
                        dark++;
                    }
                }
            }
            return total > 0 && dark * 100 / total > 40;
        } catch (java.io.IOException e) {
            return false;
        }
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Clean-up: deletes the folder (and anything in it) if it still exists. */
    public void deleteFolderIfPresent(String name) {
        tap(FOLDER_TAB);
        if (appears(folderCard(name), 10)) {
            openFolder(name);
            deleteOpenFolder(name, true);
        }
    }

    // ---- Moving a recording ----

    /** Home: long-press the recording → Move or Drop File → choose the folder → Move. */
    public void moveRecordingToFolder(String recordingLabelStart, String folderName) {
        Log.info("Moving " + recordingLabelStart + " to folder " + folderName);
        tap(HOME_TAB);
        WebElement card = waitForVisible(descStartsWith(recordingLabelStart));
        driver.executeScript("mobile: longClickGesture",
                Map.of("elementId", ((org.openqa.selenium.remote.RemoteWebElement) card).getId(), "duration", 1200));
        tap(MOVE_OR_DROP);
        if (!appears(MOVE_SHEET, 10)) {
            throw new IllegalStateException("The Move to Folder sheet did not open. On screen: " + describeScreen());
        }
        tap(folderCard(folderName));
        tap(MOVE);
        disappears(MOVE_SHEET, 10);
    }

    private static By textMatchesRegex(String regex) {
        return AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"" + regex + "\")");
    }
}
