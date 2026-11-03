package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.recordingdetails.RecordingDetailsPage;
import pages.recordingshare.RecordingSharePage;
import pages.summary.SummaryPage;
import utils.Config;

import java.util.Arrays;
import java.util.List;

/** Steps for recording_share.feature. Only the Android share sheet is opened and closed; nothing is sent. */
public class RecordingShareSteps {

    private final RecordingSharePage page = new RecordingSharePage();
    private String title;
    private List<String> sheet;

    @When("I open that recording")
    public void iOpenThatRecording() {
        RecordingDetailsPage details = new RecordingDetailsPage();
        details.relaunchApp();
        details.open(ScenarioData.get().importedLabelEnd);
        title = details.title();
    }

    @When("I share its audio")
    public void iShareAudio() {
        page.shareAudio();
        sheet = page.shareSheetTexts();
    }

    @Then("the Android share sheet offers the file {string}")
    public void sheetOffersFile(String fileTemplate) {
        String file = fileTemplate.replace("<title>", title);
        // the audio is ".m4a" since app 1.0.8 (".mp3" before): accept either
        String base = file.replaceFirst("\\.(mp3|m4a)$", "");
        Assert.assertFalse(sheet.isEmpty(), "The Android share sheet did not open");
        Assert.assertTrue(sheet.stream().anyMatch(t -> t.contains(base + ".mp3") || t.contains(base + ".m4a")),
                "Share sheet does not offer " + base + ".m4a/.mp3: " + sheet);
        page.closeShareSheet();
    }

    @When("I share its link")
    public void iShareLink() {
        page.shareLink();
        sheet = page.shareSheetTexts();
    }

    /** The link's start depends on the build (shareLinkPrefixes in config: live app.oneverse.io, UAT oneverse-uat.web.app). */
    @Then("the Android share sheet offers a Oneverse share link")
    public void sheetOffersLink() {
        Assert.assertFalse(sheet.isEmpty(), "The Android share sheet did not open");
        List<String> starts = Arrays.stream(Config.get("shareLinkPrefixes").split(",")).map(String::trim).toList();
        Assert.assertTrue(sheet.stream().anyMatch(t -> starts.stream().anyMatch(t::startsWith)),
                "No link starting with " + starts + ": " + sheet);
        page.closeShareSheet();
    }

    @When("I generate its Auto summary")
    public void iGenerateItsSummary() {
        SummaryPage summary = new SummaryPage();
        summary.generateAutoSummary();
        Assert.assertEquals(summary.waitForGenerationResult(120), SummaryPage.Result.SUMMARY, "No summary was made");
    }

    @When("I share the transcript as PDF")
    public void iShareTranscriptAsPdf() {
        page.shareTranscriptAsPdf();
        sheet = page.shareSheetTexts();
    }

    @Then("the Android share sheet opens with the transcript file")
    public void sheetOpensWithTranscript() {
        Assert.assertFalse(sheet.isEmpty(), "Share as PDF did not open the Android share sheet");
        Assert.assertTrue(sheet.stream().anyMatch(t -> t.toLowerCase().contains(".pdf") || t.startsWith("Sharing")),
                "The share sheet does not show a file: " + sheet);
        page.closeShareSheet();
    }
}
