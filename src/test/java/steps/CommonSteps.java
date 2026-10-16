package steps;

import io.cucumber.java.en.Given;
import pages.recording.RecordingPage;
import org.testng.Assert;
import pages.login.LoginPage;
import utils.Config;
import utils.Log;

/** Steps shared by every module that starts inside the app (not the login / sign-up modules). */
public class CommonSteps {

    @Given("the test account is on Home")
    public void theTestAccountIsOnHome() {
        LoginPage login = new LoginPage();
        login.ensureTestAccountLoggedIn(Config.require("loginEmail"), Config.require("loginPassword"));
        Assert.assertTrue(login.isOnHome(), "Home screen is not open. On screen: " + login.describeScreen());
        Log.info("On Home as the test account");
    }

    /**
     * Records audio with the app's recorder (through the connected device when there is one) and remembers the
     * new card in ScenarioData, so clean-up deletes it (by its label end ", <n> sec, <time>", which survives renames).
     */
    @Given("I have made a {int}-second test recording")
    public void iHaveMadeATestRecording(int seconds) {
        RecordingPage page = new RecordingPage();
        page.relaunchApp(); // start from Home, whatever the previous step left open
        java.util.Set<String> before = page.recordingLabels();
        ScenarioData data = ScenarioData.get();
        data.pendingGenerationBefore = page.pendingGenerationCount();
        java.time.LocalTime startedAt = java.time.LocalTime.now().minusMinutes(1);
        page.openNewRecording();
        page.keepRecording(seconds);
        page.stopAndWaitForImport();
        data.importedLabel = page.waitForNewRecording(before, 120, startedAt);
        java.util.regex.Matcher end = java.util.regex.Pattern.compile("(, [0-9:]+ (?:sec|min), [^,]+)").matcher(data.importedLabel);
        if (end.find()) {
            data.importedLabelEnd = end.group(1);
            data.recordingsToDelete.add(data.importedLabelEnd);
        }
        data.importedName = data.importedLabel.substring(0, data.importedLabel.indexOf(", "));
    }
}
