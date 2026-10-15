package steps;

import io.cucumber.java.en.Given;
import org.testng.Assert;
import pages.login.LoginPage;
import utils.Config;
import utils.Log;

/** Steps shared by every module that starts inside the app (not the login / sign-up modules). */
public class CommonSteps {

    @Given("the test account is on Home")
    public void theTestAccountIsOnHome() {
        LoginPage login = new LoginPage();
        login.ensureTestAccountLoggedIn(Config.require("loginEmail"), Config.require("loginPassword"));
        Assert.assertTrue(login.isOnHome(), "Home screen is not open. On screen: " + login.describeScreen());
        Log.info("On Home as the test account");
    }
}
