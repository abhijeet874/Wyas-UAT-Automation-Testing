package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.folders.FoldersPage;
import pages.searchfilters.SearchFiltersPage;
import pages.summary.SummaryPage;
import utils.Config;
import utils.Log;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Steps for search_filters.feature. Transcriptions / Summaries need the test's own recording to have a summary
 * (1 AI generation each); Folders uses a folder the test makes. Recordings are deleted by ImportFileSteps' clean-up,
 * folders by the hook here.
 */
public class SearchFiltersSteps {

    private static final int RESULT_WAIT_SECONDS = 20;

    private final SearchFiltersPage page = new SearchFiltersPage();
    private String recordingTitle;
    private String folderName;
    private String term;

    @Given("I note the recording's title")
    public void iNoteTheTitle() {
        recordingTitle = new SummaryPage().title();
        Log.info("Recording title after the summary: " + recordingTitle);
    }

    @Given("I have made a folder named {string}")
    public void iHaveMadeAFolder(String base) {
        folderName = base + " " + LocalTime.now().format(DateTimeFormatter.ofPattern("HHmmss"));
        FoldersPage folders = new FoldersPage();
        folders.openFoldersTab();
        folders.createFolder(folderName);
        Assert.assertTrue(folders.isFolderListed(folderName), "Folder was not created: " + folderName);
    }

    @When("I search {string} with the {string} filter")
    public void iSearchWithFilter(String text, String chip) {
        term = text;
        page.relaunchApp();
        page.openSearchTab();
        page.chooseFilter(chip);
        page.search(text);
    }

    @When("I search the folder's name with the {string} filter")
    public void iSearchFolderName(String chip) {
        iSearchWithFilter(folderName, chip);
    }

    @Then("a result for the recording shows text with {string}")
    public void resultForRecording(String words) {
        Assert.assertTrue(page.showsResult(recordingTitle, RESULT_WAIT_SECONDS), "No result for '" + recordingTitle
                + "' when searching '" + term + "'. On screen: " + page.describeScreen());
        String label = page.resultLabels().stream().filter(l -> l.startsWith(recordingTitle + ", ")).findFirst().orElse("");
        Log.info("Search result: " + label);
        Assert.assertTrue(label.toLowerCase().contains(words.toLowerCase()), "The result does not show '" + words
                + "': " + label);
    }

    @Then("a result for the recording is shown")
    public void resultShown() {
        Assert.assertTrue(page.showsResult(recordingTitle + ", ", RESULT_WAIT_SECONDS), "No result for '"
                + recordingTitle + "' when searching '" + term + "'. On screen: " + page.describeScreen());
        Log.info("Search results: " + page.resultLabels());
    }

    @Then("the folder is the result")
    public void folderIsTheResult() {
        Assert.assertTrue(page.showsResult(folderName + ", ", RESULT_WAIT_SECONDS), "Folder " + folderName
                + " not found by Search. On screen: " + page.describeScreen());
    }

    /** Deletes the folder this scenario made. Runs before the import clean-up and Hooks.stopApp. */
    @After(value = "@search-filters", order = 30000)
    public void deleteFolder() {
        if (folderName == null || !DriverManager.isStarted()) {
            return;
        }
        try {
            String app = Config.get("appPackage");
            DriverManager.getDriver().terminateApp(app);
            DriverManager.getDriver().activateApp(app);
            new FoldersPage().deleteFolderIfPresent(folderName);
        } catch (RuntimeException e) {
            Log.info("Clean-up could not delete folder " + folderName + ": " + e.getMessage());
        }
    }
}
