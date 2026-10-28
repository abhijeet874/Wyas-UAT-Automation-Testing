package pages.homedashboard;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import pages.BasePage;
import utils.Log;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Top of Home: device chip ("<name>, <battery>%" when connected, name + `Connect` when not), and the two cards
 * "Pending Import, <n>, Recordings, View >" / "Pending Generation, <n>, …". Their View screens say "<n> files waiting".
 */
public class HomeDashboardPage extends BasePage {

    private static final By DEVICE_CHIP = AppiumBy.androidUIAutomator(
            "new UiSelector().clickable(true).descriptionMatches(\"^.+, \\d+%$\")");
    // app 1.0.8: chip "<name>, Connected" and the battery as its own text "94%"
    private static final By DEVICE_CHIP_NEW = AppiumBy.androidUIAutomator(
            "new UiSelector().clickable(true).descriptionMatches(\"^.+, Connected$\")");
    private static final By BATTERY = AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"^\\d+%$\")");
    private static final By PENDING_IMPORT = descStartsWith("Pending Import, ");
    private static final By PENDING_GENERATION = descStartsWith("Pending Generation, ");
    private static final By FILES_WAITING = AppiumBy.androidUIAutomator(
            "new UiSelector().textMatches(\"\\d+ files? waiting\")");

    /** [name, battery %] from the Home chip, e.g. ["Hjj", "100"]. */
    public String[] deviceChip() {
        By chip;
        try {
            chip = waitForFirstOf(15, DEVICE_CHIP_NEW, DEVICE_CHIP);
        } catch (org.openqa.selenium.TimeoutException e) {
            throw new IllegalStateException("Home shows no connected device (name + battery %). Connect the device. "
                    + "On screen: " + describeScreen());
        }
        if (chip == DEVICE_CHIP_NEW) {
            String label = driver.findElement(DEVICE_CHIP_NEW).getAttribute("content-desc");
            String name = label.substring(0, label.lastIndexOf(", Connected"));
            String battery = appears(BATTERY, 10) ? textOf(BATTERY).replace("%", "") : "?";
            return new String[]{name, battery};
        }
        Matcher m = Pattern.compile("^(.+), (\\d+)%$").matcher(driver.findElement(DEVICE_CHIP).getAttribute("content-desc"));
        if (!m.find()) {
            throw new IllegalStateException("Could not read the device chip");
        }
        return new String[]{m.group(1), m.group(2)};
    }

    public int pendingImportOnCard() {
        return cardCount(PENDING_IMPORT, "Pending Import");
    }

    public int pendingGenerationOnCard() {
        return cardCount(PENDING_GENERATION, "Pending Generation");
    }

    private int cardCount(By card, String name) {
        String label = waitForVisible(card).getAttribute("content-desc");
        // "…, 2 Recordings" (app 1.0.8) / "…, 02, Recordings, View >" (older)
        Matcher m = Pattern.compile(name + ", (\\d+)").matcher(label);
        if (!m.find()) {
            throw new IllegalStateException("No count on the " + name + " card: " + label);
        }
        return Integer.parseInt(m.group(1));
    }

    /** Opens the card's View screen and returns its "<n> files waiting" number (0 when it shows none). */
    public int openAndCountWaiting(String cardName) {
        tap(cardName.equals("Pending Import") ? PENDING_IMPORT : PENDING_GENERATION);
        if (!appears(FILES_WAITING, 15)) {
            Log.info(cardName + " list shows no 'files waiting' line; counting it as 0");
            return 0;
        }
        String text = driver.findElement(FILES_WAITING).getText();
        Log.info(cardName + " list: " + text);
        return Integer.parseInt(text.replaceAll("\\D.*", ""));
    }
}
