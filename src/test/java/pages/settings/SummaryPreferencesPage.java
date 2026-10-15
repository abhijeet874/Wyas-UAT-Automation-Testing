package pages.settings;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import pages.login.LoginPage;
import utils.Log;

/**
 * My Profile → Preferences → Summary Preferences → "Auto Generate Summary" switch
 * ("Automatically create a summary after every recording or upload"). The switch's `checked` attribute is reliable.
 */
public class SummaryPreferencesPage extends BasePage {

    private static final By PREFERENCES = desc("Preferences");
    private static final By SUMMARY_PREFERENCES = desc("Summary Preferences");
    private static final By AUTO_GENERATE_LABEL = text("Auto Generate Summary");
    private static final By SWITCH = className("android.widget.Switch");
    private static final By HOME_TAB = desc("Home");

    /** From Home: avatar → My Profile → Preferences → Summary Preferences. */
    public SummaryPreferencesPage open() {
        new LoginPage().openProfile();
        tap(PREFERENCES);
        tap(SUMMARY_PREFERENCES);
        if (!appears(AUTO_GENERATE_LABEL, 10)) {
            throw new IllegalStateException("Summary Preferences did not open. On screen: " + describeScreen());
        }
        return this;
    }

    public boolean isAutoGenerateOn() {
        return Boolean.parseBoolean(waitForVisible(SWITCH).getAttribute("checked"));
    }

    public void setAutoGenerate(boolean on) {
        WebElement toggle = waitForVisible(SWITCH);
        if (Boolean.parseBoolean(toggle.getAttribute("checked")) != on) {
            Log.info("Turning Auto Generate Summary " + (on ? "ON" : "OFF"));
            toggle.click();
            pause(1500);
        }
        if (isAutoGenerateOn() != on) {
            throw new IllegalStateException("The Auto Generate Summary switch did not turn " + (on ? "on" : "off"));
        }
    }

    /** Back from Summary Preferences → Preferences → My Profile → Home. */
    public void backToHome() {
        for (int i = 0; i < 4 && !isVisible(HOME_TAB); i++) {
            driver.navigate().back();
            appears(HOME_TAB, 2);
        }
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
