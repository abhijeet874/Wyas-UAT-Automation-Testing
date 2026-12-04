package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.login.LoginPage;
import utils.Config;

public class LoginSteps {
    private LoginPage loginPage;

    private LoginPage loginPage() {
        if (loginPage == null) {
            loginPage = new LoginPage();
        }
        return loginPage;
    }

    @When("I sign in with Google using the account already on the phone")
    public void iSignInWithGoogle() {
        String position = Config.get("googleAccountPosition");
        loginPage().signInWithGoogle(Config.require("googleEmail"), position.isEmpty() ? 1 : Integer.parseInt(position));
    }

    @Then("I am on Home")
    public void iAmOnHome() {
        Assert.assertTrue(loginPage().isOnHome(), "Home did not open after signing in with Google");
    }

    @Then("My Profile shows the Google account email")
    public void myProfileShowsTheGoogleAccountEmail() {
        Assert.assertEquals(loginPage().profileNameAndEmail()[1].toLowerCase(),
                Config.require("googleEmail").toLowerCase(), "Email on My Profile");
    }
}
