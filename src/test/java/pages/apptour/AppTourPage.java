package pages.apptour;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * The Home app tour, shown once per account (so tests use a brand-new account). Explored 2026-10-16: 9 cards, each
 * a title + text with `Skip →` and `Continue →` (the last one `Finish →`): Your device, Pending imports,
 * Pending generation, All recordings, Filter, Folders, Record, Search, AskOne. After Finish or Skip no card is left.
 * NOTE: BasePage.tap() skips tour cards by itself, so this page clicks the tour buttons directly.
 */
public class AppTourPage extends BasePage {

    private static final By SKIP = desc("Skip →");
    private static final By CONTINUE = desc("Continue →");
    private static final By FINISH = desc("Finish →");
    private static final By HOME_TAB = desc("Home");
    private static final int MAX_STEPS = 30;

    public boolean isTourCardShown(int seconds) {
        try {
            waitForFirstOf(seconds, CONTINUE, FINISH, SKIP);
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    /** Title of the card on screen: the text just before its text line (the two texts before `Skip →`). */
    public String cardTitle() {
        List<WebElement> before = driver.findElements(AppiumBy.xpath(
                "//android.view.ViewGroup[@content-desc='Skip →']/preceding::android.widget.TextView"));
        return before.size() >= 2 ? before.get(before.size() - 2).getText() : "?";
    }

    /** Taps Continue on every card and Finish on the last; returns the titles of the cards seen, in order. */
    public List<String> continueThroughAllSteps() {
        List<String> titles = new ArrayList<>();
        for (int step = 1; step <= MAX_STEPS; step++) {
            if (!isTourCardShown(5)) {
                throw new IllegalStateException("The tour card disappeared without Finish after " + titles.size()
                        + " step(s): " + titles + ". On screen: " + describeScreen());
            }
            String title = cardTitle();
            titles.add(title);
            if (isVisible(FINISH)) {
                Log.info("Tour step " + step + ": " + title + " → Finish");
                driver.findElement(FINISH).click();
                return titles;
            }
            Log.info("Tour step " + step + ": " + title + " → Continue");
            driver.findElement(CONTINUE).click();
            waitForTitleChange(title);
        }
        throw new IllegalStateException("The tour did not reach 'Finish →' within " + MAX_STEPS + " steps: " + titles);
    }

    public String skipTour() {
        String title = cardTitle();
        Log.info("Tour card '" + title + "': Skip");
        driver.findElement(SKIP).click();
        return title;
    }

    private void waitForTitleChange(String previous) {
        long end = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < end) {
            try {
                if (!isVisible(SKIP) || !cardTitle().equals(previous)) {
                    return;
                }
            } catch (org.openqa.selenium.StaleElementReferenceException e) {
                // the card is being replaced
            }
            pause(400);
        }
    }

    public boolean isOnHome() {
        return appears(HOME_TAB, 10);
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
