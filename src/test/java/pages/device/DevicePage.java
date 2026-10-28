package pages.device;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import pages.BasePage;
import pages.login.LoginPage;
import utils.Log;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Bluetooth recording device in My Devices.
 * Card: "<name>, <serial>, Connected via Bluetooth, <battery>%, ● Active" → details: `Disconnect Device`,
 * Serial Number, `Hide Device`, Storage `Manage`, `Forget Device` → "Forget Device?" → `Forget`
 * → "No Devices Found". Reconnect: `Add Device` → "Discovered Devices" lists every Oneverse device nearby as
 * "Oneverse, <serial>" (other people's too!), so ours is picked by its serial → `Connect` → "Name Your Device"
 * → `Save` → Home shows "<name>, <battery>%". No button on the device has to be pressed.
 */
public class DevicePage extends BasePage {

    private static final By MY_DEVICES = desc("My Devices");
    private static final By ADD_DEVICE = desc("Add Device");
    private static final By FORGET_DEVICE = desc("Forget Device");
    private static final By FORGET = desc("Forget");
    private static final By NO_DEVICES = text("No Devices Found");
    private static final By CONNECTED_CARD = AppiumBy.xpath(
            "//android.view.ViewGroup[contains(@content-desc,'Connected via Bluetooth') or contains(@content-desc,', Connected,')]");
    // ("<name>, <serial>, Connected, <battery>%, ● Active" since app 1.0.8; "…, Connected via Bluetooth, …" before)
    private static final By CONNECT = desc("Connect");
    private static final By NAME_YOUR_DEVICE = text("Name Your Device");
    // the pop-up's own box: since app 1.0.8 Home's "Search recordings" box is also on screen behind it
    private static final By NAME_FIELD = AppiumBy.xpath("(//android.widget.EditText)[last()]");
    private static final By SAVE = desc("Save");
    private static final By HOME_TAB = desc("Home");

    /** Name and serial of a connected device. */
    public record Device(String name, String serial) { }

    public void openMyDevices() {
        new LoginPage().openProfile();
        tap(MY_DEVICES);
        if (!appears(ADD_DEVICE, 10)) {
            throw new IllegalStateException("My Devices did not open. On screen: " + describeScreen());
        }
    }

    /** Reads the connected device from its card, e.g. "Automation test, M15085271, Connected via Bluetooth, …". */
    public Device connectedDevice() {
        if (!appears(CONNECTED_CARD, 15)) {
            throw new IllegalStateException("No connected device in My Devices (connect it by hand once). On screen: "
                    + describeScreen());
        }
        String label = driver.findElement(CONNECTED_CARD).getAttribute("content-desc");
        Matcher m = Pattern.compile("^(.+?), ([A-Z0-9]+), Connected(?: via Bluetooth)?,").matcher(label);
        if (!m.find()) {
            throw new IllegalStateException("Could not read name and serial from: " + label);
        }
        return new Device(m.group(1), m.group(2));
    }

    /** Full label of the connected device's card, e.g. "Hjj, M15085271, Connected via Bluetooth, 100%, ● Active". */
    public String connectedCardLabel() {
        connectedDevice();
        return driver.findElement(CONNECTED_CARD).getAttribute("content-desc");
    }

    /** My Devices → connected device → Storage (Manage) → "Device Storage" list of files on the device. */
    public void openDeviceStorage() {
        openMyDevices();
        tap(CONNECTED_CARD);
        tap(AppiumBy.xpath("//android.view.ViewGroup[contains(@content-desc,'Storage')]"));
        if (!appears(text("Device Storage"), 15)) {
            throw new IllegalStateException("Device Storage did not open. On screen: " + describeScreen());
        }
    }

    /** True when Device Storage lists this file (e.g. "2026-10-15 16:09:49.mp3"); waits for the list to load. */
    public boolean deviceStorageHas(String fileName) {
        return appears(AppiumBy.xpath("//android.view.ViewGroup[starts-with(@content-desc,'" + fileName + "')]"), 15);
    }

    public boolean isConnected() {
        return appears(CONNECTED_CARD, 10);
    }

    public void forgetConnectedDevice() {
        Device device = connectedDevice();
        Log.info("Forgetting device " + device.name() + " (" + device.serial() + ")");
        tap(CONNECTED_CARD);
        tap(FORGET_DEVICE);
        tap(FORGET);
        if (!appears(NO_DEVICES, 20)) {
            throw new IllegalStateException("My Devices does not say 'No Devices Found' after Forget. On screen: "
                    + describeScreen());
        }
    }

    public boolean showsNoDevices() {
        return appears(NO_DEVICES, 10);
    }

    /** Add Device → wait for our serial among the discovered devices → Connect → name it → Save. */
    public void addDeviceBySerial(String serial, String name) {
        Log.info("Add Device: looking for serial " + serial + " (other Oneverse devices nearby are ignored)");
        tap(ADD_DEVICE);
        By ours = descEndsWith(", " + serial);
        if (!appears(ours, 60)) {
            throw new IllegalStateException("Device " + serial + " was not discovered within 60 s (is it on and nearby?). "
                    + "On screen: " + describeScreen());
        }
        tap(ours);
        tap(CONNECT);
        // the Connect tap is sometimes lost while the sheet is still opening: tap again if nothing happens
        for (int attempt = 0; attempt < 2 && !appears(NAME_YOUR_DEVICE, 20); attempt++) {
            if (isVisible(CONNECT)) {
                Log.info("Still on the Connect sheet, tapping Connect again");
                tap(CONNECT);
            }
        }
        if (!appears(NAME_YOUR_DEVICE, 30)) {
            throw new IllegalStateException("Connecting to " + serial + " did not finish (no 'Name Your Device'). "
                    + "On screen: " + describeScreen());
        }
        Log.info("Connected; naming the device " + name);
        waitForVisible(NAME_FIELD).sendKeys(name);
        tap(SAVE);
        appears(HOME_TAB, 20);
    }

    /** True when Home shows the device chip "<name>, <battery>%". */
    public boolean homeShowsDevice(String name) {
        return appears(descStartsWith(name + ", "), 20);
    }

    public boolean homeSaysNotConnected() {
        return appears(textMatches(".*not connected.*"), 15);
    }

    private static By descEndsWith(String end) {
        return AppiumBy.androidUIAutomator("new UiSelector().descriptionMatches(\".*" + end + "$\")");
    }

    private static By textMatches(String regex) {
        return AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"(?i)" + regex + "\")");
    }
}
