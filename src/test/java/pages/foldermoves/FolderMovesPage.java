package pages.foldermoves;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Log;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Map;

/**
 * Moving recordings between folders, searching inside a folder, and folder colours (explored 2026-10-16).
 * - Home: long-press a recording → `Move or Drop File` → sheet "Move to Folder" (folders as "<name>, <n> item(s)",
 *   also `New Folder`) → pick → `Move`. A Home card in a folder is labelled "<folder>, <recording>, <len>, <time>".
 * - Inside a folder: long-press a recording → "1 file selected" (no action bar) → ⋮ in the title bar →
 *   `Move to Home` / `Move to Another Folder` (sheet lists the OTHER folders) / `Delete File`.
 * - Inside a folder: "Search..." box filters at once; the count line shows "<n> file(s)";
 *   no match → "0 files" + "No Recordings Match".
 * - New Folder pop-up: 9 unlabeled colour circles under "Folder Color" (first = grey, the default). The folder's
 *   icon on the Folders tab takes a light tint of the picked colour. Colours are read from screenshots at run time.
 */
public class FolderMovesPage extends BasePage {

    private static final By HOME_TAB = desc("Home");
    private static final By FOLDER_TAB = AppiumBy.xpath("//android.view.View[@content-desc='Folders']"); // bottom tab (a Search chip is also "Folders")
    private static final By NEW = AppiumBy.xpath("//*[@content-desc='New folder' or @content-desc='New']"); // floating "New folder" since app 1.0.8
    private static final By MOVE_OR_DROP = desc("Move"); // "Move or Drop File" before app 1.0.8
    private static final By MOVE_SHEET = text("Move to Folder");
    private static final By MOVE = desc("Move");
    private static final By SELECTED = AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"\\d+ files? selected\")");
    private static final By FILE_COUNT = AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"^\\d+ files?$\")");
    private static final By SEARCH_BOX = className("android.widget.EditText");
    private static final By NO_MATCH = text("No Recordings Match");
    private static final By POP_UP = AppiumBy.xpath("//*[starts-with(@content-desc,'New folder, ') or starts-with(@content-desc,'New Folder, Folder Color')]");
    private static final By NAME_FIELD = className("android.widget.EditText");
    private static final By CREATE = AppiumBy.xpath("(//*[@content-desc='Create folder' or @content-desc='Create'])[last()]");
    // App 1.0.8: labelled RadioButtons (Red, Orange (default), Yellow, Green, Blue, Purple, Pink, Grey);
    // older builds: 9 unlabeled circles
    private static final By COLOUR_CIRCLES = AppiumBy.xpath("//android.widget.RadioButton | //android.view.ViewGroup["
            + "starts-with(@content-desc,'New Folder, Folder Color')]//android.view.ViewGroup[@clickable='true' and "
            + "(not(@content-desc) or @content-desc='')]");

    /** A folder in the Move to Folder sheet or on the Folders tab ("<name>, 1 item"), not a Home recording card. */
    private static By folderEntry(String name) {
        return AppiumBy.xpath("//*[(self::android.view.ViewGroup or self::android.widget.Button) and starts-with(@content-desc,'" + name + ", ') and "
                + "(contains(@content-desc,' item') or contains(@content-desc,' recording')) and not(contains(@content-desc,'sec')) "
                + "and not(contains(@content-desc,' min'))]");
    }

    private static By folderMenu(String folderName) {
        // "Folder actions" since app 1.0.8 (an unlabeled ⋮ before)
        // with a file selected the button is "Selection actions" (app 1.0.8)
        return AppiumBy.xpath("//*[@content-desc='Selection actions' or @content-desc='Folder actions'] | //android.view.ViewGroup[@content-desc='" + folderName
                + "']/android.view.ViewGroup[@clickable='true'][last()]");
    }

    private void longPress(By locator) {
        WebElement card = waitForVisible(locator);
        driver.executeScript("mobile: longClickGesture",
                Map.of("elementId", ((org.openqa.selenium.remote.RemoteWebElement) card).getId(), "duration", 2500));
    }

    private void pickInMoveSheet(String folderName) {
        if (!appears(MOVE_SHEET, 10)) {
            throw new IllegalStateException("The Move to Folder sheet did not open. On screen: " + describeScreen());
        }
        tap(folderEntry(folderName));
        tap(MOVE);
        disappears(MOVE_SHEET, 10);
    }

    /** Home: long-press the recording (not in a folder yet) → Move or Drop File → folder → Move. */
    public void moveFromHome(String recordingName, String folderName) {
        Log.info("Home: moving " + recordingName + " into folder " + folderName);
        tap(HOME_TAB);
        longPress(descStartsWith(recordingName + ", "));
        tap(MOVE_OR_DROP);
        pickInMoveSheet(folderName);
    }

    /** Opens the folder from the Folders tab. */
    public void openFolder(String folderName) {
        tap(FOLDER_TAB);
        dismissTipIfShown();
        tap(folderEntry(folderName));
        if (!appears(FILE_COUNT, 10)) {
            throw new IllegalStateException("Folder " + folderName + " did not open. On screen: " + describeScreen());
        }
    }

    /** Inside the open folder: long-press the recording → ⋮ → the given menu item. */
    private void selectAndChoose(String folderName, String recordingName, String menuItem) {
        longPress(AppiumBy.xpath("//android.view.ViewGroup[starts-with(@content-desc,'" + recordingName + ", ') "
                + "or contains(@content-desc,', " + recordingName + ", ')]"));
        if (!appears(SELECTED, 5)) {
            throw new IllegalStateException("Long-press did not select " + recordingName + ". On screen: " + describeScreen());
        }
        for (int attempt = 0; attempt < 3 && !isVisible(desc(menuItem)); attempt++) {
            tap(folderMenu(folderName));
            appears(desc(menuItem), 3);
        }
        tap(desc(menuItem));
    }

    public void moveToAnotherFolder(String fromFolder, String recordingName, String toFolder) {
        Log.info("Folder " + fromFolder + ": moving " + recordingName + " to folder " + toFolder);
        selectAndChoose(fromFolder, recordingName, "Move to Another Folder");
        pickInMoveSheet(toFolder);
    }

    public void moveToHome(String folderName, String recordingName) {
        Log.info("Folder " + folderName + ": moving " + recordingName + " to Home");
        selectAndChoose(folderName, recordingName, "Move to Home");
        appears(FILE_COUNT, 10);
    }

    /** True when the folder screen's moved-to list has this recording (labels "<name>, Note · 2:53 PM, 29 sec" since app 1.0.8, "29 sec, <name>, <date>, <time>" before). */
    public boolean folderShows(String recordingName) {
        return appears(AppiumBy.xpath("//android.view.ViewGroup[starts-with(@content-desc,'" + recordingName + ", ') "
                + "or contains(@content-desc,', " + recordingName + ", ')]"), 10);
    }

    public void searchInFolder(String term) {
        Log.info("Searching the folder for '" + term + "'");
        WebElement box = waitForVisible(SEARCH_BOX);
        box.clear();
        box.sendKeys(term);
        pause(2000);
    }

    /** Count line inside the folder, e.g. "1 file" → 1. */
    public int shownFileCount() {
        return Integer.parseInt(textOf(FILE_COUNT).replaceAll("\\D+", ""));
    }

    public boolean isNoMatchShown() {
        return appears(NO_MATCH, 10);
    }

    // ---- Colour ----

    /**
     * New → name → taps colour circle number {@code which} (1 = first) → Create. Returns the circle's colour,
     * read from the screen before tapping.
     */
    public Color createFolderWithColour(String name, int which) {
        tap(FOLDER_TAB);
        dismissTipIfShown();
        for (int attempt = 0; attempt < 3 && !isVisible(NAME_FIELD); attempt++) {
            tap(NEW);
            appears(NAME_FIELD, 4);
        }
        waitForVisible(NAME_FIELD).sendKeys(name);
        java.util.List<WebElement> circles = driver.findElements(COLOUR_CIRCLES);
        if (circles.size() < which) {
            throw new IllegalStateException("Only " + circles.size() + " colour circles in the New Folder pop-up");
        }
        Rectangle r = circles.get(which - 1).getRect();
        // the circle is as wide as the element, at its top; its centre stays the same when it is picked
        int cx = r.x + r.width / 2;
        int cy = r.y + r.width / 2;
        Color colour = averageColour(new Rectangle(cx - 6, cy - 6, 12, 12), false);
        Log.info("Folder colour " + which + " is " + hex(colour) + "; creating folder " + name);
        driver.executeScript("mobile: clickGesture", Map.of("x", cx, "y", cy));
        pause(500);
        tap(CREATE);
        disappears(POP_UP, 10);
        return colour;
    }

    /** Average colour of the tinted pixels of the folder's icon on the Folders tab (null if the icon is grey). */
    public Color folderIconColour(String name) {
        tap(FOLDER_TAB);
        dismissTipIfShown();
        Rectangle card = waitForVisible(folderEntry(name)).getRect();
        // the icon fills the upper part of the card, above the name and item count
        Rectangle icon = new Rectangle(card.x + card.width / 4, card.y + card.height / 10, card.height / 3, card.width / 2);
        Color colour = averageColour(icon, true);
        Log.info("Icon of folder " + name + ": " + (colour == null ? "grey (no tint)" : hex(colour)));
        return colour;
    }

    /** Difference between two colours' hues in degrees (0–180). */
    public static float hueDifference(Color a, Color b) {
        float ha = Color.RGBtoHSB(a.getRed(), a.getGreen(), a.getBlue(), null)[0] * 360;
        float hb = Color.RGBtoHSB(b.getRed(), b.getGreen(), b.getBlue(), null)[0] * 360;
        float d = Math.abs(ha - hb);
        return d > 180 ? 360 - d : d;
    }

    public static boolean isGrey(Color c) {
        return Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null)[1] < 0.12f;
    }

    public static String hex(Color c) {
        return c == null ? "none" : String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    /**
     * Average colour in the area (element coordinates; the screenshot is scaled to match).
     * With {@code tintedOnly}, only clearly coloured pixels count, and null is returned when there are few.
     */
    private Color averageColour(Rectangle area, boolean tintedOnly) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(driver.getScreenshotAs(OutputType.BYTES)));
            double scale = (double) image.getWidth() / driver.manage().window().getSize().width;
            long red = 0, green = 0, blue = 0, used = 0, total = 0;
            for (int x = area.x; x < area.x + area.width; x += 2) {
                for (int y = area.y; y < area.y + area.height; y += 2) {
                    int px = (int) (x * scale), py = (int) (y * scale);
                    if (px >= image.getWidth() || py >= image.getHeight()) {
                        continue;
                    }
                    total++;
                    Color c = new Color(image.getRGB(px, py));
                    if (tintedOnly && Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null)[1] < 0.12f) {
                        continue;
                    }
                    red += c.getRed();
                    green += c.getGreen();
                    blue += c.getBlue();
                    used++;
                }
            }
            if (used == 0 || (tintedOnly && used * 100 / total < 15)) {
                return null;
            }
            return new Color((int) (red / used), (int) (green / used), (int) (blue / used));
        } catch (IOException e) {
            throw new IllegalStateException("Could not read a screenshot", e);
        }
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
