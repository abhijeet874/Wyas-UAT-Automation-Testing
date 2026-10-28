package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import org.testng.SkipException;
import pages.device.DevicePage;
import pages.deviceconnection.DeviceConnectionPage;
import utils.Log;

/**
 * Steps for device_connection.feature. Works with whatever device is connected to the account (name and serial are
 * read at run time); without one the scenarios are skipped. The device is never forgotten. Clean-up always makes
 * sure the device is connected again and Hide Device is back to what it was before the scenario.
 */
public class DeviceConnectionSteps {

    private static final int CONNECT_WAIT_SECONDS = 30;

    private final DeviceConnectionPage page = new DeviceConnectionPage();
    private DevicePage.Device device;
    private Boolean hideDeviceBefore;
    private boolean disconnected;

    @Given("the account's recording device is connected, otherwise the scenario is skipped")
    public void deviceIsConnected() {
        DevicePage devices = new DevicePage();
        devices.openMyDevices();
        if (!devices.isConnected()) {
            throw new SkipException("No recording device is connected to this account; connect one by hand to run this");
        }
        device = devices.connectedDevice();
        Log.info("Connected device: " + device.name() + " (" + device.serial() + ")");
        devices.relaunchApp();
    }

    @When("I disconnect it from the device details")
    public void iDisconnect() {
        page.openConnectedDeviceDetails();
        disconnected = true;
        page.disconnect();
    }

    @Then("the device details say Not Connected with a Connect Device button")
    public void detailsSayNotConnected() {
        Assert.assertTrue(page.detailsShowNotConnected(), "Details do not show 'Not Connected' + 'Connect Device'. "
                + "On screen: " + page.describeScreen());
    }

    @Then("My Devices lists it as Not Connected")
    public void myDevicesSaysNotConnected() {
        page.backToMyDevices();
        String card = page.myDevicesCard(device.serial());
        Assert.assertTrue(card.contains("Not Connected"), "My Devices card after disconnecting: " + card);
        Assert.assertFalse(card.contains("Connected via Bluetooth") || card.contains(", Connected,"), "My Devices still says connected: " + card);
    }

    @Then("Home shows the device without its battery and a Connect button")
    public void homeShowsDisconnected() {
        page.backToHome();
        Assert.assertTrue(page.homeShowsDisconnected(device.name()),
                "Home does not show '" + device.name() + "' with a Connect button. On screen: " + page.describeScreen());
        Assert.assertFalse(page.homeShowsConnected(device.name(), 2), "Home still shows the battery of " + device.name());
    }

    @When("I connect it again from the device details")
    public void iConnectAgain() {
        new DevicePage().openMyDevices();
        page.myDevicesCard(device.serial());
        page.tapMyDevicesCard(device.serial());
        page.connectFromDetails();
    }

    @Then("the device details say Connected via Bluetooth")
    public void detailsSayConnected() {
        Assert.assertTrue(page.detailsShowConnected(CONNECT_WAIT_SECONDS),
                "The device did not reconnect within " + CONNECT_WAIT_SECONDS + " s. On screen: " + page.describeScreen());
        disconnected = false;
    }

    @Then("after a relaunch Home shows the device with its battery")
    public void homeShowsConnectedAfterRelaunch() {
        page.relaunchApp();
        Assert.assertTrue(page.homeShowsConnected(device.name(), CONNECT_WAIT_SECONDS),
                "Home does not show '" + device.name() + ", <battery>%' after reconnecting. On screen: " + page.describeScreen());
    }

    // ---- Hide Device ----

    @When("I turn Hide Device {word}")
    public void iTurnHideDevice(String state) {
        page.relaunchApp(); // start from Home, whatever the previous step left open
        page.openConnectedDeviceDetails();
        if (hideDeviceBefore == null) {
            hideDeviceBefore = page.isHideDeviceOn();
            Log.info("Hide Device was " + (hideDeviceBefore ? "ON" : "OFF") + " before this scenario");
        }
        page.setHideDevice(state.equalsIgnoreCase("on"));
    }

    @Then("after a relaunch Hide Device is still {word} and the device is still connected")
    public void hideDeviceStill(String state) {
        page.relaunchApp();
        page.openConnectedDeviceDetails(); // fails if the device is no longer connected
        Assert.assertEquals(page.isHideDeviceOn(), state.equalsIgnoreCase("on"), "Hide Device after a relaunch");
        Assert.assertTrue(page.detailsShowConnected(5), "The device is not connected with Hide Device " + state);
    }

    /** Leaves the device connected and Hide Device as it was. Runs before Hooks.stopApp. */
    @After(value = "@device-connection", order = 40000)
    public void restoreDevice() {
        if (device == null || !DriverManager.isStarted()) {
            return;
        }
        try {
            page.relaunchApp(); // a relaunch reconnects a disconnected device by itself
            DevicePage devices = new DevicePage();
            devices.openMyDevices();
            if (!devices.isConnected()) {
                Log.info("Clean-up: device " + device.name() + " is not connected, connecting it again");
                page.tapMyDevicesCard(device.serial());
                page.connectFromDetails();
                page.detailsShowConnected(CONNECT_WAIT_SECONDS);
                devices.relaunchApp();
                devices.openMyDevices();
            }
            if (!devices.isConnected()) {
                Log.info("WARNING: clean-up could not reconnect " + device.name() + " (" + device.serial()
                        + "); connect it by hand before running other device tests");
                return;
            }
            if (hideDeviceBefore != null) {
                page.relaunchApp();
                page.openConnectedDeviceDetails();
                page.setHideDevice(hideDeviceBefore);
                Log.info("Hide Device restored to " + (hideDeviceBefore ? "ON" : "OFF"));
            }
        } catch (RuntimeException e) {
            Log.info("WARNING: clean-up of the device failed: " + e.getMessage()
                    + (disconnected ? " (the device may still be disconnected)" : ""));
        }
    }
}
