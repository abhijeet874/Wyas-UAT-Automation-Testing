package pages.summary;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Config;
import utils.Log;

import java.util.List;

/**
 * Inside one recording: generate an AI summary, add a custom summary, read the transcript.
 * Every generation costs AI tokens, so scenarios call these as few times as possible.
 * <p>
 * Screen: title (AI renames the recording after the first summary), upper tabs `Summary` / <custom titles> /
 * `Add New`; "Generate Summary" panel with `Auto Generate` / `Custom Generate` and `Generate`;
 * bottom tabs `Summary` / `Files` / `Ask One`. Files → `Transcript` / `Notes`.
 */
public class SummaryPage extends BasePage {

    private static final By GENERATE = AppiumBy.xpath("(//*[@content-desc='Generate'])[last()]");
    private static final By SUMMARY_SECTION = AppiumBy.androidUIAutomator(
            "new UiSelector().textMatches(\"Overview|Action Items|Agenda and Topics\")");
    private static final By COULD_NOT_GENERATE = text("Couldn't Generate Summary");
    private static final By ERROR_REASONS = textStartsWith("This could be because");
    private static final By ERROR_CANCEL = desc("Cancel");
    private static final By ADD_NEW = desc("Add New");
    private static final By NEW_SUMMARY_SHEET = desc("New Summary");
    private static final By SELECT_LANGUAGE = desc("Select Language");
    private static final By FILES_TAB = AppiumBy.xpath("(//android.view.ViewGroup[@content-desc='Files'])[last()]");
    private static final By SUMMARY_BOTTOM_TAB = AppiumBy.xpath("(//android.view.ViewGroup[@content-desc='Summary'])[last()]");
    private static final By TRANSCRIPT_TAB = desc("Transcript");
    private static final By NO_TRANSCRIPT = text("No Transcript Yet");
    /** Order of the language dropdown, top to bottom (the options are not in the page source). */
    private static final List<String> LANGUAGES = List.of("English", "Hindi", "Spanish", "French", "German");

    /** Opens a recording from Home by the start of its card label. */
    public SummaryPage openRecording(String labelStart) {
        By cardLocator = AppiumBy.androidUIAutomator(
                "new UiSelector().clickable(true).descriptionStartsWith(\"" + labelStart + "\")");
        // The "One last step" sheet can slide in just after tap() checked for it and swallows the first tap
        for (int attempt = 1; attempt <= 3; attempt++) {
            tap(cardLocator);
            if (appears(ADD_NEW, attempt == 3 ? 15 : 5)) {
                return this;
            }
            Log.info("The recording " + labelStart + " did not open (attempt " + attempt + "), trying again");
        }
        throw new IllegalStateException("The recording " + labelStart + " did not open. On screen: "
                + describeScreen());
    }

    /** The recording's title at the top (the file name before the first summary, an AI title after). */
    public String title() {
        // The title is the text just before the "13 Oct 26 | 5:24 PM" line
        return waitForVisible(AppiumBy.xpath(
                "//android.widget.TextView[contains(@text,' | ')]/preceding::android.widget.TextView[1]")).getText();
    }

    // ---- Generating ----

    /** Taps Generate with "Auto Generate" (the default choice). */
    public void generateAutoSummary() {
        Log.info("Generating an Auto summary (uses AI tokens)");
        tap(desc("Auto Generate"));
        tap(GENERATE);
    }

    public enum Result { SUMMARY, COULD_NOT_GENERATE }

    /** Waits for the summary (or the "Couldn't Generate Summary" pop-up) and says which one appeared. */
    public Result waitForGenerationResult(int seconds) {
        long start = System.currentTimeMillis();
        By shown = waitForFirstOf(seconds, SUMMARY_SECTION, COULD_NOT_GENERATE);
        Log.info((shown == COULD_NOT_GENERATE ? "\"Couldn't Generate Summary\"" : "Summary ready") + " after "
                + (System.currentTimeMillis() - start) / 1000 + " s");
        return shown == COULD_NOT_GENERATE ? Result.COULD_NOT_GENERATE : Result.SUMMARY;
    }

    /** All visible text of the open summary tab, joined (for keyword checks). */
    public String visibleText() {
        for (int attempt = 1; ; attempt++) {
            try {
                StringBuilder all = new StringBuilder();
                for (WebElement e : driver.findElements(AppiumBy.xpath(
                        "//android.widget.TextView[@package='" + Config.get("appPackage") + "']"))) {
                    all.append(e.getText()).append('\n');
                }
                return all.toString();
            } catch (org.openqa.selenium.StaleElementReferenceException e) {
                if (attempt == 3) {
                    throw e;
                }
                pause(1000);
            }
        }
    }

    public String couldNotGenerateReasons() {
        return waitForVisible(ERROR_REASONS).getText();
    }

    public void closeCouldNotGenerate() {
        tap(ERROR_CANCEL);
        disappears(COULD_NOT_GENERATE, 10);
    }

    public boolean isGenerateStillOffered() {
        return appears(GENERATE, 10);
    }

    // ---- Add New (custom summary) ----

    /**
     * Add New → "New Summary" sheet: title, language, instruction → Generate. Uses AI tokens.
     * The keyboard is left open on purpose: hiding it sends Back, which closes the sheet.
     */
    public void addCustomSummary(String title, String language, String instruction) {
        Log.info("Adding a custom summary '" + title + "' (" + language + "): " + instruction + " (uses AI tokens)");
        tap(ADD_NEW);
        if (!appears(NEW_SUMMARY_SHEET, 10)) {
            throw new IllegalStateException("The New Summary sheet did not open. On screen: " + describeScreen());
        }
        List<WebElement> fields = driver.findElements(className("android.widget.EditText"));
        fields.get(0).sendKeys(title);
        chooseLanguage(language);
        driver.findElements(className("android.widget.EditText")).get(1).sendKeys(instruction);
        tap(GENERATE);
    }

    /** The dropdown's options are not in the page source, so the option is tapped by its row position. */
    private void chooseLanguage(String language) {
        int index = LANGUAGES.indexOf(language);
        if (index < 0) {
            throw new IllegalArgumentException("Unknown language " + language + "; the app offers " + LANGUAGES);
        }
        WebElement field = waitForVisible(SELECT_LANGUAGE);
        Rectangle box = field.getRect();
        field.click();
        pause(1500);
        int x = box.x + box.width / 2;
        int y = box.y + box.height + (int) (box.height * (index + 0.55));
        driver.executeScript("mobile: clickGesture", java.util.Map.of("x", x, "y", y));
        if (!appears(desc(language), 5)) {
            throw new IllegalStateException("Could not choose the language " + language + " in New Summary. "
                    + "On screen: " + describeScreen());
        }
    }

    /** True when an upper tab with this title exists (a custom summary). */
    public boolean hasSummaryTab(String title) {
        return appears(desc(title), 60);
    }

    public void openSummaryTab(String title) {
        tap(desc(title));
        appears(SUMMARY_SECTION, 5);
        pause(1500);
    }

    // ---- Transcript ----

    /** Files → Transcript, and returns the transcript text ("" when "No Transcript Yet"). */
    public String transcriptText() {
        tap(FILES_TAB);
        tap(TRANSCRIPT_TAB);
        pause(2000);
        if (isVisible(NO_TRANSCRIPT)) {
            return "";
        }
        String text = visibleText();
        tap(SUMMARY_BOTTOM_TAB);
        return text;
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
