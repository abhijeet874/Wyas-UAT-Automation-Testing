package pages.askonechat;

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
 * Bottom `Ask One` tab (explored 2026-10-16): "How can I assist you today", EditText "Ask anything", two unlabeled
 * round buttons under it on the right: mic, then send (↑, rightmost). Send is disabled (`enabled=false`) while the box
 * is empty. After sending, the question shows as a bubble and the answer as its own text under it
 * (e.g. "5" for "What is 2 plus 3? Reply with the number only."). Each question costs AI tokens and creates a chat in
 * Chat History titled with the question (cut with "…" after ~45 characters), so tests put a unique tag first.
 * Voice input (mic) is not automated: the phone's mic cannot be fed a test audio reliably (user's decision).
 */
public class AskOneChatPage extends BasePage {

    private static final By ASK_ONE_TAB = desc("Ask One");
    protected static final By INPUT = className("android.widget.EditText");
    private static final List<String> SCREEN_LABELS =
            List.of("Ask anything", "Home", "Folder", "Ask One", "Recording", "Search");

    public void openAskOneTab() {
        for (int attempt = 0; attempt < 3 && !isVisible(INPUT); attempt++) {
            tap(ASK_ONE_TAB);
            appears(INPUT, 5);
        }
        if (!appears(INPUT, 5)) {
            throw new IllegalStateException("The Ask One tab did not open. On screen: " + describeScreen());
        }
        dismissTipIfShown();
    }

    /** The send button: the rightmost small unlabeled button just under the input. */
    protected WebElement sendButton() {
        Rectangle box = waitForVisible(INPUT).getRect();
        WebElement send = null;
        for (WebElement e : unlabeledTappables()) {
            Rectangle r = e.getRect();
            boolean small = r.width < box.width / 3;
            boolean underInput = r.y >= box.y && r.y < box.y + box.height + 150;
            if (small && underInput && (send == null || r.x > send.getRect().x)) {
                send = e;
            }
        }
        if (send == null) {
            throw new IllegalStateException("No send button under the Ask One input. On screen: " + describeScreen());
        }
        return send;
    }

    public boolean isSendEnabled() {
        return Boolean.parseBoolean(sendButton().getAttribute("enabled"));
    }

    public void typeInBox(String text) {
        WebElement box = waitForVisible(INPUT);
        box.clear();
        if (!text.isEmpty()) {
            box.sendKeys(text);
        }
        pause(800);
    }

    public void ask(String question) {
        Log.info("Ask One: " + question + " (uses AI tokens)");
        typeInBox(question);
        tapCentre(sendButton());
    }

    /** Waits for the answer: the texts after the question bubble, once they stop changing ("" if none came). */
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
            if (!now.isEmpty() && now.equals(last)) {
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
        for (WebElement e : driver.findElements(AppiumBy.xpath(
                "//android.widget.TextView[@package='" + Config.get("appPackage") + "']"))) {
            String t = e.getText();
            if (t == null || t.isBlank()) {
                continue;
            }
            if (t.trim().equals(question.trim())) {
                afterQuestion = true;
                continue;
            }
            if (afterQuestion && SCREEN_LABELS.contains(t.trim())) {
                break;
            }
            if (afterQuestion) {
                texts.add(t.trim());
            }
        }
        return texts;
    }

    public boolean isOnScreen(String text) {
        return isVisible(AppiumBy.xpath("//android.widget.TextView[@text=" + xpathLiteral(text) + "]"));
    }

    public boolean isTextContainingShown(String part) {
        return isVisible(AppiumBy.xpath("//android.widget.TextView[contains(@text," + xpathLiteral(part) + ")]"));
    }

    public boolean isAskBoxShown() {
        return appears(INPUT, 5);
    }

    protected static String xpathLiteral(String s) {
        return s.contains("'") ? "\"" + s + "\"" : "'" + s + "'";
    }

    protected static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
