package pages.thoughts;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Log;
import utils.Speech;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bottom `Thoughts` tab (app 1.0.8, explored 2026-10-28; re-checked on 2.0.0 2026-12-04, where the button is
 * `Add thought`): "N items", EditText "Search thoughts", empty message
 * "No thoughts yet. Capture one and Rethink it any way you like.", floating `Add thought`; cards are Buttons
 * labelled with the title, showing a preview of the text and "Thought · 10:29 am". No match: "No thoughts match your
 * search.". Editor: `Back`, title ("Untitled thought" until renamed or retitled by Rethink), `Rename thought`
 * (sheet: EditText "Thought title", `Save`, `Delete thought` → "Delete this thought and all its versions?"
 * `Cancel` / `Delete`), version tabs "V1.Original", EditText "Thought text", formatting Buttons (Bold, Italic,
 * Underline, Strikethrough, Heading, Bulleted list, Numbered list, Quote; `selected` turns true when on),
 * "N words", mic `Dictate into thought`, `Rethink`. Leaving a new thought with no text saves nothing.
 */
public class ThoughtsPage extends BasePage {

    private static final By TAB = AppiumBy.xpath("//android.view.View[@content-desc='Thoughts']");
    private static final By ADD = desc("Add thought");
    private static final By COUNT = AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"^\\d+ items?$\")");
    private static final By SEARCH = AppiumBy.xpath("//android.widget.EditText[@content-desc='Search thoughts']");
    private static final By EMPTY = textStartsWith("No thoughts yet");
    private static final By NO_MATCH = text("No thoughts match your search.");
    protected static final By EDITOR_TEXT = AppiumBy.xpath("//*[@content-desc='Thought text']");
    private static final By WORDS = AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"^\\d+ words?$\")");
    private static final By RENAME = desc("Rename thought");
    private static final By DICTATE = desc("Dictate into thought");
    private static final By LISTENING = textStartsWith("Listening");
    private static final String PLACEHOLDER = "Type or dictate your thought";

    public void open() {
        for (int attempt = 0; attempt < 3 && !isVisible(ADD); attempt++) {
            tap(TAB);
            appears(ADD, 5);
        }
        if (!appears(ADD, 5)) {
            throw new IllegalStateException("The Thoughts tab did not open. On screen: " + describeScreen());
        }
        dismissTipIfShown();
    }

    public int count() {
        String t = textOf(COUNT);
        return Integer.parseInt(t.replaceAll("\\D+", ""));
    }

    public boolean showsSearchAndAdd() {
        return isVisible(SEARCH) && isVisible(ADD);
    }

    public boolean showsEmptyMessage() {
        return appears(EMPTY, 5);
    }

    public void openNew() {
        tap(ADD);
        if (!appears(EDITOR_TEXT, 10)) {
            throw new IllegalStateException("The thought editor did not open. On screen: " + describeScreen());
        }
    }

    public void type(String text) {
        WebElement box = waitForVisible(AppiumBy.xpath("//android.widget.EditText[@content-desc='Thought text']"));
        box.sendKeys(text);
        pause(1500);
    }

    /** Mic → the PC speaks the sentence to the phone's microphone → mic again; returns the transcript. */
    public String dictate(String sentence) {
        org.openqa.selenium.Rectangle mic = waitForVisible(DICTATE).getRect();
        tap(DICTATE);
        if (!appears(LISTENING, 10)) {
            throw new IllegalStateException("Dictation did not start listening. On screen: " + describeScreen());
        }
        pause(1500);
        Speech.say(sentence);
        pause(1000);
        // while it listens the mic button is missing from the accessibility tree: tap where it was
        driver.executeScript("mobile: clickGesture",
                java.util.Map.of("x", mic.x + mic.width / 2, "y", mic.y + mic.height / 2));
        long end = System.currentTimeMillis() + 40_000;
        while (System.currentTimeMillis() < end) {
            String text = thoughtText();
            if (!text.isEmpty()) {
                Log.info("Dictated thought text: " + text);
                return text;
            }
            pause(1000);
        }
        throw new IllegalStateException("Nothing was transcribed after speaking. Is the PC volume up and the phone "
                + "near the PC speakers? On screen: " + describeScreen());
    }

    /** The text of the open thought version, or "" while it only shows the placeholder. */
    public String thoughtText() {
        try {
            WebElement box = waitForVisible(EDITOR_TEXT);
            StringBuilder all = new StringBuilder(box.getText() == null ? "" : box.getText());
            if (all.toString().isBlank()) {
                for (WebElement part : box.findElements(By.className("android.widget.TextView"))) {
                    all.append(part.getText()).append(' ');
                }
            }
            String text = all.toString().trim();
            return text.startsWith(PLACEHOLDER) ? "" : text;
        } catch (org.openqa.selenium.StaleElementReferenceException settling) {
            return "";
        }
    }

    public int wordCount() {
        Matcher m = Pattern.compile("(\\d+)").matcher(textOf(WORDS));
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    /** Back from the editor to the list. */
    public void backToList() {
        driver.navigate().back(); // hides the keyboard if it is open
        pause(800);
        // the Back button sometimes ignores a tap while the thought is still saving: try a few times
        for (int i = 0; i < 3 && !appears(ADD, 2) && isVisible(desc("Back")); i++) {
            tap(desc("Back"));
            pause(1500);
        }
        if (!appears(ADD, 10)) {
            throw new IllegalStateException("Did not get back to the Thoughts list. On screen: " + describeScreen());
        }
        pause(1000);
    }

    /** A card in the list whose title or preview contains the text. */
    protected static By card(String part) {
        return AppiumBy.xpath("//android.widget.Button[contains(@content-desc,\"" + part + "\") or "
                + ".//android.widget.TextView[contains(@text,\"" + part + "\")]]");
    }

    public boolean lists(String part) {
        return appears(card(part), 8);
    }

    public boolean isListedNow(String part) {
        return isVisible(card(part));
    }

    public boolean isListedExactly(String title) {
        return appears(AppiumBy.xpath("//android.widget.Button[@content-desc=\"" + title + "\"]"), 3);
    }

    public void openCard(String part) {
        tap(card(part));
        if (!appears(RENAME, 10)) {
            throw new IllegalStateException("The thought '" + part + "' did not open. On screen: " + describeScreen());
        }
    }

    public void rename(String title) {
        Log.info("Thought: renaming to " + title);
        tap(RENAME);
        WebElement box = waitForVisible(AppiumBy.xpath("//android.widget.EditText[@content-desc='Thought title']"));
        box.clear();
        box.sendKeys(title);
        tap(desc("Save"));
        pause(1500);
    }

    /** Rename sheet → Delete thought → the confirm pop-up; {@code confirm} = Delete, else Cancel. */
    public boolean deleteOpenThought(boolean confirm) {
        tap(RENAME);
        tap(desc("Delete thought"));
        boolean asked = appears(text("Delete this thought and all its versions?"), 8);
        tap(AppiumBy.xpath("(//*[@content-desc='" + (confirm ? "Delete" : "Cancel") + "'])[last()]"));
        pause(1500);
        return asked;
    }

    public boolean isEditorOpen() {
        return appears(RENAME, 5);
    }

    public void search(String text) {
        WebElement box = waitForVisible(SEARCH);
        box.clear();
        if (!text.isEmpty()) {
            box.sendKeys(text);
        }
        pause(1500);
    }

    public boolean showsNoMatch() {
        return appears(NO_MATCH, 5);
    }

    /** Taps a formatting button and returns whether it then shows as on (selected). */
    public boolean tapFormatting(String name) {
        if (!appears(desc(name), 2)) {
            // the formatting bar shows only while the text box has focus (keyboard open)
            tap(EDITOR_TEXT);
            pause(1000);
        }
        tap(desc(name));
        pause(600);
        return Boolean.parseBoolean(waitForVisible(desc(name)).getAttribute("selected"));
    }

    /** Clean-up: deletes every thought whose title or preview contains the text. */
    public void deleteAllContaining(String part) {
        if (part == null || part.length() < 6) {
            return; // too short to be sure it is the test's own
        }
        for (int i = 0; i < 5 && appears(card(part), 5); i++) {
            Log.info("Clean-up: deleting the thought containing '" + part + "'");
            openCard(part);
            deleteOpenThought(true);
            appears(ADD, 10);
        }
    }

    protected static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
