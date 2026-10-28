package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.device.DevicePage;
import pages.recording.RecordingPage;
import pages.recordingdetails.RecordingDetailsPage;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Steps for recording_details.feature, on a short test recording made by the scenario (deleted at the end). */
public class RecordingDetailsSteps {

    private final RecordingDetailsPage page = new RecordingDetailsPage();
    private String newName;
    private String deviceFile;

    @When("I open the test recording")
    public void iOpenTheTestRecording() {
        page.relaunchApp();
        page.open(ScenarioData.get().importedLabelEnd);
    }

    @Then("it shows today's date, its length and its source")
    public void showsDateLengthSource() {
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yy", Locale.ENGLISH));
        Assert.assertTrue(page.meta().startsWith(today), "Date line '" + page.meta() + "' should start with " + today);
        int card = utils.RecordingLabel.seconds(ScenarioData.get().importedLabel);
        Assert.assertTrue(card >= 0, "No length on the card: " + ScenarioData.get().importedLabel);
        Assert.assertTrue(Math.abs(page.lengthSeconds() - card) <= 1,
                "Length on the screen (" + page.lengthSeconds() + " s) vs card (" + card + " s)");
        Assert.assertTrue(page.source().equals("Note") || page.source().equals("Call"), "Source: " + page.source());
    }

    @Then("on the Transcript tab the ⋮ menu shows {string}")
    public void menuShows(String items) {
        // The menu depends on the open tab (Summary tab: Regenerate / Edit Summary / Share Summary when a summary
        // exists; Notes tab: Share Notes); Share Transcript is on Files → Transcript
        page.openTranscriptTab();
        page.openMenu();
        for (String item : items.split(",")) {
            Assert.assertTrue(page.menuHas(item.trim()), "⋮ menu is missing " + item.trim());
        }
        page.closeMenu();
    }

    @Then("Files shows {string} before any summary")
    public void filesShowsNoTranscript(String message) {
        Assert.assertTrue(page.filesSaysNoTranscriptYet(), "Files → Transcript does not say '" + message + "'");
    }

    @When("I rename it to {string}")
    public void iRenameIt(String base) {
        newName = base + " " + LocalTime.now().format(DateTimeFormatter.ofPattern("HHmmss"));
        page.rename(newName);
    }

    @Then("the new name shows on the recording and, after a relaunch, on Home")
    public void newNameShows() {
        Assert.assertEquals(page.title(), newName, "Title after rename");
        RecordingPage home = new RecordingPage();
        home.relaunchApp();
        Assert.assertTrue(home.recordingLabels().stream().anyMatch(l -> l.startsWith(newName + ", ")),
                "Home does not list the recording under its new name " + newName);
    }

    @When("I delete it from the ⋮ menu")
    public void iDeleteFromMenu() {
        page.deleteFromMenu(false);
    }

    @Then("after a relaunch it is no longer in All Recordings")
    public void goneAfterRelaunch() {
        RecordingPage home = new RecordingPage();
        home.relaunchApp();
        String end = ScenarioData.get().importedLabelEnd;
        Assert.assertTrue(home.recordingLabels().stream().noneMatch(l -> l.contains(end)), "Recording still listed");
        ScenarioData.get().recordingsToDelete.remove(end);
    }

    @When("I note the recording's file name on the device")
    public void iNoteTheDeviceFile() {
        deviceFile = page.originalName() + "."; // ".m4a" since app 1.0.8 (".mp3" before): matched by its start
    }

    @Then("Device Storage lists that file")
    public void deviceStorageListsIt() {
        DevicePage devices = new DevicePage();
        devices.relaunchApp();
        devices.openDeviceStorage();
        Assert.assertTrue(devices.deviceStorageHas(deviceFile), "Device Storage does not list " + deviceFile);
        iOpenTheTestRecording();
    }

    @When("I delete it from the ⋮ menu with Delete from Oneverse Device ticked")
    public void iDeleteAlsoFromDevice() {
        page.deleteFromMenu(true);
    }

    @Then("Device Storage no longer lists that file")
    public void deviceStorageNoLongerListsIt() {
        DevicePage devices = new DevicePage();
        devices.relaunchApp();
        devices.openDeviceStorage();
        Assert.assertFalse(devices.deviceStorageHas(deviceFile), "Device Storage still lists " + deviceFile);
    }
}
