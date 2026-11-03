package pages.thoughtsrethink;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.thoughts.ThoughtsPage;
import utils.Log;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.List;

/**
 * Thought editor → `Rethink` (explored 2026-10-28, uses AI tokens): chips `Make this a bullet list`, `Make it polite`,
 * `Shorten it`, `Turn this into an email`, EditText "Rethink instruction" ("Or say how…") + `Rethink thought`
 * (disabled while empty). Each Rethink adds a version tab "V2.<what was asked>", "V3.…"; V1.Original keeps the text;
 * an untitled thought gets an AI title (e.g. "Release Plan Exploration Summary").
 */
public class ThoughtsRethinkPage extends ThoughtsPage {

    private static final By RETHINK = desc("Rethink");
    private static final By INSTRUCTION = AppiumBy.xpath("//android.widget.EditText[@content-desc='Rethink instruction']");
    private static final By SEND = desc("Rethink thought");
    private static final By VERSION_TABS = AppiumBy.androidUIAutomator(
            "new UiSelector().className(\"android.view.View\").descriptionMatches(\"^V\\d+\\..*\")");
    private static final By TITLE = AppiumBy.xpath("(//android.widget.Button[@content-desc='Back']/following::android.widget.TextView)[1]");

    /** Every version tab; the tab row scrolls sideways, so it is swiped left to see the hidden ones and back. */
    public List<String> versions() {
        Set<String> v = new LinkedHashSet<>();
        int swipes = 0;
        for (; swipes < 4; swipes++) {
            List<WebElement> tabs = driver.findElements(VERSION_TABS);
            int size = v.size();
            WebElement first = null;
            for (WebElement e : tabs) {
                v.add(e.getAttribute("content-desc"));
                first = first == null ? e : first;
            }
            if (first == null || (swipes > 0 && v.size() == size) || !rowIsFull(tabs)) {
                break;
            }
            swipeTabRow(first, "left");
        }
        if (swipes > 0) {
            List<WebElement> tabs = driver.findElements(VERSION_TABS);
            if (!tabs.isEmpty()) {
                for (int i = 0; i < swipes; i++) {
                    swipeTabRow(tabs.get(0), "right");
                }
            }
        }
        return new ArrayList<>(v);
    }

    /** True when the last tab reaches the right part of the screen, i.e. more tabs may be hidden. */
    private boolean rowIsFull(List<WebElement> tabs) {
        org.openqa.selenium.Rectangle last = tabs.get(tabs.size() - 1).getRect();
        int screen = driver.manage().window().getSize().getWidth();
        return last.getX() + last.getWidth() > screen * 0.75;
    }

    /** Swipes the tab row in the middle of the screen only: a swipe from the screen edge is Android's Back gesture. */
    private void swipeTabRow(WebElement tab, String direction) {
        org.openqa.selenium.Rectangle r = tab.getRect();
        int screen = driver.manage().window().getSize().getWidth();
        driver.executeScript("mobile: swipeGesture", java.util.Map.of("left", screen / 5, "top", r.getY(),
                "width", screen * 3 / 5, "height", r.getHeight(), "direction", direction, "percent", 0.7));
        pause(600);
    }

    public String title() {
        return textOf(TITLE);
    }

    public void openRethink() {
        tap(RETHINK);
        if (!appears(INSTRUCTION, 10)) {
            throw new IllegalStateException("The Rethink options did not open. On screen: " + describeScreen());
        }
    }

    /** Taps a Rethink chip and waits (up to 90 s) for one more version tab. Uses AI tokens. */
    public boolean rethinkWith(String chip) {
        int before = versions().size();
        Log.info("Rethink: " + chip + " (uses AI tokens)");
        openRethink();
        // the chips stay disabled while the thought is still busy with the previous version
        long end = System.currentTimeMillis() + 30_000;
        while (System.currentTimeMillis() < end
                && !Boolean.parseBoolean(waitForVisible(desc(chip)).getAttribute("enabled"))) {
            pause(1000);
        }
        if (!Boolean.parseBoolean(waitForVisible(desc(chip)).getAttribute("enabled"))) {
            throw new IllegalStateException("The Rethink chip '" + chip + "' stayed disabled for 30 s. On screen: "
                    + describeScreen());
        }
        tap(desc(chip));
        return waitForMoreVersions(before);
    }

    public boolean isSendEnabled() {
        return Boolean.parseBoolean(waitForVisible(SEND).getAttribute("enabled"));
    }

    public void typeInstruction(String text) {
        waitForVisible(INSTRUCTION).sendKeys(text);
        pause(800);
    }

    public boolean sendInstruction() {
        int before = versions().size();
        Log.info("Rethink with own instruction (uses AI tokens)");
        tap(SEND);
        return waitForMoreVersions(before);
    }

    private boolean waitForMoreVersions(int before) {
        long end = System.currentTimeMillis() + 90_000;
        while (System.currentTimeMillis() < end) {
            if (versions().size() > before) {
                pause(2000); // the new text and title settle
                return true;
            }
            pause(2000);
        }
        return false;
    }

    public void openVersion(String startsWith) {
        By tab = AppiumBy.xpath("//android.view.View[starts-with(@content-desc,'" + startsWith + "')]");
        for (int i = 0; i < 4 && !isVisible(tab); i++) {
            List<WebElement> tabs = driver.findElements(VERSION_TABS);
            if (tabs.isEmpty() || !isEditorOpen()) {
                break;
            }
            // V1 sits at the start of the row, newer versions further right
            swipeTabRow(tabs.get(0), startsWith.startsWith("V1.") ? "right" : "left");
        }
        tap(tab);
        pause(1500);
    }

    /**
     * Clean-up after a Rethink: the list shows the newest version and an AI title, not the tagged V1 text. Opens the
     * card with exactly this title and deletes it ONLY if its V1 text contains the tag (so a real thought with the
     * same title is never touched).
     */
    public void deleteByTitleIfTagged(String title, String tag) {
        if (tag == null || tag.length() < 6 || title == null || title.isEmpty()) {
            return;
        }
        By exact = AppiumBy.xpath("//android.widget.Button[@content-desc=\"" + title + "\"]");
        for (int i = 0; i < 3 && appears(exact, 5); i++) {
            tap(exact);
            if (!isEditorOpen()) {
                return;
            }
            openVersion("V1.");
            if (!versionText().contains(tag)) {
                Log.info("Clean-up: '" + title + "' is not the test's thought (no " + tag + "), left alone");
                backToList();
                return;
            }
            Log.info("Clean-up: deleting the Rethink test thought '" + title + "' (" + tag + ")");
            deleteOpenThought(true);
            appears(desc("Add Thought"), 10);
        }
    }

    /** The text shown in the open version (all TextViews / the EditText inside "Thought text"). */
    public String versionText() {
        StringBuilder sb = new StringBuilder();
        for (WebElement e : driver.findElements(AppiumBy.xpath("//*[@content-desc='Thought text']/descendant-or-self::*"
                + "[self::android.widget.EditText or self::android.widget.TextView]"))) {
            sb.append(e.getText()).append(' ');
        }
        return sb.toString().trim();
    }
}
