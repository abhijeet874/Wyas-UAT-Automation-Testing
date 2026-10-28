package pages.summarycustom;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import pages.BasePage;
import utils.Log;

/**
 * Custom summaries inside one recording (explored 2026-10-16). Every generation costs AI tokens.
 * - Generate panel → `Custom Generate` adds `Select Language` (options English / Hindi / Spanish / French / German,
 *   labelled here, unlike the Add New sheet) and an EditText "Write Your Prompt" → `Generate` → "Generating summary…".
 *   `Generate` stays disabled until a prompt is written.
 *   Seen 2026-10-16: with Hindi + a prompt the result was the usual English Auto summary (possible app bug).
 * - `Add New` does nothing until the recording has a first summary.
 * - `Add New` sheet with Hindi gives a Devanagari summary in a new upper tab (pages.summary.SummaryPage.addCustomSummary).
 * - "Couldn't Generate Summary" pop-up → `Try Again` starts a new attempt.
 */
public class SummaryCustomPage extends BasePage {

    private static final By CUSTOM_GENERATE = desc("Custom Generate");
    private static final By SELECT_LANGUAGE = desc("Select Language");
    private static final By PROMPT = className("android.widget.EditText");
    private static final By GENERATE = AppiumBy.xpath("(//*[@content-desc='Generate'])[last()]");
    private static final By GENERATING = textStartsWith("Generating summary");
    private static final By COULD_NOT_GENERATE = text("Couldn't Generate Summary");
    /** Any longer text = a summary paragraph or bullet (the app's own labels are short). */
    private static final By SUMMARY_TEXT = AppiumBy.xpath("//android.widget.TextView[string-length(@text) > 40]");
    private static final By TRY_AGAIN = desc("Try Again");
    private static final By DEVANAGARI_TEXT = AppiumBy.androidUIAutomator(
            "new UiSelector().textMatches(\"(?s).*[\\u0900-\\u097F].*\")");

    /** Generate panel: Custom Generate → language → prompt (optional) → Generate. Uses AI tokens. */
    public void customGenerate(String language, String prompt) {
        Log.info("Custom Generate in " + language + (prompt.isEmpty() ? "" : " with the prompt '" + prompt + "'")
                + " (uses AI tokens)");
        tap(CUSTOM_GENERATE);
        tap(SELECT_LANGUAGE);
        tap(desc(language));
        if (!appears(desc(language), 5) || isVisible(SELECT_LANGUAGE)) {
            throw new IllegalStateException("Could not choose " + language + ". On screen: " + describeScreen());
        }
        if (!prompt.isEmpty()) {
            waitForVisible(PROMPT).sendKeys(prompt);
        }
        tap(GENERATE);
    }

    /** Waits for "Generating summary…" to finish; true when a result is shown, false on "Couldn't Generate Summary". */
    public boolean waitForGenerationToFinish(int seconds) {
        if (!appears(GENERATING, 15) && isVisible(GENERATE) && !isVisible(COULD_NOT_GENERATE)) {
            throw new IllegalStateException("Generate did nothing (no 'Generating summary…'; is it disabled?). "
                    + "On screen: " + describeScreen());
        }
        long end = System.currentTimeMillis() + seconds * 1000L;
        while (System.currentTimeMillis() < end) {
            if (isVisible(COULD_NOT_GENERATE)) {
                Log.info("The app says: Couldn't Generate Summary");
                return false;
            }
            // finished = the panel is gone and summary text is on screen (app 1.0.8 renders the text a moment later)
            if (!isVisible(GENERATING) && !isVisible(GENERATE) && isVisible(SUMMARY_TEXT)) {
                Log.info("Generation finished");
                return true;
            }
            pause(2000);
        }
        throw new IllegalStateException("The summary was still generating after " + seconds + " s. On screen: "
                + describeScreen());
    }

    /** Waits until text in Devanagari script (Hindi) is on screen. */
    public boolean showsHindi(int seconds) {
        return appears(DEVANAGARI_TEXT, seconds);
    }

    /** Share of letters on screen that are Devanagari (0–100), ignoring the app's own English labels. */
    public static int hindiPercent(String text) {
        int letters = 0;
        int hindi = 0;
        for (char c : text.toCharArray()) {
            if (Character.isLetter(c)) {
                letters++;
                if (c >= 'ऀ' && c <= 'ॿ') {
                    hindi++;
                }
            }
        }
        return letters == 0 ? 0 : hindi * 100 / letters;
    }

    public boolean isCouldNotGenerateShown(int seconds) {
        return appears(COULD_NOT_GENERATE, seconds);
    }

    /** "Couldn't Generate Summary" → Try Again; true when a new attempt ("Generating summary…") starts. */
    public boolean tryAgain() {
        Log.info("Tapping Try Again (uses AI tokens)");
        tap(TRY_AGAIN);
        return appears(GENERATING, 15) || isCouldNotGenerateShown(15);
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
