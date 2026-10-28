package steps;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import org.testng.SkipException;
import pages.device.DevicePage;
import pages.devicestorage.DeviceStoragePage;
import pages.recording.RecordingPage;
import pages.recordingdetails.RecordingDetailsPage;
import utils.Log;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Steps for device_storage.feature. Works with whatever device is connected to the account (name and serial are
 * read at run time); without a connected device the scenarios are skipped. Only files the test itself recorded are
 * deleted from the device. Test recordings are removed by DeviceRecordingCleanup (cloud and device).
 */
public class DeviceStorageSteps {

    private final DeviceStoragePage page = new DeviceStoragePage();
    private DevicePage.Device device;
    private String deviceFile;

    @Given("a recording device is connected, otherwise the scenario is skipped")
    public void aDeviceIsConnected() {
        DevicePage devices = new DevicePage();
        devices.openMyDevices();
        if (!devices.isConnected()) {
            throw new SkipException("No recording device is connected to this account; connect one by hand to run this");
        }
        device = devices.connectedDevice();
        Log.info("Connected device: " + device.name() + " (" + device.serial() + ")");
        devices.relaunchApp();
    }

    @Then("the device details show the same serial number as the My Devices card")
    public void detailsShowSerial() {
        page.openConnectedDeviceDetails();
        String serial = page.serialOnDetails();
        Log.info("Serial Number on the details screen: " + serial);
        Assert.assertTrue(serial.matches("[A-Z0-9]{6,}"), "Serial Number does not look like a serial: '" + serial + "'");
        Assert.assertEquals(serial, device.serial(), "Serial on the details screen vs the My Devices card");
    }

    @When("I open Device Storage")
    public void iOpenDeviceStorage() {
        page.relaunchApp();
        page.openConnectedDeviceDetails();
        page.openStorageFromDetails();
    }

    @Then("it lists the device's recordings by date and time, newest first, with the test recording's file on top")
    public void listsFilesNewestFirst() {
        Assert.assertTrue(page.lists(deviceFile), "Device Storage does not list the test recording's file " + deviceFile);
        List<String> files = page.visibleFiles();
        Log.info("Device Storage shows " + files.size() + " file(s) on screen, top: " + files.get(0));
        List<String> sorted = new ArrayList<>(files);
        sorted.sort(Comparator.reverseOrder());
        Assert.assertEquals(files, sorted, "Device Storage is not sorted newest first");
        Assert.assertTrue(files.get(0).startsWith(deviceFile), "The newest file (the test recording " + deviceFile + "…) is not at the top: " + files.get(0));
    }

    @When("I note the test recording's file name on the device")
    public void iNoteTheFileName() {
        ScenarioData data = ScenarioData.get();
        RecordingDetailsPage details = new RecordingDetailsPage();
        details.open(data.importedLabelEnd);
        deviceFile = details.originalName() + "."; // ".m4a" since app 1.0.8 (".mp3" before): matched by its start
        Log.info("The test recording's file on the device should be " + deviceFile);
    }

    @Then("Device Storage lists the test recording's file")
    public void storageListsThatFile() {
        iOpenDeviceStorage();
        Assert.assertTrue(page.lists(deviceFile), "Device Storage does not list the app recording " + deviceFile
                + ". Top files: " + page.visibleFiles());
    }

    @When("I delete that file in Device Storage")
    public void iDeleteThatFile() {
        page.deleteFile(deviceFile);
        ScenarioData.get().deviceFileGone = true;
    }

    @Then("after a relaunch Device Storage no longer lists the test recording's file")
    public void storageNoLongerLists() {
        iOpenDeviceStorage();
        Assert.assertFalse(page.lists(deviceFile), "Device Storage still lists " + deviceFile + " after deleting it");
    }

    @Then("the recording is still in All Recordings")
    public void recordingStillListed() {
        RecordingPage home = new RecordingPage();
        home.relaunchApp();
        String end = ScenarioData.get().importedLabelEnd;
        boolean listed = home.recordingLabels().stream().anyMatch(l -> l.contains(end));
        if (!listed) {
            home.pullToRefresh();
            listed = home.recordingLabels().stream().anyMatch(l -> l.contains(end));
        }
        Assert.assertTrue(listed, "Deleting the file from the device also removed the recording from the app");
    }
}
