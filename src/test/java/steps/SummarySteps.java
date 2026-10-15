package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.summary.SummaryPage;
import utils.Log;

/**
 * Steps for summary.feature. Every "generate" step uses AI tokens; the feature keeps them to a minimum.
 * The words checked in summaries come from what the test audio says (see CLAUDE.md, test audio).
 */
public class SummarySteps {

    private static final int GENERATION_WAIT_SECONDS = 120;

    private SummaryPage page;
    private SummaryPage.Result lastResult;

    private SummaryPage page() {
        if (page == null) {
            page = new SummaryPage();
        }
        return page;
    }

    @When("I open the imported recording")
    public void iOpenTheImportedRecording() {
        page().openRecording(ScenarioData.get().importedName);
    }

    @When("I generate an Auto summary")
    public void iGenerateAnAutoSummary() {
        page().generateAutoSummary();
        lastResult = page().waitForGenerationResult(GENERATION_WAIT_SECONDS);
        if (lastResult == SummaryPage.Result.SUMMARY) {
            // The AI renames the recording; remember the new name so clean-up can still find it
            String title = page().title();
            Log.info("Recording renamed by the summary to: " + title);
        }
    }

    @Then("a summary is shown that mentions {string}")
    public void aSummaryIsShownThatMentions(String words) {
        Assert.assertEquals(lastResult, SummaryPage.Result.SUMMARY,
                "Expected a summary, but the app said \"Couldn't Generate Summary\"");
        assertMentions(page().visibleText(), words, "summary");
    }

    @Then("the recording got a new title from the summary")
    public void theRecordingGotANewTitle() {
        String title = page().title();
        Assert.assertNotEquals(title, ScenarioData.get().importedName,
                "The recording still has the file name as its title");
    }

    @Then("the transcript in Files mentions {string}")
    public void theTranscriptMentions(String words) {
        String transcript = page().transcriptText();
        Assert.assertFalse(transcript.isEmpty(), "Files → Transcript still says 'No Transcript Yet'");
        assertMentions(transcript, words, "transcript");
    }

    @When("I add a new summary titled {string} in {string} with the instruction {string}")
    public void iAddANewSummary(String title, String language, String instruction) {
        page().addCustomSummary(title, language, instruction);
    }

    @Then("a {string} summary tab appears with bullet points that mention {string}")
    public void aCustomTabAppears(String title, String words) {
        Assert.assertTrue(page().hasSummaryTab(title), "No summary tab named '" + title + "' appeared");
        page().openSummaryTab(title);
        String text = page().visibleText();
        Assert.assertTrue(text.contains("•") || text.matches("(?s).*\\n\\s*[-*]\\s.*"),
                "The custom summary has no bullet points:\n" + text);
        assertMentions(text, words, "custom summary");
    }

    @Then("the app says it couldn't generate a summary because the audio has no clear speech")
    public void theAppSaysItCouldNotGenerate() {
        Assert.assertEquals(lastResult, SummaryPage.Result.COULD_NOT_GENERATE,
                "Expected \"Couldn't Generate Summary\" for audio without speech, but a summary was made");
        String reasons = page().couldNotGenerateReasons();
        Assert.assertTrue(reasons.toLowerCase().contains("no speech") || reasons.toLowerCase().contains("unclear"),
                "The reasons do not mention missing/unclear speech: " + reasons);
    }

    @When("I close the couldn't-generate message")
    public void iCloseTheMessage() {
        page().closeCouldNotGenerate();
    }

    @Then("the recording still offers Generate")
    public void theRecordingStillOffersGenerate() {
        Assert.assertTrue(page().isGenerateStillOffered(), "Generate is no longer offered after the failed attempt");
    }

    /** words = comma-separated, e.g. "Rahul, Priya"; every one must appear (case-insensitive). */
    private static void assertMentions(String text, String words, String what) {
        String lower = text.toLowerCase();
        for (String word : words.split(",")) {
            Assert.assertTrue(lower.contains(word.trim().toLowerCase()),
                    "The " + what + " does not mention '" + word.trim() + "':\n" + text);
        }
    }
}
