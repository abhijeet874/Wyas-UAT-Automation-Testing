package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.Scenario;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.createaccount.CreateAccountPage;
import pages.login.LoginPage;
import utils.Config;
import utils.TempMail;

import java.util.List;

/**
 * Steps for create_account.feature.
 * A new account uses a fresh mail.tm inbox ("a new temporary email"), and the OTP is read from that inbox.
 * "<test account email>" in the feature means the existing account from credentials.properties.
 */
public class CreateAccountSteps {

    private static final String OTP_MAIL_SUBJECT = "verification code";
    private static final int OTP_WAIT_SECONDS = 90;
    // Onboarding answers, one per question (1/4 … 4/4)
    private static final List<String> ONBOARDING_ANSWERS =
            List.of("Engineering / IT", "Technology", "Meeting Notes & Summaries", "Google");

    private CreateAccountPage page;
    private TempMail inbox;
    private String fullName;

    private CreateAccountPage page() {
        if (page == null) {
            page = new CreateAccountPage();
        }
        return page;
    }

    private String email(String value) {
        if (value.equals("<new temporary email>")) {
            inbox = TempMail.createInbox();
            return inbox.address();
        }
        return value.equals("<test account email>") ? Config.require("loginEmail") : value;
    }

    @Given("I am logged out and on the Create an Account form")
    public void iAmOnTheCreateAccountForm() {
        page().open();
        Assert.assertTrue(page().isFormShown(), "Create an Account form did not open");
    }

    @When("I fill the form with name {string}, email {string}, password {string} and confirm password {string}")
    public void iFillTheForm(String name, String email, String password, String confirm) {
        fullName = name;
        page().fillForm(name, email(email), password, confirm);
    }

    @When("I agree to the Terms and Privacy Policy")
    public void iAgreeToTheTerms() {
        page().tickAgree();
    }

    @When("I tap Sign Up")
    public void iTapSignUp() {
        page().tapSignUp();
    }

    @Then("the Sign Up button is {word}")
    public void theSignUpButtonIs(String state) {
        Assert.assertEquals(page().isSignUpEnabled(), state.equals("enabled"), "Sign Up button should be " + state);
    }

    @Then("the OTP Verification screen opens")
    public void theOtpScreenOpens() {
        Assert.assertTrue(page().isOtpScreenShown(), "OTP Verification screen did not open");
    }

    @When("I enter the 6-digit code from the verification email")
    public void iEnterTheCodeFromTheEmail() {
        Assert.assertNotNull(inbox, "This step needs a sign-up with <new temporary email>");
        page().enterOtp(inbox.waitForOtp(OTP_MAIL_SUBJECT, OTP_WAIT_SECONDS));
    }

    @When("I go through the onboarding choosing Device & Recording and skip the setup steps")
    public void iCompleteOnboarding() {
        Assert.assertTrue(page().isOnboardingShown(), "Onboarding did not start after OTP");
        page().completeOnboarding(ONBOARDING_ANSWERS);
    }

    @Then("I land on Home and My Profile shows the new name and email")
    public void iLandOnHomeAndProfileShowsTheNewAccount() {
        LoginPage home = new LoginPage();
        Assert.assertTrue(home.isLoggedIn(), "Home screen did not open after sign-up");
        String[] nameAndEmail = home.profileNameAndEmail();
        Assert.assertEquals(nameAndEmail[0], fullName, "Name on My Profile");
        Assert.assertEquals(nameAndEmail[1], inbox.address(), "Email on My Profile");
    }

    @Then("I see the sign-up error {string}")
    public void iSeeTheSignUpError(String expected) {
        Assert.assertEquals(page().formError(), expected);
    }

    @Then("I stay on the Create an Account form")
    public void iStayOnTheForm() {
        Assert.assertTrue(page().isFormShown(), "Left the Create an Account form");
    }

    /**
     * Sign-up scenarios log out the test account (and may log in a new one).
     * Log the test account back in so the phone is left ready for other modules.
     * The new account's email is written to the report so it can be found later.
     */
    @After(value = "@create-account", order = 20000)
    public void leaveTheTestAccountLoggedIn(Scenario scenario) {
        if (inbox != null) {
            scenario.log("Account created with temporary email: " + inbox.address());
        }
        if (DriverManager.isStarted()) {
            new LoginPage().ensureTestAccountLoggedIn(Config.require("loginEmail"), Config.require("loginPassword"));
        }
    }
}
