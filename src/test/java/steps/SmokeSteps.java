package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.AppPage;
import utils.Config;

public class SmokeSteps {

    private AppPage appPage;

    @When("the app is launched")
    public void theAppIsLaunched() {
        appPage = new AppPage();
    }

    @Then("the app should be in the foreground")
    public void theAppShouldBeInTheForeground() {
        Assert.assertEquals(appPage.currentPackage(), Config.get("appPackage"),
                "The app in front is not the one under test");
    }

    @Then("the screen should not be empty")
    public void theScreenShouldNotBeEmpty() {
        Assert.assertTrue(appPage.hasContentOnScreen(), "The screen is empty");
    }
}
