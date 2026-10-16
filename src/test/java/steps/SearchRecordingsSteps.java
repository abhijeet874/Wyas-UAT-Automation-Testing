package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.searchrecordings.SearchRecordingsPage;

import java.time.LocalTime;

/**
 * Steps for search_recordings.feature. The test searches for its own imported recording (unique file name);
 * clean-up in ImportFileSteps deletes it.
 */
public class SearchRecordingsSteps {

    private static final int RESULT_WAIT_SECONDS = 15;

    private final SearchRecordingsPage page = new SearchRecordingsPage();

    @When("I search Recordings for the imported recording's name")
    public void iSearchByName() {
        page.relaunchApp();
        page.openSearchTab();
        page.chooseFilter("Recordings");
        page.search(ScenarioData.get().importedName);
    }

    @Then("the search shows the imported recording")
    public void showsTheRecording() {
        String name = ScenarioData.get().importedName;
        Assert.assertTrue(page.showsResult(name, RESULT_WAIT_SECONDS), "Search did not find " + name
                + ". Results: " + page.resultLabels());
    }

    @When("I search Recordings for a name no recording has")
    public void iSearchForNothing() {
        page.relaunchApp();
        page.openSearchTab();
        page.chooseFilter("Recordings");
        page.search("zz no such recording " + LocalTime.now().toSecondOfDay());
    }

    @Then("the search says {string}")
    public void searchSays(String message) {
        Assert.assertTrue(page.showsMessage(message, RESULT_WAIT_SECONDS), "No '" + message + "'. On screen: "
                + page.describeScreen());
    }

    @When("I clear the search text with the cross")
    public void iClearWithCross() {
        page.clearWithCross();
    }

    @Then("the search box is empty and the imported recording is no longer listed")
    public void boxEmptyResultsGone() {
        String text = page.boxText();
        Assert.assertTrue(text.isEmpty() || text.equals(SearchRecordingsPage.PLACEHOLDER),
                "The search box still has text after ✕: " + text);
        Assert.assertFalse(page.showsResult(ScenarioData.get().importedName, 3),
                "The search result is still shown after clearing the box");
    }
}
