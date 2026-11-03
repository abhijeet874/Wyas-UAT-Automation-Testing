package steps;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import org.testng.SkipException;
import pages.tellonehome.TellOneHomePage;
import utils.Log;

import java.util.List;

/** Steps for tellone_home.feature: the TellOne tab, its day bars, Filter sheet and Manage. Nothing is changed. */
public class TellOneHomeSteps {

    private final TellOneHomePage page = new TellOneHomePage();
    private String dayBar;

    @Given("the TellOne tab is open")
    public void tellOneTabOpen() {
        page.open();
    }

    @Then("the TellOne tab shows the week total, 7 day bars, History, Manage, Filter and Dictate")
    public void showsEverything() {
        Assert.assertTrue(page.showsWeekTotal(), "No 'This week: N words'. On screen: " + page.describeScreen());
        List<String> bars = page.dayBars();
        Log.info("Day bars: " + bars);
        Assert.assertEquals(bars.size(), 7, "Day bars Mon–Sun: " + bars);
        Assert.assertTrue(page.showsHistoryManageFilterDictate(), "History / Manage / Filter / Dictate missing. On screen: "
                + page.describeScreen());
    }

    @Then("with nothing dictated it says Nothing dictated yet")
    public void nothingDictated() {
        int history = page.historyCount();
        if (history != 0) {
            throw new SkipException("This account has " + history + " dictation(s) in History; the empty message only shows with none");
        }
        Assert.assertTrue(page.showsNothingDictated(), "'Nothing dictated yet' is not shown with History 0");
    }

    @When("I tap a day bar")
    public void iTapADayBar() {
        dayBar = page.dayBars().get(0);
    }

    @Then("that day's word count shows on top")
    public void dayShowsOnTop() {
        Assert.assertTrue(page.tapDayBarAndSeeItOnTop(dayBar), "Tapping '" + dayBar + "' did not show it on top");
    }

    @When("I open the TellOne filter")
    public void iOpenFilter() {
        page.openFilter();
    }

    @Then("the filter shows From, To, Newest first, Oldest first, and Clear all is disabled")
    public void filterShows() {
        for (String label : new String[]{"From date, Select date", "To date, Select date", "Newest first", "Oldest first"}) {
            Assert.assertTrue(page.filterShows(label), "Filter sheet has no '" + label + "'");
        }
        Assert.assertFalse(page.isClearAllEnabled(), "Clear all is enabled although nothing is chosen");
        page.closeSheet();
    }

    @When("I tap Manage")
    public void iTapManage() {
        page.openSettingsWithManage();
    }

    @Then("TellOne settings opens")
    public void settingsOpens() {
        Assert.assertTrue(page.isSettingsOpen(), "TellOne settings is not open");
    }
}
