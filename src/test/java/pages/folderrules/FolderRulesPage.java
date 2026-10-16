package pages.folderrules;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Log;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rules of the Folders tab (explored 2026-10-16):
 * - No folders: "No Folders Yet" / "Create a folder to organize your recordings." and a `New Folder` button.
 * - With folders: a count line "1 Folder" / "3 Folders" above the cards.
 * - New Folder pop-up ("New Folder, Folder Color"): an empty name, a name of only spaces, or the name of an existing
 *   folder (also in other letter case) is refused WITHOUT a message: `Create` does nothing and the pop-up stays open.
 * Creating and deleting folders is done with pages.folders.FoldersPage.
 */
public class FolderRulesPage extends BasePage {

    private static final By FOLDER_TAB = desc("Folder");
    private static final By NEW = desc("New");
    private static final By NO_FOLDERS_YET = text("No Folders Yet");
    private static final By NEW_FOLDER_BUTTON = desc("New Folder");
    private static final By COUNT_LINE = AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"^\\d+ Folders?$\")");
    private static final By POP_UP = descStartsWith("New Folder, Folder Color");
    private static final By NAME_FIELD = className("android.widget.EditText");
    private static final By CREATE = desc("Create");
    private static final By CANCEL = desc("Cancel");

    public void openFoldersTab() {
        tap(FOLDER_TAB);
        if (!appears(NEW, 10)) {
            throw new IllegalStateException("The Folders tab did not open. On screen: " + describeScreen());
        }
        dismissTipIfShown();
    }

    /** Folder count read from the screen: the "N Folders" line, or 0 when "No Folders Yet" is shown. */
    public int folderCount() {
        By shown = waitForFirstOf(15, COUNT_LINE, NO_FOLDERS_YET);
        if (shown.equals(NO_FOLDERS_YET)) {
            return 0;
        }
        String line = textOf(COUNT_LINE);
        Matcher m = Pattern.compile("^(\\d+)").matcher(line);
        if (!m.find()) {
            throw new IllegalStateException("Could not read the folder count from: " + line);
        }
        return Integer.parseInt(m.group(1));
    }

    /** The count line exactly as shown, e.g. "1 Folder" (empty when there are no folders). */
    public String countLine() {
        return isVisible(COUNT_LINE) ? textOf(COUNT_LINE) : "";
    }

    public boolean isNoFoldersYetShown() {
        return appears(NO_FOLDERS_YET, 10) && isVisible(text("Create a folder to organize your recordings."));
    }

    public boolean isNewFolderButtonShown() {
        return isVisible(NEW_FOLDER_BUTTON);
    }

    /** New → (types the name, if any) → Create. The pop-up may stay open if the name is refused. */
    public void tryToCreate(String name) {
        for (int attempt = 0; attempt < 3 && !isVisible(NAME_FIELD); attempt++) {
            tap(NEW);
            appears(NAME_FIELD, 4);
        }
        WebElement field = waitForVisible(NAME_FIELD);
        field.clear();
        if (!name.isEmpty()) {
            field.sendKeys(name);
        }
        Log.info("New Folder: Create with the name '" + name + "'");
        tap(CREATE);
    }

    /** True when the New Folder pop-up is still open a few seconds after Create (the name was refused). */
    public boolean popUpStaysOpen() {
        return !disappears(POP_UP, 4) && isVisible(CREATE);
    }

    public void cancelPopUp() {
        tap(CANCEL);
        disappears(POP_UP, 5);
    }

    /** Number of folder cards whose name is exactly this (any letter case is a different name to the test). */
    public int cardsNamed(String name) {
        By cards = AppiumBy.xpath("//android.view.ViewGroup[starts-with(@content-desc,'" + name + ", ') "
                + "and (contains(@content-desc,' item'))]");
        appears(cards, 10);
        return driver.findElements(cards).size();
    }
}
