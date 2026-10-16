package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import org.testng.Assert;
import pages.recordingdetails.RecordingDetailsPage;
import pages.speakerdiarization.SpeakerDiarizationPage;
import utils.Log;

import java.util.Set;

/**
 * Steps for speaker_diarization.feature. The switch's state before the scenario is remembered and put back at the
 * end. The test audio has two different voices taking turns.
 */
public class SpeakerDiarizationSteps {

    private final SpeakerDiarizationPage page = new SpeakerDiarizationPage();
    private Boolean before;

    @Given("Speaker Diarization is turned {word}")
    public void diarizationIsTurned(String state) {
        page.relaunchApp();
        page.open();
        if (before == null) {
            before = page.isOn();
            Log.info("Speaker Diarization was " + (before ? "ON" : "OFF") + " before this scenario");
        }
        page.set(state.equalsIgnoreCase("on"));
        page.backToHome();
    }

    @Then("the transcript is split into turns of at least {int} different speakers")
    public void transcriptHasSpeakers(int minimum) {
        page.relaunchApp();
        new RecordingDetailsPage().open(ScenarioData.get().importedLabelEnd);
        Set<String> speakers = page.transcriptSpeakers();
        Assert.assertTrue(speakers.size() >= minimum, "Transcript speakers with Speaker Diarization ON: " + speakers
                + " (expected at least " + minimum + "). On screen: " + page.describeScreen());
    }

    /** Puts the switch back as it was. Runs before the import clean-up and Hooks.stopApp. */
    @After(value = "@speaker-diarization or @diarization-setting", order = 40000)
    public void restoreSetting() {
        if (before == null || !DriverManager.isStarted()) {
            return;
        }
        try {
            page.relaunchApp();
            page.open().set(before);
            page.backToHome();
            Log.info("Speaker Diarization restored to " + (before ? "ON" : "OFF"));
        } catch (RuntimeException e) {
            Log.info("WARNING: could not restore Speaker Diarization to " + before + ": " + e.getMessage());
        }
    }
}
