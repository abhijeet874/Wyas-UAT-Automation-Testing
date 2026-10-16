package pages.signuplinks;

import pages.BasePage;
import pages.createaccount.CreateAccountPage;
import utils.Log;

/**
 * The two links on the Create an Account form ("I Agree to the Terms and Conditions & Privacy Policy").
 * Each opens in a browser outside the app (Chrome on the test phone; Chrome may first show its own welcome screen).
 */
public class SignupLinksPage extends BasePage {

    /** Logs out if needed and opens the Create an Account form. */
    public SignupLinksPage openForm() {
        new CreateAccountPage().open();
        return this;
    }

    /** Taps "Terms and Conditions" or "Privacy Policy" and waits up to 15 s for another app to come to the front. */
    public String tapLinkAndGetOpenedApp(String link) {
        Log.info("Tapping the '" + link + "' link");
        tap(desc(link));
        long end = System.currentTimeMillis() + 15_000;
        while (System.currentTimeMillis() < end && isAppInFront()) {
            sleep(500);
        }
        String opened = frontApp();
        Log.info("Opened in: " + opened);
        return opened;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
