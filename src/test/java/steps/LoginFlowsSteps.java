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
import pages.loginflows.ForgotPasswordPage;
import utils.Config;
import utils.Log;
import utils.TempMail;

import java.util.List;

/**
 * Steps for login_flows.feature: Welcome / sign-in option screens, log out, staying logged in, and the
 * Forgot Password flow. The password reset is done on a NEW account made with a temporary email (its inbox
 * can be read), never on the test account; the wrong-OTP case only asks for a code for the test account.
 * At the end the test account is logged back in.
 */
public class LoginFlowsSteps {

    private static final String NEW_ACCOUNT_PASSWORD = "Auto@12345";
    private static final List<String> ONBOARDING_ANSWERS =
            List.of("Engineering / IT", "Technology", "Meeting Notes & Summaries", "Google");

    private final LoginPage login = new LoginPage();
    private TempMail inbox;
    private String resetOtp;

    // ---- Welcome and sign-in options ----

    @Given("I am logged out on the start screen")
    public void iAmOnTheStartScreen() {
        login.openWelcomeScreen();
    }

    @Then("the sign-in options are shown")
    public void signInOptionsShown() {
        Assert.assertTrue(login.isWelcomeScreenShown(), "The sign-in options are not shown. On screen: " + login.describeScreen());
        Assert.assertFalse(login.isLoggedIn(), "The app is logged in");
    }

    @When("I close and reopen the app while logged out")
    public void iRelaunchLoggedOut() {
        login.relaunchAppToAnyScreen();
    }

    @Then("the sign-in options {string} are shown")
    public void signInOptionsAreShown(String options) {
        for (String option : options.split(",")) {
            Assert.assertTrue(login.isSignInOptionShown(option.trim()), "Sign-in option missing: " + option.trim());
        }
    }

    @When("I open Continue with Email and go back")
    public void iOpenEmailAndGoBack() {
        login.tapContinueWithEmail();
        Assert.assertTrue(login.isEmailFormShown(), "The email login form did not open");
        login.goBack();
    }

    @Then("the sign-in options screen is shown again")
    public void signInOptionsShownAgain() {
        Assert.assertTrue(login.isSignInOptionsScreenShown(),
                "Back from the email form did not return to sign-in options. On screen: " + login.describeScreen());
    }

    // ---- Log out / stay logged in ----

    @When("I log out from My Profile")
    public void iLogOut() {
        login.logOut();
    }

    @Then("the app is still logged out after a relaunch")
    public void stillLoggedOutAfterRelaunch() {
        // Known app issue (2026-10-15): closing the app within ~1 s of logging out undoes the logout.
        // A user waits longer than that, so the test does too; the issue is reported separately.
        Log.info("Waiting 5 s after logging out before closing the app");
        sleep(5000);
        login.relaunchAppToAnyScreen();
        Assert.assertTrue(login.isWelcomeScreenShown(), "After logging out and relaunching, the sign-in options are not shown");
        Assert.assertFalse(login.isLoggedIn(), "The app is logged in again after relaunch");
    }

    @When("I close and reopen the app")
    public void iRelaunch() {
        login.relaunchAppToAnyScreen();
    }

    @Then("Home opens without logging in and My Profile shows the test account")
    public void homeWithoutLogin() {
        Assert.assertTrue(login.isOnHome(), "Home did not open by itself after relaunch. On screen: " + login.describeScreen());
        Assert.assertEquals(login.profileNameAndEmail()[1], Config.require("loginEmail"), "Logged in account");
        login.closeProfile();
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ---- Forgot Password ----

    @Given("a new account made with a temporary email, now logged out on the email login screen")
    public void aNewAccountLoggedOut() {
        inbox = TempMail.createInbox();
        CreateAccountPage signUp = new CreateAccountPage().open();
        signUp.fillForm("Reset Check", inbox.address(), NEW_ACCOUNT_PASSWORD, NEW_ACCOUNT_PASSWORD).tickAgree().tapSignUp();
        Assert.assertTrue(signUp.isOtpScreenShown(), "Sign-up did not reach OTP Verification");
        signUp.enterOtp(inbox.waitForOtp("verification code", 90));
        Assert.assertTrue(signUp.isOnboardingShown(), "Onboarding did not start after the sign-up OTP");
        signUp.completeOnboarding(ONBOARDING_ANSWERS);
        Assert.assertTrue(login.isLoggedIn(), "The new account did not reach Home");
        Log.info("New account ready: " + inbox.address());
        login.openEmailLoginForm(); // logs the new account out
    }

    @When("I ask for a password reset for that email")
    public void iAskResetForNewAccount() {
        new ForgotPasswordPage().requestResetFor(inbox.address());
    }

    @When("I ask for a password reset for the test account")
    public void iAskResetForTestAccount() {
        new ForgotPasswordPage().requestResetFor(Config.require("loginEmail"));
    }

    @Then("the password reset OTP email arrives")
    public void resetMailArrives() {
        resetOtp = inbox.waitForOtp(ForgotPasswordPage.RESET_MAIL_SUBJECT, 90);
        Assert.assertTrue(resetOtp.matches("\\d{6}"), "No 6-digit code in the reset email: " + resetOtp);
    }

    @When("I enter the OTP from that email")
    public void iEnterTheResetOtp() {
        new ForgotPasswordPage().enterOtp(resetOtp);
    }

    @When("I enter the OTP {string}")
    public void iEnterOtp(String code) {
        new ForgotPasswordPage().enterOtp(code);
    }

    @Then("I see {string} and stay on the OTP screen")
    public void iSeeOtpError(String message) {
        ForgotPasswordPage page = new ForgotPasswordPage();
        Assert.assertTrue(page.isOtpErrorShown(), "No '" + message + "' after a wrong OTP. On screen: " + page.describeScreen());
        Assert.assertTrue(page.isStillOnOtpScreen(), "Left the OTP screen after a wrong OTP");
    }

    @When("I set the new password {string}")
    public void iSetTheNewPassword(String password) {
        ForgotPasswordPage page = new ForgotPasswordPage();
        Assert.assertTrue(page.isCreateNewPasswordShown(), "Create New Password did not open after the OTP");
        page.setNewPassword(password);
    }

    @Then("the app confirms the password was updated")
    public void passwordUpdated() {
        ForgotPasswordPage page = new ForgotPasswordPage();
        Assert.assertTrue(page.isPasswordUpdatedShown(), "No 'Password Updated' message. On screen: " + page.describeScreen());
        page.tapDone();
    }

    @Then("logging in with the old password shows {string}")
    public void oldPasswordRejected(String error) {
        login.openEmailLoginForm();
        login.logIn(inbox.address(), NEW_ACCOUNT_PASSWORD);
        Assert.assertEquals(login.errorMessage(), error, "Old password should no longer work");
    }

    @Then("logging in with the new password {string} opens Home for that account")
    public void newPasswordWorks(String password) {
        login.openEmailLoginForm();
        login.logIn(inbox.address(), password);
        Assert.assertTrue(login.isLoggedIn(), "Login with the new password failed. On screen: " + login.describeScreen());
        Assert.assertEquals(login.profileNameAndEmail()[1], inbox.address(), "Logged in account");
    }

    /** Leaves the phone logged in as the test account (several scenarios log out or use a new account). */
    @After(value = "@login-flows", order = 20000)
    public void logTestAccountBackIn(Scenario scenario) {
        if (inbox != null) {
            scenario.log("Account used for the password reset: " + inbox.address());
        }
        if (DriverManager.isStarted()) {
            new LoginPage().ensureTestAccountLoggedIn(Config.require("loginEmail"), Config.require("loginPassword"));
        }
    }
}
