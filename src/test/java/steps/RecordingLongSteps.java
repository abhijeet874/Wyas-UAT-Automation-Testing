package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.recording.RecordingPage;
import pages.recordinglong.RecordingLongPage;
import utils.Log;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Steps for recording_long.feature. Recordings made here are deleted at the end (ScenarioData clean-up). */
public class RecordingLongSteps {

    private final RecordingPage recorder = new RecordingPage();
    private final RecordingLongPage page = new RecordingLongPage();
    private Set<String> before;
    private int timerBefore;
    private int pausedFor;

    @When("I start a recording and keep it running for {int} seconds")
    public void iStartAndKeep(int seconds) {
        recorder.relaunchApp();
        before = recorder.recordingLabels();
        recorder.openNewRecording();
        recorder.keepRecording(seconds);
    }

    @When("I switch the screen off for {int} seconds")
    public void iSwitchScreenOff(int seconds) {
        timerBefore = page.timer();
        pausedFor = seconds;
        page.screenOffFor(seconds);
    }

    @When("I send the app to the background for {int} seconds")
    public void iSendToBackground(int seconds) {
        timerBefore = page.timer();
        pausedFor = seconds;
        page.backgroundFor(seconds);
    }

    @Then("the recording timer kept counting meanwhile")
    public void timerKeptCounting() {
        int now = page.timer();
        Log.info("Timer " + timerBefore + " s → " + now + " s across " + pausedFor + " s away");
        Assert.assertTrue(now - timerBefore >= pausedFor - 2,
                "The recording stopped counting while away: " + timerBefore + " → " + now + " s over " + pausedFor + " s");
    }

    @When("I stop it and it is saved")
    public void iStopAndSave() {
        recorder.stopAndWaitForImport();
        ScenarioData data = ScenarioData.get();
        data.importedLabel = recorder.waitForNewRecording(before, 180);
        Matcher end = Pattern.compile("(, [0-9:]+ (?:sec|min), [^,]+)").matcher(data.importedLabel);
        if (end.find()) {
            data.importedLabelEnd = end.group(1);
            data.recordingsToDelete.add(data.importedLabelEnd);
        }
    }

    @Then("the saved recording is at least {int} seconds long")
    public void savedLengthAtLeast(int seconds) {
        String label = ScenarioData.get().importedLabel;
        Matcher sec = Pattern.compile(", (\\d+) sec,").matcher(label);
        Matcher min = Pattern.compile(", (\\d+):(\\d+) min,").matcher(label);
        int length = sec.find() ? Integer.parseInt(sec.group(1))
                : min.find() ? Integer.parseInt(min.group(1)) * 60 + Integer.parseInt(min.group(2)) : -1;
        Assert.assertTrue(length >= seconds, "Saved length " + length + " s is less than " + seconds + " s: " + label);
    }
}
