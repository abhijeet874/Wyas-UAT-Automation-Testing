package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import org.testng.SkipException;
import pages.thoughts.ThoughtsPage;
import utils.Log;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Steps for thoughts.feature. Every test thought starts with a tag "ATh<HHmmss>" so clean-up deletes only
 * the test's own thoughts; a renamed thought is deleted by its new title.
 */
public class ThoughtsSteps {

    private static final String SEVEN_WORDS = "this test thought has exactly seven words";

    private final ThoughtsPage page = new ThoughtsPage();
    private final String tag = "ATh" + LocalTime.now().format(DateTimeFormatter.ofPattern("HHmmss"));
    private String renamedTo;
    private String dictatedKey;
    private boolean madeThought;
    private int countBefore;

    @Given("the Thoughts tab is open")
    public void thoughtsOpen() {
        page.open();
        countBefore = page.count();
        Log.info("Thoughts: " + countBefore + " item(s)");
    }

    @Then("it shows the item count, Search thoughts and Add Thought")
    public void showsParts() {
        Assert.assertTrue(page.count() >= 0 && page.showsSearchAndAdd(),
                "The Thoughts tab misses the search box or Add Thought. On screen: " + page.describeScreen());
    }

    @Then("with no thoughts it says No thoughts yet")
    public void emptyMessage() {
        if (countBefore > 0) {
            throw new SkipException("The account has " + countBefore + " thought(s), so the empty message cannot show");
        }
        Assert.assertTrue(page.showsEmptyMessage(), "No 'No thoughts yet' message. On screen: " + page.describeScreen());
    }

    @When("I add a test thought")
    public void addThought() {
        page.openNew();
        madeThought = true;
        page.type(tag + " " + SEVEN_WORDS);
        page.backToList();
    }

    @When("I add a thought by dictating {string}")
    public void addDictatedThought(String sentence) {
        page.openNew();
        madeThought = true;
        String text = page.dictate(sentence);
        String firstPart = text.split("\"")[0].trim();
        dictatedKey = firstPart.length() > 30 ? firstPart.substring(0, 30) : firstPart;
    }

    @Then("the dictated thought text mentions {string}")
    public void dictatedMentions(String words) {
        String text = page.thoughtText();
        String lower = text.toLowerCase();
        for (String word : words.split(",")) {
            Assert.assertTrue(lower.contains(word.trim().toLowerCase()),
                    "The dictated thought does not mention '" + word.trim() + "': " + text);
        }
        Assert.assertTrue(page.wordCount() > 0, "The word count still says 0 words after dictating");
    }

    @Then("the dictated thought is listed with its text and the item count goes up by 1")
    public void dictatedListed() {
        page.backToList();
        Assert.assertTrue(page.lists(dictatedKey),
                "The dictated thought '" + dictatedKey + "' is not listed. On screen: " + page.describeScreen());
        Assert.assertEquals(page.count(), countBefore + 1, "Thoughts item count");
    }

    @Then("the thought is listed and the item count goes up by 1")
    public void thoughtListed() {
        page.relaunchApp();
        page.open();
        Assert.assertTrue(page.lists(tag), "The test thought is not listed. On screen: " + page.describeScreen());
        Assert.assertEquals(page.count(), countBefore + 1, "Thoughts item count");
    }

    @When("I open Add Thought and go back without typing")
    public void emptyThought() {
        page.openNew();
        page.backToList();
    }

    @Then("no thought is added")
    public void nothingAdded() {
        page.relaunchApp();
        page.open();
        Assert.assertEquals(page.count(), countBefore, "Thoughts item count after an empty thought");
    }

    @When("I type a test thought of 8 words")
    public void typeEight() {
        page.openNew();
        madeThought = true;
        page.type(tag + " " + SEVEN_WORDS);
    }

    @Then("the word count shows {int} words")
    public void wordCount(int words) {
        Assert.assertEquals(page.wordCount(), words, "Word count in the editor");
    }

    @Then("the formatting buttons Bold, Italic, Underline, Strikethrough, Heading, Bulleted list, Numbered list and Quote turn on when tapped")
    public void formatting() {
        StringBuilder off = new StringBuilder();
        for (String b : new String[]{"Bold", "Italic", "Underline", "Strikethrough", "Heading", "Bulleted list",
                "Numbered list", "Quote"}) {
            boolean on = page.tapFormatting(b);
            Log.info("Formatting " + b + ": " + (on ? "on" : "OFF"));
            if (!on) {
                off.append(b).append(' ');
            }
            page.tapFormatting(b); // back off, so the next one is checked alone
        }
        Assert.assertEquals(off.toString().trim(), "", "These formatting buttons did not turn on");
        page.backToList();
    }

    @When("I rename the test thought")
    public void renameThought() {
        renamedTo = tag + " renamed";
        page.openCard(tag);
        page.rename(renamedTo);
        page.backToList();
    }

    @Then("the list shows the new title")
    public void newTitle() {
        page.relaunchApp();
        page.open();
        Assert.assertTrue(page.lists(renamedTo), "The new title '" + renamedTo + "' is not listed");
    }

    @When("I delete the test thought and tap Cancel")
    public void deleteCancel() {
        page.openCard(tag);
        Assert.assertTrue(page.deleteOpenThought(false),
                "Delete did not ask 'Delete this thought and all its versions?'");
    }

    @Then("the thought is kept")
    public void kept() {
        Assert.assertTrue(page.isEditorOpen() || page.lists(tag), "The thought was deleted after Cancel");
        if (page.isEditorOpen()) {
            page.backToList();
        }
        Assert.assertTrue(page.lists(tag), "The thought is not listed after Cancel");
    }

    @When("I delete the test thought and tap Delete")
    public void deleteConfirm() {
        page.openCard(tag);
        page.deleteOpenThought(true);
    }

    @Then("the thought is gone and the item count is back")
    public void gone() {
        page.relaunchApp();
        page.open();
        Assert.assertFalse(page.lists(tag), "The thought is still listed after Delete");
        Assert.assertEquals(page.count(), countBefore, "Thoughts item count after Delete");
    }

    @Then("searching thoughts finds it, and a text that is not there shows No thoughts match your search.")
    public void searchThoughts() {
        page.search(tag);
        Assert.assertTrue(page.lists(tag), "Search did not find the test thought");
        page.search("Zqnothingxyz");
        Assert.assertTrue(page.showsNoMatch(), "No 'No thoughts match your search.' message. On screen: " + page.describeScreen());
        page.search("");
    }

    /** Deletes the thoughts this scenario made (by tag, or by the start of the dictated text). */
    @After(value = "@thoughts", order = 30000)
    public void cleanUp() {
        if (!DriverManager.isStarted() || !madeThought) {
            return;
        }
        java.util.List<String> keys = new java.util.ArrayList<>();
        keys.add(tag);
        if (dictatedKey != null && dictatedKey.length() >= 6) {
            keys.add(dictatedKey);
        }
        try {
            // a thought deleted right after editing came back once: a leftover gets one more try after a relaunch
            for (int round = 0; round < 2; round++) {
                page.relaunchApp();
                page.open();
                boolean leftover = false;
                for (String key : keys) {
                    page.deleteAllContaining(key);
                    leftover |= page.isListedNow(key);
                }
                if (!leftover) {
                    return;
                }
            }
            Log.info("WARNING: the test thoughts " + keys + " are still there after two deletes");
        } catch (RuntimeException e) {
            Log.info("WARNING: could not delete the test thoughts " + keys + ": " + e.getMessage());
        }
    }
}
