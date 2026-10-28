package pages.devicestorage;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import pages.device.DevicePage;
import utils.Log;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Device details and Device Storage (explored 2026-10-16):
 * My Devices → connected card → details: `Disconnect Device`, name, "Connected via Bluetooth", battery,
 * "Device Information" → "Serial Number" + value, `Hide Device` (a Switch), `≡, Storage, Manage`, `Forget Device`.
 * Device Storage: one row per file on the device, newest first, labelled "yyyy-MM-dd HH:mm:ss.mp3"
 * (an app recording's original name + ".m4a" since app 1.0.8, ".mp3" before). The red bin at the row's right end (its own
 * unlabeled element since 1.0.8):
 * tapping there opens "Delete file?" / "This file will be permanently removed from the device." → `Cancel` / `Delete`.
 */
public class DeviceStoragePage extends BasePage {

    private static final By CONNECTED_CARD = AppiumBy.xpath(
            "//android.view.ViewGroup[contains(@content-desc,'Connected via Bluetooth') or contains(@content-desc,', Connected,')]");
    // ("<name>, <serial>, Connected, <battery>%, ● Active" since app 1.0.8; "…, Connected via Bluetooth, …" before)
    private static final By SERIAL_VALUE = AppiumBy.xpath(
            "//android.widget.TextView[@text='Serial Number']/following::android.widget.TextView[1]");
    private static final By STORAGE = AppiumBy.xpath("//android.view.ViewGroup[contains(@content-desc,'Storage')]");
    private static final By STORAGE_TITLE = text("Device Storage");
    private static final By FILE_ROWS = AppiumBy.androidUIAutomator(
            "new UiSelector().descriptionMatches(\"^\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.(mp3|m4a).*\")");
    private static final By DELETE_FILE_POP_UP = text("Delete file?");

    /** My Devices → the connected device's details. */
    public void openConnectedDeviceDetails() {
        new DevicePage().openMyDevices();
        tap(CONNECTED_CARD);
        if (!appears(text("Device Information"), 15)) {
            throw new IllegalStateException("Device details did not open. On screen: " + describeScreen());
        }
    }

    public String serialOnDetails() {
        return textOf(SERIAL_VALUE).trim();
    }

    /** From the details screen: Storage (Manage) → Device Storage. Waits for the file list to load. */
    public void openStorageFromDetails() {
        tap(STORAGE);
        if (!appears(STORAGE_TITLE, 15)) {
            throw new IllegalStateException("Device Storage did not open. On screen: " + describeScreen());
        }
        appears(FILE_ROWS, 20);
    }

    /** File names shown on screen (the top of the list, newest first). */
    public List<String> visibleFiles() {
        List<String> names = new ArrayList<>();
        for (WebElement row : driver.findElements(FILE_ROWS)) {
            String label = row.getAttribute("content-desc");
            names.add(label.contains(",") ? label.substring(0, label.indexOf(',')) : label);
        }
        return names;
    }

    public boolean lists(String fileName) {
        return appears(row(fileName), 20);
    }

    /** Taps the bin at the row's right end → "Delete file?" → Delete. */
    public void deleteFile(String fileName) {
        Log.info("Device Storage: deleting " + fileName);
        Rectangle r = waitForVisible(row(fileName)).getRect();
        for (int attempt = 0; attempt < 3 && !isVisible(DELETE_FILE_POP_UP); attempt++) {
            driver.executeScript("mobile: clickGesture", Map.of("x", r.x + r.width - r.height / 2, "y", r.y + r.height / 2));
            appears(DELETE_FILE_POP_UP, 4);
        }
        if (!isVisible(DELETE_FILE_POP_UP)) {
            throw new IllegalStateException("The 'Delete file?' pop-up did not open. On screen: " + describeScreen());
        }
        tap(AppiumBy.xpath("(//android.view.ViewGroup[@content-desc='Delete'])[last()]"));
        disappears(DELETE_FILE_POP_UP, 10);
    }

    private static By row(String fileName) {
        return AppiumBy.xpath("//android.view.ViewGroup[starts-with(@content-desc,'" + fileName + "')]");
    }
}
