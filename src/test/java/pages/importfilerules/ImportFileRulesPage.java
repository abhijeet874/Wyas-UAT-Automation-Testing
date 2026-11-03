package pages.importfilerules;

import driver.DriverManager;
import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Adb;
import utils.Config;
import utils.Log;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Map;
import java.time.format.DateTimeFormatter;

/**
 * What Import File accepts and refuses (explored 2026-10-16 on the HMD phone):
 * - A non-audio file (.txt) is listed in the Android file picker but greyed out (enabled=false), so it cannot be picked.
 * - A text file renamed to .m4a can be picked; Home shows "Uploading, 1, of, 1" → "Upload failed, 1, of, 1" (✕)
 *   and no recording is added.
 * - The same audio file picked twice is accepted twice, without a warning: two separate cards with the same name.
 * The picker is opened on its Downloads folder (Show roots → Downloads), because its search only covers "Recent",
 * which leaves out files the app cannot open.
 */
public class ImportFileRulesPage extends BasePage {

    private static final String PHONE_FOLDER = "/sdcard/Download/";

    private static final By RECORDING_TAB = desc("Record or import"); // floating button since app 1.0.8
    private static final By IMPORT_FILE = desc("Import File");
    private static final By PICKER_ROOTS = desc("Show roots");
    private static final By PICKER_SEARCH = AppiumBy.xpath("//*[@content-desc='Search' and not(@package='" + Config.get("appPackage") + "')]"); // the picker's, not Oneverse's own Search (app 1.0.8)
    private static final By UPLOAD_COMPLETE = text("Upload Complete");
    private static final By UPLOAD_FAILED = descStartsWith("Upload failed");
    private static final By GOT_IT = desc("Got it");

    /** What happened after a file was picked. */
    public enum UploadResult { COMPLETE, FAILED, NOTHING }

    /** Writes a small text file to the phone under a unique name; returns the name without the extension. */
    public static String pushTextFile(String prefix, String extension) {
        String base = "oneverse_" + prefix + "_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMdd_HHmmss"));
        try {
            Path local = Files.createTempFile(base, extension);
            Files.writeString(local, "This is a text file, not audio. Made by the automation test.", StandardCharsets.UTF_8);
            push(local, base + extension);
            Files.deleteIfExists(local);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Could not write the test file " + base + extension, e);
        }
        return base;
    }

    private static void push(Path local, String phoneName) {
        String udid = udid();
        Log.info("Copying " + phoneName + " to the phone's Download folder");
        Adb.run(udid, "push", local.toString(), PHONE_FOLDER + phoneName);
        Adb.run(udid, "shell", "am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE",
                "-d", "file://" + PHONE_FOLDER + phoneName);
    }

    public static void removeFile(String baseName) {
        Adb.run(udid(), "shell", "rm -f " + PHONE_FOLDER + baseName + ".*");
    }

    private static String udid() {
        return String.valueOf(DriverManager.getDriver().getCapabilities().getCapability("appium:deviceUDID"));
    }

    /** Recording tab → Import File → file picker → its Downloads folder → waits until the file is listed. */
    public void openPickerAt(String fileName) {
        Log.info("Import File: opening the picker on Downloads to find " + fileName);
        tap(RECORDING_TAB);
        tap(IMPORT_FILE);
        if (!appears(PICKER_SEARCH, 15)) {
            throw new IllegalStateException("The file picker did not open after Import File. On screen: " + describeScreen());
        }
        // The picker remembers its last folder. Unless it is already on Downloads, open the side drawer (Show roots)
        // → Downloads; tapping "Downloads" before the drawer is open does nothing, so retry
        By inDownloads = text("Files in downloads");
        for (int attempt = 1; attempt <= 3 && !appears(inDownloads, attempt == 1 ? 2 : 8); attempt++) {
            tap(PICKER_ROOTS);
            appears(text("Open from"), 5);
            sleep(1000);
            tap(AppiumBy.xpath("//android.widget.TextView[@text='Downloads' or @text='Download']"));
        }
        // Downloads can hold many files (sorted by name): search inside it so the file is on screen
        if (!appears(fileNameIn(fileName), 3)) {
            tap(PICKER_SEARCH);
            WebElement box = waitForVisible(className("android.widget.AutoCompleteTextView"));
            box.sendKeys(fileName.replaceFirst("\\.[^.]+$", ""));
            driver.executeScript("mobile: pressKey", Map.of("keycode", 66));
        }
        if (!appears(fileNameIn(fileName), 10)) {
            throw new IllegalStateException(fileName + " is not listed in the picker's Downloads folder. On screen: "
                    + describeScreen());
        }
    }

    /** True when the picker lets the file be picked (a file the app cannot open is greyed out). */
    public boolean canPick(String fileName) {
        WebElement item = driver.findElement(AppiumBy.xpath(
                "//android.widget.TextView[@text='" + fileName + "']/ancestor::*[@clickable='true'][1]"));
        String enabled = item.getAttribute("enabled");
        Log.info("Picker item " + fileName + ": enabled=" + enabled);
        return Boolean.parseBoolean(enabled);
    }

    /** Taps the file (even a greyed-out one, to show nothing happens) and waits briefly. */
    public void tapFile(String fileName) {
        driver.findElement(fileNameIn(fileName)).click();
    }

    /** Leaves the picker without picking anything (Back until the app is in front again). */
    public void closePicker() {
        returnToApp();
        appears(desc("Home"), 15);
    }

    public boolean isPickerStillOpen() {
        return !isAppInFront();
    }

    /** After picking a file: waits for "Upload Complete" (closes it) or "Upload failed". */
    public UploadResult waitForUploadResult(int seconds) {
        try {
            By shown = waitForFirstOf(seconds, UPLOAD_COMPLETE, UPLOAD_FAILED);
            if (shown.equals(UPLOAD_COMPLETE)) {
                Log.info("Upload Complete, closing the pop-up");
                tap(GOT_IT);
                return UploadResult.COMPLETE;
            }
            Log.info("The app says: Upload failed");
            return UploadResult.FAILED;
        } catch (org.openqa.selenium.TimeoutException e) {
            return UploadResult.NOTHING;
        }
    }

    /** Number of Home cards whose name is exactly this file name. */
    public int cardsNamed(String name) {
        By cards = AppiumBy.xpath("//android.view.ViewGroup[starts-with(@content-desc,'" + name + ", ') "
                + "and (contains(@content-desc,'sec') or contains(@content-desc,'min'))]");
        appears(cards, 10);
        return driver.findElements(cards).size();
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static By fileNameIn(String fileName) {
        return AppiumBy.xpath("//android.widget.TextView[@text='" + fileName + "']");
    }
}
