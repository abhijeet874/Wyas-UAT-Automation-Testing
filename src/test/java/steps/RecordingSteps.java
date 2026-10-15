package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.recording.RecordingPage;
import utils.Log;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Steps for recording.feature: record with the phone microphone, find the new card, delete it.
 * Counts are read before and compared after (no fixed numbers). Every recording a scenario creates is deleted
 * at the end, even if the scenario fails.
 */
public class RecordingSteps {

    private static final int IMPORT_WAIT_SECONDS = 120;

    private RecordingPage page;
    private io.cucumber.java.Scenario scenario;

    @io.cucumber.java.Before("@recording")
    public void remember(io.cucumber.java.Scenario scenario) {
        this.scenario = scenario;
    }
    private Set<String> recordingsBefore;
    private int pendingGenerationBefore;
    private String newRecording;
    private final List<String> toCleanUp = new ArrayList<>();
    private int timerAtPause;

    private RecordingPage page() {
        if (page == null) {
            page = new RecordingPage();
        }
        return page;
    }

    @When("I record {int} seconds of audio with the phone microphone")
    public void iRecordWithThePhoneMic(int seconds) {
        iStartANewRecording();
        page().keepRecording(seconds);
        iStopTheRecording();
    }

    @When("I start a new recording with the phone microphone")
    public void iStartANewRecording() {
        recordingsBefore = page().recordingLabels();
        pendingGenerationBefore = page().pendingGenerationCount();
        Log.info("Before: " + recordingsBefore.size() + " recordings on screen, Pending Generation "
                + pendingGenerationBefore);
        page().openNewRecording();
    }

    @When("I keep recording for {int} seconds")
    public void iKeepRecording(int seconds) {
        page().keepRecording(seconds);
    }

    @When("I pause the recording for {int} seconds")
    public void iPauseTheRecording(int seconds) {
        page().tapPauseOrResume();
        timerAtPause = page().timerSeconds();
        page().keepRecording(seconds);
    }

    @Then("the timer did not move while paused")
    public void theTimerDidNotMoveWhilePaused() {
        int now = page().timerSeconds();
        Assert.assertTrue(now <= timerAtPause + 1,
                "Timer kept running while paused: " + timerAtPause + " s at pause, " + now + " s after");
    }

    @When("I resume the recording for {int} seconds")
    public void iResumeTheRecording(int seconds) {
        int before = page().timerSeconds();
        page().tapPauseOrResume();
        page().keepRecording(seconds);
        Assert.assertTrue(page().timerSeconds() > before, "Timer did not move after resuming");
    }

    @When("I stop the recording")
    public void iStopTheRecording() {
        page().stopAndWaitForImport();
        newRecording = page().waitForNewRecording(recordingsBefore, IMPORT_WAIT_SECONDS);
        toCleanUp.add(newRecording);
        if (page().listRefreshProblem != null && scenario != null) {
            scenario.log(page().listRefreshProblem);
        }
    }

    @Then("the new recording appears at the top of All Recordings")
    public void theNewRecordingAppears() {
        Assert.assertNotNull(newRecording, "No new recording was found");
        Assert.assertEquals(page().recordingLabels().iterator().next(), newRecording,
                "The new recording is not the first card in All Recordings");
    }

    @Then("Pending Generation has gone up by {int}")
    public void pendingGenerationWentUp(int by) {
        Assert.assertEquals(page().pendingGenerationCount(), pendingGenerationBefore + by,
                "Pending Generation count (before: " + pendingGenerationBefore + ")");
    }

    @Then("Pending Generation is back to what it was")
    public void pendingGenerationIsBack() {
        page().relaunchApp();
        Assert.assertEquals(page().pendingGenerationCount(), pendingGenerationBefore,
                "Pending Generation count should be back to " + pendingGenerationBefore);
    }

    @When("I delete the new recording")
    public void iDeleteTheNewRecording() {
        page().startDelete(newRecording);
        page().confirmDelete();
    }

    @When("I start deleting the new recording but cancel")
    public void iStartDeletingButCancel() {
        page().startDelete(newRecording);
        page().cancelDelete();
    }

    @Then("the new recording is no longer in All Recordings")
    public void theNewRecordingIsGone() {
        page().relaunchApp();
        Assert.assertTrue(page().waitUntilGone(newRecording, 20), "Recording still listed: " + newRecording);
        toCleanUp.remove(newRecording);
    }

    @Then("the new recording is still in All Recordings")
    public void theNewRecordingIsStillThere() {
        page().relaunchApp();
        Assert.assertTrue(page().isRecordingListed(newRecording), "Recording disappeared: " + newRecording);
    }

    /** Deletes every recording this scenario made. Runs before Hooks.stopApp (higher order first). */
    @After(value = "@recording", order = 20000)
    public void deleteRecordingsLeftBehind() {
        if (toCleanUp.isEmpty() || !DriverManager.isStarted()) {
            return;
        }
        try {
            String app = utils.Config.get("appPackage");
            DriverManager.getDriver().terminateApp(app);
            DriverManager.getDriver().activateApp(app);
            for (String label : toCleanUp) {
                new RecordingPage().deleteIfListed(label);
            }
        } catch (RuntimeException e) {
            Log.info("Clean-up could not delete " + toCleanUp + ": " + e.getMessage());
        }
    }
}
