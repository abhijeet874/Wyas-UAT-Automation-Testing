package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.recordingdetails.RecordingDetailsPage;
import pages.recordingplayer.RecordingPlayerPage;
import utils.Log;

/** Steps for recording_player.feature, on the imported 29 s test audio. */
public class RecordingPlayerSteps {

    private final RecordingPlayerPage player = new RecordingPlayerPage();
    private int before;

    @When("I open its player in Files")
    public void iOpenThePlayer() {
        RecordingDetailsPage details = new RecordingDetailsPage();
        details.relaunchApp();
        details.open(ScenarioData.get().importedLabelEnd);
        player.openFilesTab();
    }

    @When("I tap play and wait {int} seconds")
    public void iTapPlayAndWait(int s) {
        before = player.currentSeconds();
        player.tapPlayPause();
        player.waitSeconds(s);
    }

    @Then("the current time has moved forward")
    public void timeMovedForward() {
        int now = player.currentSeconds();
        Log.info("Player time " + before + " s → " + now + " s");
        Assert.assertTrue(now > before, "The player time did not move while playing (" + before + " → " + now + ")");
    }

    @When("I tap pause")
    public void iTapPause() {
        player.tapPlayPause();
        player.waitSeconds(1);
        before = player.currentSeconds();
    }

    @Then("the current time stays the same for {int} seconds")
    public void timeStays(int s) {
        player.waitSeconds(s);
        Assert.assertEquals(player.currentSeconds(), before, "The player time moved while paused");
    }

    @When("I tap forward 15 seconds")
    public void iTapForward() {
        before = player.currentSeconds();
        player.tapForward15();
        player.waitSeconds(1);
    }

    @Then("the current time jumps about 15 seconds ahead")
    public void jumped15() {
        int now = player.currentSeconds();
        int expected = Math.min(before + 15, player.lengthSeconds());
        Assert.assertTrue(Math.abs(now - expected) <= 2, "After +15 s: " + before + " → " + now + " (expected ~" + expected + ")");
    }

    @When("I tap the waveform at {int}%")
    public void iTapWaveform(int percent) {
        player.tapWaveformAt(percent / 100.0);
        player.waitSeconds(1);
    }

    @Then("the current time is about {int}% of the length")
    public void timeIsAboutPercent(int percent) {
        int expected = player.lengthSeconds() * percent / 100;
        int now = player.currentSeconds();
        Assert.assertTrue(Math.abs(now - expected) <= 3, "After seeking: " + now + " s (expected ~" + expected + " s)");
    }
}
