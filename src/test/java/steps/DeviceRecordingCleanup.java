package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import pages.device.DevicePage;
import pages.recording.RecordingPage;
import pages.recordingdetails.RecordingDetailsPage;
import utils.Log;

/**
 * Clean-up for the batch-3 modules that make recordings with the app (through the connected device): each test
 * recording is deleted from the cloud AND, when the device is connected and still has the file, from the device
 * ("Delete from Oneverse Device"). Older modules keep their own clean-up (cloud only) on purpose.
 * Only recordings the scenario made are touched (tracked by their label end ", <len>, <time>").
 */
public class DeviceRecordingCleanup {

    @After(value = "@device-storage", order = 20000)
    public void deleteTestRecordingsEverywhere() {
        ScenarioData data = ScenarioData.get();
        if (!DriverManager.isStarted() || data.recordingsToDelete.isEmpty()) {
            return;
        }
        boolean deviceConnected = false;
        try {
            DevicePage devices = new DevicePage();
            devices.relaunchApp();
            devices.openMyDevices();
            deviceConnected = devices.isConnected();
        } catch (RuntimeException e) {
            Log.info("Clean-up: could not check the device: " + e.getMessage());
        }
        for (String labelPart : data.recordingsToDelete) {
            if (labelPart == null || labelPart.replace(",", "").trim().length() < 8) {
                continue; // too short to be sure it is ours
            }
            try {
                RecordingPage home = new RecordingPage();
                home.relaunchApp();
                if (home.recordingLabels().stream().noneMatch(l -> l.contains(labelPart))) {
                    home.pullToRefresh();
                    if (home.recordingLabels().stream().noneMatch(l -> l.contains(labelPart))) {
                        Log.info("Clean-up: recording " + labelPart + " is not listed (already deleted)");
                        continue;
                    }
                }
                boolean alsoDevice = deviceConnected && !data.deviceFileGone;
                Log.info("Clean-up: deleting recording " + labelPart + (alsoDevice ? " from the cloud and the device" : " from the cloud"));
                RecordingDetailsPage details = new RecordingDetailsPage();
                details.open(labelPart);
                try {
                    details.deleteFromMenu(alsoDevice);
                } catch (IllegalStateException e) {
                    Log.info("Clean-up: device delete not possible (" + e.getMessage() + "), deleting from the cloud only");
                    details.relaunchApp();
                    details.open(labelPart);
                    details.deleteFromMenu(false);
                }
            } catch (RuntimeException e) {
                Log.info("Clean-up could not delete " + labelPart + ": " + e.getMessage());
            }
        }
    }
}
