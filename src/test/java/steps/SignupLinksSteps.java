package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.login.LoginPage;
import pages.signuplinks.SignupLinksPage;
import utils.Config;

/** Steps for signup_links.feature. Ends logged in as the test account. */
public class SignupLinksSteps {

    private final SignupLinksPage page = new SignupLinksPage();
    private String openedApp;

    @Given("I am logged out on the Create an Account form")
    public void iAmOnTheForm() {
        page.openForm();
    }

    @When("I tap the {string} link")
    public void iTapTheLink(String link) {
        openedApp = page.tapLinkAndGetOpenedApp(link);
    }

    @Then("it opens outside the app in a browser")
    public void itOpensInABrowser() {
        Assert.assertNotEquals(openedApp, Config.get("appPackage"), "The link did not open anything outside the app");
        Assert.assertTrue(openedApp.contains("chrome") || openedApp.contains("browser") || openedApp.contains("firefox"),
                "The link opened " + openedApp + ", not a browser");
    }

    @Then("going back returns to the Create an Account form")
    public void backReturnsToForm() {
        page.returnToApp();
        Assert.assertTrue(page.isAppInFront(), "Could not get back to the app");
    }

    @After(value = "@signup-links", order = 20000)
    public void logTestAccountBackIn() {
        if (DriverManager.isStarted()) {
            SignupLinksPage p = new SignupLinksPage();
            p.returnToApp();
            new LoginPage().ensureTestAccountLoggedIn(Config.require("loginEmail"), Config.require("loginPassword"));
        }
    }
}
