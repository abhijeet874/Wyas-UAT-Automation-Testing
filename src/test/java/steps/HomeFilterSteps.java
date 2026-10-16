package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.homefilter.HomeFilterPage;
import pages.recording.RecordingPage;
import utils.Log;

import java.time.LocalDate;
import java.util.Set;

/** Steps for home_filter.feature. The range is "today" (the day the test recording was made); nothing is fixed. */
public class HomeFilterSteps {

    private final HomeFilterPage page = new HomeFilterPage();
    private Set<String> headersBefore;

    @When("I open the filter on Home")
    public void iOpenTheFilter() {
        page.relaunchApp();
        headersBefore = page.dateHeaders();
        Log.info("Dates in the list before filtering: " + headersBefore);
        page.openFilter();
    }

    @Then("the filter shows a Date Range with From and To, Clear and Apply Filter")
    public void filterShowsDateRange() {
        Assert.assertTrue(page.showsDateRangeFields(), "Filter sheet is missing From/To/Clear/Apply. On screen: "
                + page.describeScreen());
    }

    @When("I filter from today to today")
    public void iFilterToday() {
        page.setRange(LocalDate.now(), LocalDate.now());
        page.apply();
    }

    @Then("only today's recordings are listed, including the test recording")
    public void onlyTodaysRecordings() {
        Set<String> headers = page.dateHeaders();
        Assert.assertEquals(headers, Set.of(HomeFilterPage.header(LocalDate.now())), "Date groups after filtering");
        String labelEnd = ScenarioData.get().importedLabelEnd;
        Assert.assertTrue(new RecordingPage().recordingLabels().stream().anyMatch(l -> l.contains(labelEnd)),
                "The test recording made today is not in the filtered list");
    }

    @When("I clear the filter")
    public void iClearTheFilter() {
        page.openFilter();
        page.clearAndApply();
    }

    @Then("the list shows the same dates as before filtering")
    public void sameDatesAsBefore() {
        Assert.assertEquals(page.dateHeaders(), headersBefore, "Date groups after Clear");
        Assert.assertFalse(page.showsNoMatch(), "Still says 'No Recordings Match The Filter' after Clear");
    }
}
