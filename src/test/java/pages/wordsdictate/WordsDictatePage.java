package pages.wordsdictate;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import pages.BasePage;
import utils.Log;
import utils.Speech;

import java.util.List;
import java.util.Map;

/**
 * Words → `+` → "Dictate with WYAS" (app 2.0.0, explored 2026-12-04; it was "Dictate with TellOne" in 1.0.8):
 * EditText "Dictated text", Switch "Clean up filler words" (on), style chip (Formal), `Copy`, mic `Start dictation`.
 * Speaking is automated through the PC speakers: the phone listens ("Listening… tap to finish", with a Cancel
 * button), and ~3 s after the second tap on the mic the cleaned-up text is in the box and a History entry exists.
 * While it listens the screen tree is stale (no "Listening" label, mic still "Start dictation"), so the mic is
 * tapped by its remembered position.
 */
public class WordsDictatePage extends BasePage {

    private static final By TITLE = text("Dictate with WYAS");
    private static final By BOX = AppiumBy.xpath("//android.widget.EditText[@content-desc='Dictated text']");
    private static final By MIC = desc("Start dictation");
    private static final String PLACEHOLDER = "Tap the mic and start speaking";
    private org.openqa.selenium.Rectangle micSpot;

    /** From the Words tab: the floating `+` (labelled "Dictate"). */
    public void openWithPlus() {
        tap(desc("Dictate"));
        if (!appears(TITLE, 10)) {
            throw new IllegalStateException("The Dictate screen did not open. On screen: " + describeScreen());
        }
    }

    public void startListening() {
        micSpot = waitForVisible(MIC).getRect();
        Log.info("Dictate: tapping the mic");
        tap(MIC);
        pause(2500);
    }

    public void speak(List<String> phrases) {
        Speech.say(String.join(" ", phrases));
        pause(2500); // stopping sooner cut off the last words
    }

    public void stopListening() {
        Log.info("Dictate: tapping the mic again to stop");
        driver.executeScript("mobile: clickGesture",
                Map.of("x", micSpot.x + micSpot.width / 2, "y", micSpot.y + micSpot.height / 2));
    }

    /** Waits for the transcript to appear in the box and returns it (the placeholder does not count). */
    public String dictatedText() {
        long end = System.currentTimeMillis() + 40_000;
        while (System.currentTimeMillis() < end) {
            try {
                String text = waitForVisible(BOX).getText();
                if (text != null && !text.isBlank() && !text.startsWith(PLACEHOLDER)) {
                    Log.info("Dictated text: " + text);
                    return text.trim();
                }
            } catch (org.openqa.selenium.StaleElementReferenceException settling) {
                // the box is redrawn while the text arrives: look again
            }
            pause(1000);
        }
        throw new IllegalStateException("Nothing was transcribed after speaking. Is the PC volume up and the phone "
                + "near the PC speakers? On screen: " + describeScreen());
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
