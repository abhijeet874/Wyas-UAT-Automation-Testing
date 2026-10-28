package pages.pendinggeneration;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * Home → "Pending Generation" card → "Pending generation" list: `Generate All`, "<n> files waiting", cards
 * "<name>, <length>, <time>, Tap to Generate". Tapping a card starts its summary ("Summarizing...") and removes it
 * from the list; then a pop-up "Summary Generated — A summary has been generated for <n> recording(s)." with `Got it`.
 * Every generation uses AI tokens.
 */
public class PendingGenerationPage extends BasePage {

    private static final By CARD = descStartsWith("Pending Generation, ");
    private static final By GENERATE_ALL = desc("Generate All");
    private static final By WAITING_CARDS = AppiumBy.androidUIAutomator(
            // "<name>, <length>, <time>, Tap to Generate" (before 1.0.8) or a plain recording card
            // "<name>, Note · 3:26 PM, 29 sec" (1.0.8); a card being summarised starts with "Summarizing..."
            "new UiSelector().clickable(true).descriptionMatches(\"^(?!Summarizing).*(, Tap to Generate|sec|min)$\")");
    private static final By SUMMARY_GENERATED = text("Summary Generated");
    private static final By GENERATED_FOR = textStartsWith("A summary has been generated for");
    private static final By GOT_IT = desc("Got it");
    private static final By ALL_CAUGHT_UP = text("All Caught Up!");
    private static final By COULD_NOT = text("Couldn't Generate Summary");
    // Something happened after Generate All: a card is summarising, or a result pop-up came up
    private static final By STARTED = AppiumBy.androidUIAutomator(
            "new UiSelector().textMatches(\"Summarizing.*|Summary Generated|Couldn't Generate Summary\")");

    public void openList() {
        tap(CARD);
        // An empty list shows "All Caught Up!" instead of Generate All
        if (!appears(GENERATE_ALL, 15) && !isVisible(ALL_CAUGHT_UP)) {
            throw new IllegalStateException("The Pending generation list did not open. On screen: " + describeScreen());
        }
    }

    /** Labels of every card waiting for a summary. */
    public List<String> waitingLabels() {
        if (isVisible(ALL_CAUGHT_UP)) {
            return new ArrayList<>();
        }
        appears(WAITING_CARDS, 5);
        List<String> labels = new ArrayList<>();
        for (WebElement e : driver.findElements(WAITING_CARDS)) {
            labels.add(e.getAttribute("content-desc"));
        }
        return labels;
    }

    public boolean isWaiting(String name) {
        return waitingLabels().stream().anyMatch(l -> l.startsWith(name + ", "));
    }

    public void tapToGenerate(String name) {
        Log.info("Tap to Generate on " + name + " (uses AI tokens)");
        tap(AppiumBy.xpath("//android.view.ViewGroup[starts-with(@content-desc,'" + name + ", ')]"));
    }

    public void generateAll() {
        Log.info("Generate All (uses AI tokens for every waiting recording)");
        tap(GENERATE_ALL);
        // The button sometimes ignores an element click: if nothing starts within 6 s, tap its centre
        if (!appears(STARTED, 6) && isVisible(GENERATE_ALL)) {
            Log.info("Generate All did not start, tapping it again");
            tapCentre(driver.findElement(GENERATE_ALL));
        }
    }

    /** Waits for "Summary Generated" and returns its line, e.g. "A summary has been generated for 1 recording." */
    public String waitForSummaryGenerated(int seconds) {
        By result;
        try {
            result = waitForFirstOf(seconds, SUMMARY_GENERATED, COULD_NOT);
        } catch (org.openqa.selenium.TimeoutException e) {
            throw new IllegalStateException("No result pop-up within " + seconds + " s after generating. On screen: "
                    + describeScreen());
        }
        if (result == COULD_NOT) {
            String reasons = describeScreen();
            Log.info("\"Couldn't Generate Summary\" (unclear audio?): " + reasons);
            tap(desc("Cancel"));
            return "Couldn't Generate Summary";
        }
        String line = waitForVisible(GENERATED_FOR).getText();
        Log.info(line);
        tap(GOT_IT);
        return line;
    }
}
