package pages.importfile;

import driver.DriverManager;
import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Adb;
import utils.Config;
import utils.Log;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Importing an audio file from the phone's storage.
 * The test copies one of the files in src/test/resources/audio/ to the phone's Download folder under a unique
 * name, then: `Recording` tab → `Import File` → Android file picker → Search the name → tap it →
 * "Upload Complete" pop-up (`Got it`) → back on Home with a card labelled "<name>, <n> sec, <time>".
 */
public class ImportFilePage extends BasePage {

    private static final String PHONE_FOLDER = "/storage/emulated/0/Wyas UAT Test Data/";

    private static final By RECORDING_TAB = desc("Record or import"); // floating button since app 1.0.8
    private static final By IMPORT_FILE = desc("Import File");
    // Android file picker (DocumentsUI; the package name differs between phones, so it is not used)
    private static final By PICKER_SEARCH = AppiumBy.xpath("//*[@content-desc='Search' and not(@package='" + Config.get("appPackage") + "')]"); // the picker's, not Oneverse's own Search (app 1.0.8)
    private static final By PICKER_QUERY = className("android.widget.AutoCompleteTextView");
    private static final By UPLOAD_COMPLETE = text("Upload Complete");
    private static final By GOT_IT = desc("Got it");

    /**
     * Copies a test audio file to the phone under a unique name and returns that name without the extension
     * (which is how the app labels the card), e.g. "oneverse_clear_meeting_speech_1013_173322".
     */
    public static String pushTestAudio(String resourceFile) {
        Path source = Path.of("src", "test", "resources", "audio", resourceFile);
        if (!Files.exists(source)) {
            throw new IllegalStateException("Test audio not found: " + source);
        }
        String base = "oneverse_" + resourceFile.replaceFirst("\\.[^.]+$", "") + "_"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMdd_HHmmss"));
        String extension = resourceFile.substring(resourceFile.lastIndexOf('.'));
        String udid = String.valueOf(DriverManager.getDriver().getCapabilities().getCapability("appium:deviceUDID"));
        Log.info("Copying " + resourceFile + " to the phone as " + base + extension);
        Adb.run(udid, "push", source.toString(), PHONE_FOLDER + base + extension);
        // Let the file picker see the new file right away
        Adb.run(udid, "shell", "am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE",
                "-d", "file://" + PHONE_FOLDER + base + extension);
        return base;
    }

    /** Removes test audio files the run copied to the phone. */
    public static void removeTestAudio(String baseName) {
        String udid = String.valueOf(DriverManager.getDriver().getCapabilities().getCapability("appium:deviceUDID"));
        Adb.run(udid, "shell", "rm", "-f", PHONE_FOLDER + baseName + ".*");
    }

    /** Recording tab → Import File → picker → search the file → pick it → close "Upload Complete". */
    public void importFile(String baseName) {
        Log.info("Importing " + baseName + " through Import File");
        tap(RECORDING_TAB);
        tap(IMPORT_FILE);
        if (!appears(PICKER_SEARCH, 15)) {
            throw new IllegalStateException("The file picker did not open after Import File. On screen: "
                    + describeScreen());
        }
        tap(PICKER_SEARCH);
        waitForVisible(PICKER_QUERY).sendKeys(baseName);
        driver.executeScript("mobile: performEditorAction", java.util.Map.of("action", "search"));
        By result = AppiumBy.xpath("//android.widget.TextView[starts-with(@text,'" + baseName + "')]");
        // The picker remembers its last folder; in some folders the keyboard's search action does nothing, and a
        // file copied a moment ago can take a few seconds to reach the picker's search index: search again
        for (int attempt = 0; attempt < 5 && !appears(result, 6); attempt++) {
            Log.info("File not in the picker's search results yet, searching again");
            WebElement box = waitForVisible(PICKER_QUERY);
            box.clear();
            box.sendKeys(baseName);
            driver.executeScript("mobile: pressKey", java.util.Map.of("keycode", 66));
        }
        if (!appears(result, 10)) {
            throw new IllegalStateException("The file " + baseName + " was not found in the file picker. "
                    + "On screen: " + describeScreen());
        }
        tap(result);
        // 2.0.0: the picker closes and the app returns to Home directly (no "Upload Complete" dialog).
        // Keep the old path in case an older build still shows the dialog.
        try {
            By reached = waitForFirstOf(60, UPLOAD_COMPLETE, HOME_TAB);
            if (reached == UPLOAD_COMPLETE) {
                Log.info("Upload Complete, closing the pop-up");
                tap(GOT_IT);
            } else {
                Log.info("Returned to Home after import (no Upload Complete dialog)");
            }
        } catch (org.openqa.selenium.TimeoutException e) {
            throw new IllegalStateException("No 'Upload Complete' and no return to Home after picking the file. On screen: "
                    + describeScreen());
        }
    }
}
