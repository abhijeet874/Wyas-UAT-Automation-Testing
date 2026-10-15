package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import org.testng.Assert;
import pages.settings.SummaryPreferencesPage;
import pages.summary.SummaryPage;
import utils.Log;

/**
 * Steps for auto_summary.feature. The switch's original state is remembered and put back at the end,
 * so other modules always see the account's normal setting.
 */
public class AutoSummarySteps {

    private static final int AUTO_SUMMARY_WAIT_SECONDS = 150;

    private Boolean originalSetting;

    private void setAutoGenerate(boolean on) {
        SummaryPreferencesPage prefs = new SummaryPreferencesPage().open();
        if (originalSetting == null) {
            originalSetting = prefs.isAutoGenerateOn();
            Log.info("Auto Generate Summary was " + (originalSetting ? "ON" : "OFF") + " before this scenario");
        }
        prefs.setAutoGenerate(on);
        prefs.backToHome();
    }

    @Given("Auto Generate Summary is turned {word}")
    public void autoGenerateIsTurned(String state) {
        setAutoGenerate(state.equalsIgnoreCase("on"));
    }

    @Then("Auto Generate Summary is still {word} after relaunching the app")
    public void autoGenerateIsStill(String state) {
        SummaryPreferencesPage prefs = new SummaryPreferencesPage();
        prefs.relaunchApp();
        prefs.open();
        Assert.assertEquals(prefs.isAutoGenerateOn(), state.equalsIgnoreCase("on"),
                "Auto Generate Summary did not stay " + state + " after relaunching");
        prefs.backToHome();
    }

    @Then("the recording gets a summary by itself that mentions {string}")
    public void theRecordingGetsASummaryByItself(String words) {
        SummaryPage page = new SummaryPage();
        page.openRecording(ScenarioData.get().importedName);
        Log.info("Waiting for the automatic summary (no Generate tap)");
        long end = System.currentTimeMillis() + AUTO_SUMMARY_WAIT_SECONDS * 1000L;
        SummaryPage.Result result = null;
        while (System.currentTimeMillis() < end && result != SummaryPage.Result.SUMMARY) {
            try {
                result = page.waitForGenerationResult(20);
            } catch (org.openqa.selenium.TimeoutException e) {
                // not ready yet: reopen the recording so the screen shows the latest state
                page.relaunchApp();
                page.openRecording(ScenarioData.get().importedName);
            }
        }
        Assert.assertEquals(result, SummaryPage.Result.SUMMARY,
                "No automatic summary within " + AUTO_SUMMARY_WAIT_SECONDS + " s with Auto Generate Summary ON");
        String text = page.visibleText().toLowerCase();
        for (String word : words.split(",")) {
            Assert.assertTrue(text.contains(word.trim().toLowerCase()), "The automatic summary does not mention " + word);
        }
    }

    @Then("the recording is waiting for Generate")
    public void theRecordingIsWaitingForGenerate() {
        SummaryPage page = new SummaryPage();
        page.openRecording(ScenarioData.get().importedName);
        Assert.assertTrue(page.isGenerateStillOffered(),
                "With Auto Generate Summary OFF the recording should offer Generate, not a summary");
    }

    /** Puts the switch back as it was. Runs first among the clean-up hooks. */
    @After(value = "@auto-summary", order = 40000)
    public void restoreSetting() {
        if (originalSetting == null || !DriverManager.isStarted()) {
            return;
        }
        try {
            SummaryPreferencesPage prefs = new SummaryPreferencesPage();
            prefs.relaunchApp();
            prefs.open().setAutoGenerate(originalSetting);
            prefs.backToHome();
            Log.info("Auto Generate Summary restored to " + (originalSetting ? "ON" : "OFF"));
        } catch (RuntimeException e) {
            Log.info("WARNING: could not restore Auto Generate Summary to " + originalSetting + ": " + e.getMessage());
        }
    }
}
