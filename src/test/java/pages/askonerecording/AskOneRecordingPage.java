package pages.askonerecording;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Config;
import utils.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * Ask One inside a recording (explored 2026-10-16): bottom tab `Ask One` → first visit shows the tour
 * "Ask this recording — Get answers drawn straight from this recording." (`Skip →`) → "How can I assist you today",
 * EditText "Ask anything" with two unlabeled round buttons under it on the right: mic, then send (↑, rightmost).
 * After sending, the question shows as a bubble and the answer appears under it as its own text
 * (e.g. "Rahul will fix the refresh bug by Wednesday."). Each question costs AI tokens.
 */
public class AskOneRecordingPage extends BasePage {

    private static final By ASK_ONE_TAB = AppiumBy.xpath("(//android.view.ViewGroup[@content-desc='Ask One'])[last()]");
    private static final By INPUT = className("android.widget.EditText");

    public void openAskOneTab() {
        tap(ASK_ONE_TAB);
        dismissTipIfShown();
        if (!appears(INPUT, 10)) {
            throw new IllegalStateException("The recording's Ask One tab did not open. On screen: " + describeScreen());
        }
        dismissTipIfShown();
    }

    /** Types the question and taps send (the rightmost unlabeled button under the input). */
    public void ask(String question) {
        Log.info("Asking this recording: " + question + " (uses AI tokens)");
        WebElement input = waitForVisible(INPUT);
        input.sendKeys(question);
        // labelled "Send" since app 1.0.8
        if (appears(desc("Send"), 3)) {
            driver.findElement(desc("Send")).click();
            return;
        }
        Rectangle box = input.getRect();
        WebElement send = null;
        for (WebElement e : unlabeledTappables()) {
            Rectangle r = e.getRect();
            boolean small = r.width < box.width / 3;
            boolean nearInput = r.y >= box.y && r.y < box.y + box.height + 150;
            if (small && nearInput && (send == null || r.x > send.getRect().x)) {
                send = e;
            }
        }
        if (send == null) {
            throw new IllegalStateException("No send button under the Ask One input. On screen: " + describeScreen());
        }
        tapCentre(send);
    }

    /**
     * Waits for the answer: the texts shown after the question bubble, once they stop changing.
     * Returns "" if nothing came within the time.
     */
    public String waitForAnswer(String question, int seconds) {
        long end = System.currentTimeMillis() + seconds * 1000L;
        String last = "";
        int stable = 0;
        while (System.currentTimeMillis() < end) {
            String now;
            try {
                now = String.join("\n", textsAfter(question));
            } catch (org.openqa.selenium.StaleElementReferenceException e) {
                now = ""; // the answer is still being written and the screen re-rendered: read again
            }
            // App 1.0.8 also shows suggestion chips (e.g. "Find the call where we talked pricing") under the question:
            // wait for a real answer, a sentence or a longer text, not only chips
            boolean answered = java.util.Arrays.stream(now.split("\n"))
                    .anyMatch(t -> t.trim().matches("(?s).*[.!?]$") || t.trim().length() > 60);
            if (!now.isEmpty() && answered && now.equals(last)) {
                if (++stable >= 2) {
                    Log.info("Answer: " + now);
                    return now;
                }
            } else {
                stable = 0;
            }
            last = now;
            pause(2000);
        }
        return last;
    }

    private List<String> textsAfter(String question) {
        List<String> texts = new ArrayList<>();
        boolean afterQuestion = false;
        // texts at or below the input box are its rotating placeholder ("Find the call where we talked pricing")
        int inputTop = driver.findElements(className("android.widget.EditText")).stream()
                .mapToInt(e -> e.getRect().y).min().orElse(Integer.MAX_VALUE);
        for (WebElement e : driver.findElements(AppiumBy.xpath(
                "//android.widget.TextView[@package='" + Config.get("appPackage") + "']"))) {
            String t = e.getText();
            if (t == null || t.isBlank()) {
                continue;
            }
            if (e.getRect().y >= inputTop - 10) {
                continue;
            }
            if (t.trim().equals(question.trim())) {
                afterQuestion = true;
                continue;
            }
            // stop at the bottom tabs / input hint
            if (afterQuestion && List.of("Ask anything", "Summary", "Files", "Ask One").contains(t.trim())) {
                break;
            }
            if (afterQuestion && !t.matches("^[0-9.]+$")) {
                texts.add(t.trim());
            }
        }
        return texts;
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
