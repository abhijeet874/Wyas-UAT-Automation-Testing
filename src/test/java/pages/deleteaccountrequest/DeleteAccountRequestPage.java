package pages.deleteaccountrequest;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import pages.login.LoginPage;
import utils.Config;
import utils.Log;

/**
 * My Profile → `Account Management` → `Delete Account` → pop-up "Delete Account?" (Reason (optional), `Cancel`,
 * `Confirm`). After Confirm: pop-up "Check your email — Tap the confirmation link we sent to …" with `✕`.
 * Confirm only REQUESTS deletion: an email (from no-reply@brahmaverse.ai, "Action Required: Confirm your
 * account deletion request") carries the link that really deletes the account after 30 days. Tests never open it.
 * SAFETY: this page refuses to confirm unless My Profile shows the expected temporary email, never the test account.
 */
public class DeleteAccountRequestPage extends BasePage {

    private static final By ACCOUNT_MANAGEMENT = desc("Account Management");
    private static final By DELETE_ACCOUNT = desc("Delete Account");
    private static final By DELETE_DIALOG = text("Delete Account?");
    private static final By REASON = className("android.widget.EditText");
    private static final By CONFIRM = desc("Confirm");
    private static final By CANCEL = desc("Cancel");

    /** Opens the "Delete Account?" pop-up, after checking that the logged-in account is {@code expectedEmail}. */
    public void openDeleteDialogFor(String expectedEmail) {
        LoginPage login = new LoginPage();
        String shown = login.profileNameAndEmail()[1].trim();
        String testAccount = Config.require("loginEmail");
        if (!shown.equalsIgnoreCase(expectedEmail) || shown.equalsIgnoreCase(testAccount)) {
            throw new IllegalStateException("SAFETY STOP: My Profile shows '" + shown + "', expected the temporary account '"
                    + expectedEmail + "'. Account deletion is never requested for any other account.");
        }
        Log.info("Logged in as the temporary account " + shown + ": opening Account Management → Delete Account");
        // A brand-new account's My Profile shows a "Your plan" tip that is not in the page source and swallows taps:
        // tap again (plain tap at the centre) until Account Management really opened
        for (int attempt = 0; attempt < 4 && !isVisible(DELETE_ACCOUNT); attempt++) {
            dismissTipIfShown();
            if (attempt == 0) {
                tap(ACCOUNT_MANAGEMENT);
            } else if (isVisible(ACCOUNT_MANAGEMENT)) {
                Log.info("Account Management did not open, tapping it again");
                tapCentre(driver.findElement(ACCOUNT_MANAGEMENT));
            }
            appears(DELETE_ACCOUNT, 5);
        }
        tap(DELETE_ACCOUNT);
        if (!appears(DELETE_DIALOG, 10)) {
            throw new IllegalStateException("The 'Delete Account?' pop-up did not open. On screen: " + describeScreen());
        }
    }

    public void enterReason(String reason) {
        WebElement box = waitForVisible(REASON);
        box.sendKeys(reason);
    }

    /** Taps Confirm and returns what the screen shows a few seconds later (for the report). */
    public String confirm() {
        Log.info("Delete Account?: Confirm (only sends the request email)");
        tap(CONFIRM);
        disappears(DELETE_DIALOG, 15);
        pause(3000);
        String screen = describeScreen();
        Log.info("After Confirm the app shows: " + screen);
        return screen;
    }

    public boolean isCheckYourEmailShown() {
        return appears(text("Check your email"), 10);
    }

    public void cancel() {
        tap(CANCEL);
        disappears(DELETE_DIALOG, 10);
    }

    public boolean isDialogOpen() {
        return appears(DELETE_DIALOG, 3);
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
