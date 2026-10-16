package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.Scenario;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.createaccount.CreateAccountPage;
import pages.deleteaccountrequest.DeleteAccountRequestPage;
import pages.login.LoginPage;
import utils.Config;
import utils.Log;
import utils.TempMail;

import java.util.List;

/**
 * Steps for delete_account_request.feature. ALWAYS on a brand-new account made with a mail.tm inbox (user's rule:
 * the request email goes to the account's own address, so the test account must never be used). The request is
 * only sent; the confirm link in the email is never opened, so no account is actually deleted.
 * At the end the test account is logged back in.
 */
public class DeleteAccountRequestSteps {

    private static final String NEW_ACCOUNT_PASSWORD = "Auto@12345";
    private static final List<String> ONBOARDING_ANSWERS =
            List.of("Engineering / IT", "Technology", "Meeting Notes & Summaries", "Google");
    private static final int MAIL_WAIT_SECONDS = 120;

    private final DeleteAccountRequestPage page = new DeleteAccountRequestPage();
    private final LoginPage login = new LoginPage();
    private TempMail inbox;
    private TempMail.Mail mail;

    @Given("a new account made with a temporary email is logged in")
    public void aNewAccountIsLoggedIn() {
        inbox = TempMail.createInbox();
        CreateAccountPage signUp = new CreateAccountPage().open();
        signUp.fillForm("Temp Account Check", inbox.address(), NEW_ACCOUNT_PASSWORD, NEW_ACCOUNT_PASSWORD)
                .tickAgree().tapSignUp();
        Assert.assertTrue(signUp.isOtpScreenShown(), "Sign-up did not reach OTP Verification");
        signUp.enterOtp(inbox.waitForOtp("verification code", 90));
        Assert.assertTrue(signUp.isOnboardingShown(), "Onboarding did not start after the sign-up OTP");
        signUp.completeOnboarding(ONBOARDING_ANSWERS);
        Assert.assertTrue(login.isLoggedIn(), "The new account did not reach Home");
        Log.info("New temporary account logged in: " + inbox.address());
    }

    @When("I request account deletion from My Profile with the reason {string}")
    public void iRequestDeletion(String reason) {
        page.openDeleteDialogFor(inbox.address());
        page.enterReason(reason);
        page.confirm();
    }

    @Then("the app says to check the email for the confirmation link")
    public void appSaysCheckEmail() {
        Assert.assertTrue(page.isCheckYourEmailShown(), "No 'Check your email' message after Confirm. On screen: "
                + page.describeScreen());
    }

    @Then("the deletion confirmation email reaches the new account's inbox")
    public void confirmationMailArrives() {
        mail = inbox.waitForMail("account deletion", MAIL_WAIT_SECONDS);
        Assert.assertTrue(mail.subject().toLowerCase().contains("confirm"), "Unexpected subject: " + mail.subject());
    }

    @Then("the email has a confirm link, which the test does not open")
    public void mailHasConfirmLink() {
        Assert.assertTrue(mail.text().contains("delete-account/confirm") || mail.html().contains("delete-account/confirm"),
                "No delete-account/confirm link in the email. Text starts: "
                        + mail.text().substring(0, Math.min(300, mail.text().length())));
        Log.info("Confirm link found in the email; NOT opened (opening it would really delete the account)");
    }

    /** Leaves the phone logged in as the test account. */
    @After(value = "@delete-account-request or @app-tour", order = 20000)
    public void logTestAccountBackIn(Scenario scenario) {
        if (inbox != null) {
            scenario.log("Temporary account used: " + inbox.address());
        }
        if (DriverManager.isStarted()) {
            login.relaunchAppToAnyScreen(); // leave Account Management, which the login helper does not navigate from
            login.ensureTestAccountLoggedIn(Config.require("loginEmail"), Config.require("loginPassword"));
        }
    }
}
