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
        // Home has its own "Search recordings" box since app 1.0.8, so the Ask One screen is recognised by its
        // own "Ask anything" box
        By askBox = AppiumBy.xpath("//android.widget.EditText[@content-desc='Ask anything' or @text='Ask anything' "
                + "or @hint='Ask anything'] | //*[@content-desc='How can I assist you today']");
        for (int attempt = 0; attempt < 3 && !isVisible(askBox); attempt++) {
            tap(ASK_ONE_TAB);
            appears(askBox, 5);
        }
        if (!appears(askBox, 5)) {
            throw new IllegalStateException("The Ask One tab did not open. On screen: " + describeScreen());
        }
        dismissTipIfShown();
    }

    /** The send button: the rightmost small unlabeled button just under the input. */
    protected WebElement sendButton() {
        // labelled "Send" since app 1.0.8
        if (appears(desc("Send"), 3)) {
            return driver.findElement(desc("Send"));
        }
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

    /** The new-chat greeting of app 1.0.8, e.g. "Good afternoon,\nAutomation., I know your recordings…". */
    public boolean isGreetingShown() {
        return appears(AppiumBy.xpath("//*[starts-with(@content-desc,'Good ') or starts-with(@text,'Good ')]"), 5);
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
