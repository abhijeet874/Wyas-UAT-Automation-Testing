package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.login.LoginPage;
import utils.Config;

/**
 * Steps for login.feature. Login details come from credentials.properties
 * ("the test account" = loginEmail / loginPassword).
 */
public class LoginSteps {

    private LoginPage loginPage;

    /** Created on first use, so this class can exist even if the app failed to start. */
    private LoginPage loginPage() {
        if (loginPage == null) {
            loginPage = new LoginPage();
        }
        return loginPage;
    }

    private String valueOrAccount(String value, String accountKey) {
        // "<account email>" / "<account password>" in the feature mean the real test account
        return value.startsWith("<account") ? Config.require(accountKey) : value;
    }

    @Given("I am logged out and on the email login screen")
    public void iAmOnTheEmailLoginScreen() {
        loginPage().openEmailLoginForm();
        Assert.assertTrue(loginPage().isEmailFormShown(), "Email login form did not open");
    }

    @When("I log in with the test account")
    public void iLogInWithTheTestAccount() {
        loginPage().logIn(Config.require("loginEmail"), Config.require("loginPassword"));
    }

    @When("I log in with email {string} and password {string}")
    public void iLogInWith(String email, String password) {
        loginPage().logIn(valueOrAccount(email, "loginEmail"), valueOrAccount(password, "loginPassword"));
    }

    @When("I enter email {string} and password {string}")
    public void iEnter(String email, String password) {
        loginPage().enterEmail(valueOrAccount(email, "loginEmail"))
                .enterPassword(valueOrAccount(password, "loginPassword"));
    }

    @When("I enter the test account password")
    public void iEnterTheTestAccountPassword() {
        loginPage().enterPassword(Config.require("loginPassword"));
    }

    @When("I tap the show password button")
    public void iTapTheShowPasswordButton() {
        loginPage().tapPasswordEye();
    }

    @When("I tap Forgot Password")
    public void iTapForgotPassword() {
        loginPage().tapForgotPassword();
    }

    @Then("I land on Home and My Profile shows my name and email")
    public void iLandOnHomeAndProfileShowsMe() {
        Assert.assertTrue(loginPage().isLoggedIn(), "Home screen did not open after login");
        String[] nameAndEmail = loginPage().profileNameAndEmail();
        Assert.assertEquals(nameAndEmail[0], Config.get("profileName"), "Name on My Profile");
        Assert.assertEquals(nameAndEmail[1], Config.require("loginEmail"), "Email on My Profile");
    }

    @Then("I see the login error {string}")
    public void iSeeTheLoginError(String expected) {
        Assert.assertEquals(loginPage().errorMessage(), expected);
    }

    @Then("I stay on the email login screen")
    public void iStayOnTheEmailLoginScreen() {
        Assert.assertTrue(loginPage().isEmailFormShown(), "Left the login screen");
    }

    @Then("the Log In button is {word}")
    public void theLogInButtonIs(String state) {
        boolean expected = state.equals("enabled");
        Assert.assertEquals(loginPage().isLogInEnabled(), expected, "Log In button should be " + state);
    }

    @Then("the password is hidden")
    public void thePasswordIsHidden() {
        String shown = loginPage().passwordBoxText();
        Assert.assertNotEquals(shown, Config.require("loginPassword"), "Password is visible");
        Assert.assertTrue(shown.matches("[•●*]+"), "Password box should show only dots, but shows: " + shown);
    }

    @Then("the password is shown as typed")
    public void thePasswordIsShownAsTyped() {
        Assert.assertEquals(loginPage().passwordBoxText(), Config.require("loginPassword"));
    }

    @Then("the Forgot Password screen opens with a Send OTP button")
    public void theForgotPasswordScreenOpens() {
        Assert.assertTrue(loginPage().isForgotPasswordScreenShown(), "Forgot Password screen did not open");
    }

    /**
     * Login scenarios log the app out. Log back in at the end so the phone is left logged in
     * for every other module. Runs before Hooks.stopApp (higher order runs first for @After).
     */
    @After(value = "@login", order = 20000)
    public void leaveTheAppLoggedIn() {
        if (DriverManager.isStarted()) {
            loginPage().ensureTestAccountLoggedIn(Config.require("loginEmail"), Config.require("loginPassword"));
        }
    }
}
