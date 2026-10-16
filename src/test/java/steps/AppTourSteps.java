package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.apptour.AppTourPage;
import utils.Log;

import java.util.HashSet;
import java.util.List;

/**
 * Steps for app_tour.feature. The tour shows once per account, so every scenario starts with a brand-new
 * mail.tm account ("a new account made with a temporary email is logged in", DeleteAccountRequestSteps, whose
 * clean-up logs the test account back in). The number and names of the steps are read at run time.
 */
public class AppTourSteps {

    private final AppTourPage page = new AppTourPage();
    private List<String> titles;

    @Then("the app tour starts on Home")
    public void tourStarts() {
        Assert.assertTrue(page.isOnHome(), "Home is not shown for the new account. On screen: " + page.describeScreen());
        Assert.assertTrue(page.isTourCardShown(15), "No app tour card on Home for a brand-new account. On screen: "
                + page.describeScreen());
    }

    @When("I tap Continue on every tour step and Finish on the last")
    public void iContinueThroughAll() {
        titles = page.continueThroughAllSteps();
        Log.info("Tour steps (" + titles.size() + "): " + String.join(" → ", titles));
    }

    @Then("the tour went through several different steps and ended")
    public void tourEnded() {
        Assert.assertTrue(titles.size() >= 2, "The tour had only " + titles.size() + " step(s): " + titles);
        Assert.assertEquals(new HashSet<>(titles).size(), titles.size(), "A tour step was shown twice: " + titles);
        Assert.assertFalse(page.isTourCardShown(3), "A tour card is still shown after Finish");
    }

    @When("I tap Skip on the first tour step")
    public void iSkip() {
        Log.info("Skipped the tour at: " + page.skipTour());
    }

    @Then("no tour card is left on Home")
    public void noCardLeft() {
        Assert.assertFalse(page.isTourCardShown(3), "A tour card is still shown after Skip. On screen: " + page.describeScreen());
        Assert.assertTrue(page.isOnHome(), "Home is not usable after the tour. On screen: " + page.describeScreen());
    }

    @Then("the tour does not come back after a relaunch")
    public void tourNotBack() {
        page.relaunchAppToAnyScreen();
        Assert.assertTrue(page.isOnHome(), "Home did not open after relaunch. On screen: " + page.describeScreen());
        Assert.assertFalse(page.isTourCardShown(8), "The Home tour came back after a relaunch");
    }
}
