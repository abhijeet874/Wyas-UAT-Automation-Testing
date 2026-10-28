package pages.deviceconnection;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import pages.BasePage;
import pages.device.DevicePage;
import utils.Log;

/**
 * Disconnect / reconnect and Hide Device, on the connected device's details screen (explored 2026-10-16):
 * - `Disconnect Device` → toast "Device disconnected"; details show "Not Connected" and the button becomes
 *   `Connect Device`; My Devices card "<name>, <serial>, Not Connected" with `Connect`; Home shows the name without
 *   battery, a `Connect` button and the banner "Device not connected". `Connect Device` (or Home's `Connect`)
 *   reconnects in a few seconds, no button on the device needed.
 * - Relaunching the app reconnects a disconnected device by itself, so the disconnected state is checked without
 *   a relaunch.
 * - `Hide Device` is an android.widget.Switch (its `checked` is reliable). It changes nothing visible in the app
 *   (it is meant to hide the device from other phones); it stays as set after a relaunch.
 */
public class DeviceConnectionPage extends BasePage {

    private static final By HOME_TAB = desc("Home");
    private static final By CONNECTED_CARD = AppiumBy.xpath(
            "//android.view.ViewGroup[contains(@content-desc,'Connected via Bluetooth') or contains(@content-desc,', Connected,')]");
    // ("<name>, <serial>, Connected, <battery>%, ● Active" since app 1.0.8; "…, Connected via Bluetooth, …" before)
    private static final By DEVICE_INFORMATION = text("Device Information");
    private static final By DISCONNECT_DEVICE = desc("Disconnect Device");
    private static final By CONNECT_DEVICE = desc("Connect Device");
    private static final By NOT_CONNECTED = text("Not Connected");
    private static final By CONNECTED_VIA_BT = AppiumBy.xpath("//android.widget.TextView[@text='Connected via Bluetooth' or @text='Connected']");
    private static final By HIDE_SWITCH = className("android.widget.Switch");

    /** My Devices → the connected device's details. */
    public void openConnectedDeviceDetails() {
        new DevicePage().openMyDevices();
        tap(CONNECTED_CARD);
        if (!appears(DEVICE_INFORMATION, 15)) {
            throw new IllegalStateException("Device details did not open. On screen: " + describeScreen());
        }
    }

    public void disconnect() {
        Log.info("Device details: Disconnect Device");
        tap(DISCONNECT_DEVICE);
        if (!appears(CONNECT_DEVICE, 20)) {
            throw new IllegalStateException("The device did not disconnect (no 'Connect Device'). On screen: "
                    + describeScreen());
        }
    }

    public boolean detailsShowNotConnected() {
        return appears(NOT_CONNECTED, 10) && isVisible(CONNECT_DEVICE) && !isVisible(CONNECTED_VIA_BT);
    }

    public void connectFromDetails() {
        Log.info("Device details: Connect Device");
        tap(CONNECT_DEVICE);
    }

    /** Waits until the details screen says "Connected via Bluetooth" with a `Disconnect Device` button. */
    public boolean detailsShowConnected(int seconds) {
        return appears(CONNECTED_VIA_BT, seconds) && appears(DISCONNECT_DEVICE, 5);
    }

    /** Back from the details screen to My Devices. */
    public void backToMyDevices() {
        driver.navigate().back();
        appears(desc("Add Device"), 10);
    }

    /** My Devices card label for this serial, e.g. "Hjj, M15085271, Not Connected". */
    public String myDevicesCard(String serial) {
        By card = AppiumBy.xpath("//android.view.ViewGroup[contains(@content-desc,', " + serial + ", ')]");
        return waitForVisible(card).getAttribute("content-desc");
    }

    /** My Devices: opens the details of the device with this serial (connected or not). */
    public void tapMyDevicesCard(String serial) {
        tap(AppiumBy.xpath("//android.view.ViewGroup[contains(@content-desc,', " + serial + ", ')]"));
        if (!appears(DEVICE_INFORMATION, 15)) {
            throw new IllegalStateException("Device details did not open. On screen: " + describeScreen());
        }
    }

    /** Back (without relaunching, which would reconnect the device) until Home is shown. */
    public void backToHome() {
        for (int i = 0; i < 4 && !isVisible(HOME_TAB); i++) {
            driver.navigate().back();
            appears(HOME_TAB, 3);
        }
        if (!isVisible(HOME_TAB)) {
            throw new IllegalStateException("Could not get back to Home. On screen: " + describeScreen());
        }
    }

    /** Home chip shows the device with its battery: "<name>, <n>%". */
    public boolean homeShowsConnected(String name, int seconds) {
        // "<name>, Connected" (app 1.0.8) or "<name>, <battery>%" (before)
        return appears(AppiumBy.xpath("//*[@content-desc='" + name + ", Connected' or (starts-with(@content-desc,'" + name
                + ", ') and substring(@content-desc, string-length(@content-desc)) = '%')]"), seconds);
    }

    /** Home shows the device's name without a battery level, and a `Connect` button. */
    public boolean homeShowsDisconnected(String name) {
        // "<name>, Not connected" + "Connect your Oneverse" (app 1.0.8) or "<name>" + "Connect" (before)
        return appears(AppiumBy.xpath("//*[@content-desc='" + name + ", Not connected' or @content-desc='Connect your Oneverse' "
                + "or @content-desc='Connect']"), 10)
                && (isVisible(desc(name + ", Not connected")) || isVisible(desc(name)));
    }

    public boolean isHideDeviceOn() {
        return Boolean.parseBoolean(waitForVisible(HIDE_SWITCH).getAttribute("checked"));
    }

    public void setHideDevice(boolean on) {
        for (int attempt = 0; attempt < 3 && isHideDeviceOn() != on; attempt++) {
            Log.info("Hide Device: turning it " + (on ? "ON" : "OFF"));
            tap(HIDE_SWITCH);
            pause(1500);
        }
        if (isHideDeviceOn() != on) {
            throw new IllegalStateException("Hide Device did not turn " + (on ? "ON" : "OFF"));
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
