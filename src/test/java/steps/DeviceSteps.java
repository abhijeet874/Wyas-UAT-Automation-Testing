package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.device.DevicePage;
import utils.Log;

/**
 * Steps for device.feature (one scenario on purpose: forgetting and re-pairing is slow and touches Bluetooth).
 * The device's name and serial are read at the start, nothing is fixed. If the scenario fails half-way,
 * clean-up tries to pair the same device again so other modules still have it.
 */
public class DeviceSteps {

    private DevicePage.Device device;
    private boolean forgotten;
    private boolean reconnected;

    @Given("the recording device is connected")
    public void theDeviceIsConnected() {
        DevicePage page = new DevicePage();
        page.openMyDevices();
        device = page.connectedDevice();
        Log.info("Connected device: " + device.name() + " (" + device.serial() + ")");
    }

    @When("I forget the device in My Devices")
    public void iForgetTheDevice() {
        new DevicePage().forgetConnectedDevice();
        forgotten = true;
    }

    @Then("My Devices shows no devices and Home says it is not connected")
    public void noDevices() {
        DevicePage page = new DevicePage();
        page.relaunchApp();
        Assert.assertTrue(page.homeSaysNotConnected(), "Home does not say the device is not connected");
        page.openMyDevices();
        Assert.assertTrue(page.showsNoDevices(), "My Devices still lists a device after Forget");
    }

    @When("I add the same device again by its serial number and give it back its name")
    public void iAddTheDeviceAgain() {
        new DevicePage().addDeviceBySerial(device.serial(), device.name());
        reconnected = true;
    }

    @Then("Home shows the device connected under its name")
    public void homeShowsTheDevice() {
        DevicePage page = new DevicePage();
        page.relaunchApp();
        Assert.assertTrue(page.homeShowsDevice(device.name()), "Home does not show the device " + device.name());
        page.openMyDevices();
        DevicePage.Device now = page.connectedDevice();
        Assert.assertEquals(now.serial(), device.serial(), "A different device got connected");
        Assert.assertEquals(now.name(), device.name(), "The device name was not restored");
    }

    /** If the device was forgotten but not paired again, pair it now so the phone is left as it was. */
    @After(value = "@device", order = 40000)
    public void reconnectIfNeeded() {
        if (!forgotten || reconnected || device == null || !DriverManager.isStarted()) {
            return;
        }
        try {
            Log.info("Clean-up: the device was forgotten but not paired again, pairing " + device.serial());
            DevicePage page = new DevicePage();
            page.relaunchApp();
            page.openMyDevices();
            if (!page.isConnected()) {
                page.addDeviceBySerial(device.serial(), device.name());
            }
        } catch (RuntimeException e) {
            Log.info("WARNING: could not pair the device " + device.serial()
                    + " again; connect it by hand in My Devices → Add Device. " + e.getMessage());
        }
    }
}
