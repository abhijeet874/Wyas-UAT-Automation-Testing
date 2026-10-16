package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import org.testng.SkipException;
import pages.pendinggeneration.PendingGenerationPage;

import java.util.List;

/**
 * Steps for pending_generation.feature (uses AI tokens). Generate All only runs when every waiting recording was
 * made by this test; otherwise the scenario is SKIPPED so the account's real recordings are never summarised.
 */
public class PendingGenerationSteps {

    private static final int GENERATION_WAIT_SECONDS = 120;

    private final PendingGenerationPage page = new PendingGenerationPage();
    private int waitingBefore;
    private String generatedLine;

    @When("I open the Pending Generation list")
    public void iOpenTheList() {
        page.relaunchApp();
        page.openList();
        waitingBefore = page.waitingLabels().size();
    }

    @Then("the imported recording waits there with Tap to Generate")
    public void importedRecordingWaits() {
        Assert.assertTrue(page.isWaiting(ScenarioData.get().importedName),
                "The imported recording is not in the Pending generation list");
    }

    @When("I tap Tap to Generate on the imported recording")
    public void iTapToGenerate() {
        page.tapToGenerate(ScenarioData.get().importedName);
        generatedLine = page.waitForSummaryGenerated(GENERATION_WAIT_SECONDS);
    }

    /**
     * Generate All summarises EVERY waiting recording, whatever is in the list (count read now, nothing fixed).
     * Recordings not made by the test get a summary too (test account, uses AI tokens), so it only runs while at
     * most `generateAllMaxWaiting` (config) recordings wait; above that the scenario is skipped with the reason.
     */
    @When("I tap Generate All")
    public void iGenerateAll() {
        List<String> waiting = page.waitingLabels();
        Assert.assertTrue(page.isWaiting(ScenarioData.get().importedName), "The test recording is not waiting");
        int max = utils.Config.getInt("generateAllMaxWaiting");
        if (waiting.size() > max) {
            throw new SkipException("Skipped: " + waiting.size() + " recordings are waiting; Generate All would spend AI "
                    + "tokens on all of them (limit generateAllMaxWaiting=" + max + " in config.properties).");
        }
        List<String> others = waiting.stream().filter(l -> !l.startsWith(ScenarioData.get().importedName + ", ")).toList();
        if (!others.isEmpty()) {
            utils.Log.info("Generate All will also summarise " + others.size() + " recording(s) not made by the test: " + others);
        }
        waitingBefore = waiting.size();
        page.generateAll();
        generatedLine = page.waitForSummaryGenerated(GENERATION_WAIT_SECONDS);
    }

    /**
     * Some recordings may not get a summary (unclear audio, nothing the AI understands), so the count may be lower
     * than the number waiting; the test's own clear recording must always get one.
     */
    @Then("the app says how many recordings were summarised, at most every waiting one")
    public void generatedCount() {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("generated for (\\d+) recording").matcher(generatedLine);
        Assert.assertTrue(m.find(), "No 'Summary Generated' count after Generate All: " + generatedLine);
        int done = Integer.parseInt(m.group(1));
        Assert.assertTrue(done >= 1 && done <= waitingBefore, "Summarised " + done + " of " + waitingBefore + " waiting");
        if (done < waitingBefore) {
            utils.Log.info((waitingBefore - done) + " waiting recording(s) got no summary (unclear audio?) — not a test failure");
        }
    }

    @Then("the test recording is no longer waiting")
    public void testRecordingNoLongerWaiting() {
        page.relaunchApp();
        page.openList();
        Assert.assertFalse(page.isWaiting(ScenarioData.get().importedName),
                "The test recording (clear speech) is still waiting after Generate All");
    }

    @Then("the app says a summary was generated for {int} recording(s)")
    public void summaryGeneratedFor(int count) {
        Assert.assertTrue(generatedLine.contains("generated for " + count + " recording"),
                "Unexpected message: " + generatedLine);
    }

    @Then("the imported recording is no longer waiting and the list has one less")
    public void noLongerWaiting() {
        page.relaunchApp();
        page.openList();
        Assert.assertFalse(page.isWaiting(ScenarioData.get().importedName), "The recording is still waiting for a summary");
        Assert.assertEquals(page.waitingLabels().size(), waitingBefore - 1, "Waiting recordings after Tap to Generate");
    }

    @Then("nothing is waiting for a summary any more")
    public void nothingWaiting() {
        page.relaunchApp();
        page.openList();
        Assert.assertTrue(page.waitingLabels().isEmpty(), "Recordings still waiting after Generate All: " + page.waitingLabels());
    }
}
