package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.summary.SummaryPage;
import pages.summarycustom.SummaryCustomPage;
import utils.Log;

/**
 * Steps for summary_custom.feature. Each scenario imports the test audio itself (clean-up in ImportFileSteps).
 * Every generation costs AI tokens: the whole feature makes about 9.
 * The clear test audio says: release next Friday, Rahul fixes the refresh bug by Wednesday, Priya tests import.
 */
public class SummaryCustomSteps {

    private static final int GENERATION_WAIT_SECONDS = 120;
    private static final int HINDI_MIN_PERCENT = 50;

    private final SummaryCustomPage page = new SummaryCustomPage();
    private final SummaryPage summary = new SummaryPage();
    private boolean generated;

    @When("I generate with Custom Generate in {string} with the prompt {string}")
    public void iCustomGenerate(String language, String prompt) {
        page.customGenerate(language, prompt);
        generated = page.waitForGenerationToFinish(GENERATION_WAIT_SECONDS);
    }

    @Then("the summary follows the prompt: it mentions {string} and has no {string} section")
    public void followsThePrompt(String words, String section) {
        Assert.assertTrue(generated, "Custom Generate ended with \"Couldn't Generate Summary\" for the clear test audio");
        // the summary text can still be appearing: read again for up to 15 s until it shows a name or a section
        String first = words.split(",")[0].trim().toLowerCase();
        String text = summary.visibleText();
        for (int i = 0; i < 5 && !text.toLowerCase().contains(first) && !text.contains(section); i++) {
            sleep(3000);
            text = summary.visibleText();
        }
        for (String word : words.split(",")) {
            Assert.assertTrue(text.toLowerCase().contains(word.trim().toLowerCase()), "The custom summary does not mention " + word);
        }
        Assert.assertFalse(text.contains(section), "The custom summary has the usual '" + section + "' section, "
                + "so the prompt was not followed. Summary starts: " + start(text));
    }

    @Then("the summary is written in Hindi")
    public void summaryIsInHindi() {
        Assert.assertTrue(generated, "Generation ended with \"Couldn't Generate Summary\" for the clear test audio");
        page.showsHindi(10);
        String text = summary.visibleText();
        int percent = SummaryCustomPage.hindiPercent(text);
        Log.info("Hindi (Devanagari) letters on screen: " + percent + "%");
        Assert.assertTrue(percent >= HINDI_MIN_PERCENT, "The summary is not in Hindi (" + percent
                + "% Devanagari letters). Summary starts: " + start(text));
    }

    @When("I add a new summary titled {string} in {string}")
    public void iAddNewSummary(String title, String language) {
        summary.addCustomSummary(title, language, "");
        Assert.assertTrue(summary.hasSummaryTab(title), "No '" + title + "' tab after Add New. On screen: "
                + summary.describeScreen());
        summary.openSummaryTab(title);
        generated = !page.isCouldNotGenerateShown(2) && page.waitForGenerationToFinish(GENERATION_WAIT_SECONDS);
    }

    @When("I add a new summary titled {string} with the instruction {string}")
    public void iAddNewSummaryWithInstruction(String title, String instruction) {
        summary.addCustomSummary(title, "English", instruction);
        Assert.assertTrue(summary.hasSummaryTab(title), "No '" + title + "' tab after Add New. On screen: "
                + summary.describeScreen());
        // Add New does not open while a summary is still being generated: wait for this one first
        summary.openSummaryTab(title);
        page.waitForGenerationToFinish(GENERATION_WAIT_SECONDS);
    }

    @Then("after a relaunch the recording has the summary tabs {string}, each with text")
    public void tabsAfterRelaunch(String titles) {
        String recording = ScenarioData.get().importedLabelEnd;
        summary.relaunchApp();
        new pages.recordingdetails.RecordingDetailsPage().open(recording);
        for (String title : titles.split(",")) {
            String t = title.trim();
            Assert.assertTrue(summary.hasSummaryTab(t), "Summary tab '" + t + "' is missing after a relaunch");
            summary.openSummaryTab(t);
            page.waitForGenerationToFinish(GENERATION_WAIT_SECONDS);
            String text = summary.visibleText();
            Assert.assertTrue(text.toLowerCase().contains("rahul"), "Summary tab '" + t + "' has no summary text "
                    + "(no mention of Rahul). Starts: " + start(text));
        }
    }

    @Then("the app says it couldn't generate a summary")
    public void couldNotGenerate() {
        Assert.assertTrue(page.isCouldNotGenerateShown(GENERATION_WAIT_SECONDS),
                "No \"Couldn't Generate Summary\" for the noise-only audio. On screen: " + page.describeScreen());
    }

    @When("I tap Try Again")
    public void iTapTryAgain() {
        Assert.assertTrue(page.tryAgain(), "Try Again did not start a new attempt. On screen: " + page.describeScreen());
    }

    @Then("the app tries again and ends with a result")
    public void endsWithAResult() {
        boolean summaryMade = page.waitForGenerationToFinish(GENERATION_WAIT_SECONDS);
        // Noise-only audio may legitimately get no summary again; the point is that Try Again works and ends
        Log.info("Try Again ended with " + (summaryMade ? "a summary" : "\"Couldn't Generate Summary\" again"));
        if (!summaryMade) {
            summary.closeCouldNotGenerate();
            Assert.assertTrue(summary.isGenerateStillOffered(), "After the second failure Generate is no longer offered");
        }
    }

    private static String start(String text) {
        String flat = text.replace('\n', ' ');
        return flat.length() > 160 ? flat.substring(0, 160) + "…" : flat;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
