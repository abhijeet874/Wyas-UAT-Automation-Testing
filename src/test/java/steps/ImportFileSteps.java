package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.importfile.ImportFilePage;
import pages.recording.RecordingPage;
import utils.Config;
import utils.Log;

import java.util.Set;

/**
 * Steps for import_file.feature (and the import step the summary module starts with).
 * Test audio comes from src/test/resources/audio/, copied to the phone under a unique name each run.
 * Clean-up deletes the imported recordings and removes the copied files, for @import-file and @summary.
 */
public class ImportFileSteps {

    private static final int APPEAR_WAIT_SECONDS = 120;

    @Before(order = 1)
    public void resetScenarioData() {
        ScenarioData.reset();
    }

    @When("I import the test audio file {string} with Import File")
    @Given("I have imported the test audio file {string}")
    public void iImportTheTestAudioFile(String resourceFile) {
        ScenarioData data = ScenarioData.get();
        RecordingPage home = new RecordingPage();
        Set<String> before = home.recordingLabels();
        data.pendingGenerationBefore = home.pendingGenerationCount();

        data.importedName = ImportFilePage.pushTestAudio(resourceFile);
        data.filesOnPhone.add(data.importedName);
        new ImportFilePage().importFile(data.importedName);
        data.recordingsToDelete.add(data.importedName);

        data.importedLabel = home.waitForNewRecording(before, APPEAR_WAIT_SECONDS);
        java.util.regex.Matcher end = java.util.regex.Pattern.compile("(, [0-9:]+ (?:sec|min), [^,]+)").matcher(data.importedLabel);
        if (end.find()) {
            data.importedLabelEnd = end.group(1);
            data.recordingsToDelete.add(data.importedLabelEnd);
        }
    }

    @Then("the imported file appears at the top of All Recordings under its file name")
    public void theImportedFileAppears() {
        ScenarioData data = ScenarioData.get();
        Assert.assertTrue(data.importedLabel.startsWith(data.importedName + ", "),
                "Card label should start with the file name '" + data.importedName + "', but is: " + data.importedLabel);
        Assert.assertEquals(new RecordingPage().recordingLabels().iterator().next(), data.importedLabel,
                "The imported file is not the first card in All Recordings");
    }

    @Then("its length on the card is about {int} seconds")
    public void itsLengthIsAbout(int seconds) {
        String label = ScenarioData.get().importedLabel;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(", (\\d+) sec,").matcher(label);
        Assert.assertTrue(m.find(), "No length in seconds on the card: " + label);
        int shown = Integer.parseInt(m.group(1));
        Assert.assertTrue(Math.abs(shown - seconds) <= 2, "Card shows " + shown + " s, the file is about " + seconds + " s");
    }

    @Then("Pending Generation has gone up by {int} after the import")
    public void pendingGenerationWentUpAfterImport(int by) {
        ScenarioData data = ScenarioData.get();
        Assert.assertEquals(new RecordingPage().pendingGenerationCount(), data.pendingGenerationBefore + by,
                "Pending Generation count (before the import: " + data.pendingGenerationBefore + ")");
    }

    /** Deletes what the scenario imported and removes the copied files. Runs before Hooks.stopApp. */
    @After(value = "@import-file or @summary or @folders or @auto-summary or @home-filter or @pending-generation "
            + "or @recording-details or @recording-share or @recording-player or @recording-notes or @recording-long "
            + "or @import-file-rules or @folder-moves or @summary-custom or @speaker-diarization or @ask-one-recording "
            + "or @search-recordings or @search-filters", order = 20000)
    public void cleanUpImports() {
        ScenarioData data = ScenarioData.get();
        if (!DriverManager.isStarted() || (data.recordingsToDelete.isEmpty() && data.filesOnPhone.isEmpty())) {
            return;
        }
        try {
            String app = Config.get("appPackage");
            DriverManager.getDriver().terminateApp(app);
            DriverManager.getDriver().activateApp(app);
            RecordingPage home = new RecordingPage();
            for (String labelStart : data.recordingsToDelete) {
                home.deleteAllStartingWith(labelStart);
            }
        } catch (RuntimeException e) {
            Log.info("Clean-up could not delete " + data.recordingsToDelete + ": " + e.getMessage());
        }
        for (String file : data.filesOnPhone) {
            ImportFilePage.removeTestAudio(file);
        }
    }
}
