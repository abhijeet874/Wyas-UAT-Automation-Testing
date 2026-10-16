package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.importfile.ImportFilePage;
import pages.importfilerules.ImportFileRulesPage;
import pages.importfilerules.ImportFileRulesPage.UploadResult;
import pages.recording.RecordingPage;
import utils.Log;

/**
 * Steps for import_file_rules.feature: files Import File must refuse, and the same file picked twice.
 * Every file is made by the test under a unique name; the clean-up hook in ImportFileSteps deletes the recordings
 * and removes the files from the phone.
 */
public class ImportFileRulesSteps {

    private static final int UPLOAD_WAIT_SECONDS = 60;
    private static final int LIST_WAIT_SECONDS = 60;

    private final ImportFileRulesPage page = new ImportFileRulesPage();
    private String fileName;
    private UploadResult result;

    @When("I put a text file with the extension {string} on the phone")
    public void iPutATextFile(String extension) {
        ScenarioData data = ScenarioData.get();
        data.importedName = ImportFileRulesPage.pushTextFile(extension.replace(".", "") + "_not_audio", extension);
        data.filesOnPhone.add(data.importedName);
        data.recordingsToDelete.add(data.importedName); // in case the app adds it anyway
        fileName = data.importedName + extension;
    }

    @When("I put the test audio file {string} on the phone")
    public void iPutTheTestAudio(String resourceFile) {
        ScenarioData data = ScenarioData.get();
        data.importedName = ImportFilePage.pushTestAudio(resourceFile);
        data.filesOnPhone.add(data.importedName);
        data.recordingsToDelete.add(data.importedName);
        fileName = data.importedName + resourceFile.substring(resourceFile.lastIndexOf('.'));
    }

    @When("I open Import File and find that file in Downloads")
    public void iOpenImportFile() {
        page.openPickerAt(fileName);
    }

    @Then("the file picker does not let me pick it")
    public void pickerDoesNotLetMePick() {
        Assert.assertFalse(page.canPick(fileName), fileName + " can be picked in Import File, it should be greyed out");
        page.tapFile(fileName);
        Assert.assertTrue(page.isPickerStillOpen(), "Tapping the greyed-out " + fileName + " closed the file picker");
        Assert.assertEquals(page.waitForUploadResult(5), UploadResult.NOTHING, "An upload started for " + fileName);
        page.closePicker();
    }

    @When("I pick it")
    public void iPickIt() {
        Assert.assertTrue(page.canPick(fileName), fileName + " is greyed out in the file picker");
        page.tapFile(fileName);
        result = page.waitForUploadResult(UPLOAD_WAIT_SECONDS);
        Log.info("Upload result for " + fileName + ": " + result);
    }

    @When("I import that same file {int} times")
    public void iImportTheSameFile(int times) {
        for (int i = 1; i <= times; i++) {
            Log.info("Import " + i + " of " + times + ": " + fileName);
            page.openPickerAt(fileName);
            iPickIt();
            Assert.assertEquals(result, UploadResult.COMPLETE, "Import " + i + " of the same file did not complete");
        }
    }

    @Then("the app says the upload failed")
    public void theAppSaysUploadFailed() {
        Assert.assertEquals(result, UploadResult.FAILED, "Expected 'Upload failed' for the fake audio file " + fileName);
    }

    @Then("no recording named after the file is added, even after a relaunch")
    public void noRecordingAdded() {
        page.relaunchApp();
        String name = ScenarioData.get().importedName;
        new RecordingPage().pullToRefresh();
        Assert.assertEquals(page.cardsNamed(name), 0, "A recording named " + name + " was added from a non-audio file");
    }

    @Then("All Recordings has {int} separate recordings with that file name after a relaunch")
    public void separateRecordings(int expected) {
        String name = ScenarioData.get().importedName;
        RecordingPage home = new RecordingPage();
        page.relaunchApp();
        long end = System.currentTimeMillis() + LIST_WAIT_SECONDS * 1000L;
        int found = page.cardsNamed(name);
        while (found < expected && System.currentTimeMillis() < end) {
            home.pullToRefresh();
            found = page.cardsNamed(name);
        }
        Assert.assertEquals(found, expected, "Recordings named " + name + " after importing it " + expected + " times");
    }
}
