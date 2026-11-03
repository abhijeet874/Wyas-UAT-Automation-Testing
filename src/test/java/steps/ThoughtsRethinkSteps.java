package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.thoughtsrethink.ThoughtsRethinkPage;
import utils.Log;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Steps for thoughts_rethink.feature. Every Rethink uses AI tokens, so all of them run on ONE test thought
 * per scenario. After a Rethink the list shows the AI title and the newest text, so clean-up opens the card with
 * a recorded title and deletes it only when its V1 text has the tag (a real thought with that title is left alone).
 */
public class ThoughtsRethinkSteps {

    private static final String TEXT = "Hi team, I wanted to let you know that the mobile app release is planned "
            + "for next Friday, and Rahul will fix the refresh bug by Wednesday, and Priya will test the import feature "
            + "before the release so that we are sure that everything works well for all of our users.";

    private final ThoughtsRethinkPage page = new ThoughtsRethinkPage();
    private final String tag = "ATr" + LocalTime.now().format(DateTimeFormatter.ofPattern("HHmmss"));
    private final List<String> titles = new ArrayList<>();
    private String original;

    @Given("a test thought with a long text is open")
    public void testThought() {
        page.open();
        original = tag + " " + TEXT;
        page.openNew();
        page.type(original);
        page.backToList();
        page.openCard(tag);
        titles.add(page.title());
        Log.info("Thought title before Rethink: " + page.title());
    }

    @When("I Rethink it with {string}")
    public void rethink(String chip) {
        Assert.assertTrue(page.rethinkWith(chip), "Rethink '" + chip + "' added no version within 90 s. On screen: "
                + page.describeScreen());
        titles.add(page.title());
    }

    @Then("a version tab {string} is added with a shorter text")
    public void shorter(String tab) {
        Assert.assertTrue(page.versions().stream().anyMatch(v -> v.startsWith(tab)),
                "No '" + tab + "' version tab: " + page.versions());
        page.openVersion(tab);
        String text = page.versionText();
        Log.info("Shortened: " + text);
        Assert.assertTrue(!text.isEmpty() && text.length() < original.length(),
                "The new version is not shorter (" + text.length() + " vs " + original.length() + " characters)");
    }

    @Then("V1.Original still has the original text")
    public void originalKept() {
        page.openVersion("V1.");
        Assert.assertTrue(page.versionText().contains(tag), "V1 does not keep the original text: " + page.versionText());
    }

    @Then("the AI has given the thought a title")
    public void titled() {
        String title = page.title();
        Log.info("Thought title after Rethink: " + title);
        Assert.assertNotEquals(title, titles.get(0), "The thought keeps its old title after Rethink");
    }

    @Then("there are {int} versions")
    public void versionCount(int n) {
        Assert.assertEquals(page.versions().size(), n, "Version tabs: " + page.versions());
    }

    @When("I open Rethink with an empty instruction")
    public void openEmpty() {
        page.openRethink();
    }

    @Then("the Rethink send button is disabled")
    public void sendDisabled() {
        Assert.assertFalse(page.isSendEnabled(), "The Rethink send button is enabled with no instruction");
    }

    @When("I type the instruction {string} and send it")
    public void ownInstruction(String instruction) {
        page.typeInstruction(instruction);
        Assert.assertTrue(page.isSendEnabled(), "The Rethink send button stays disabled with an instruction");
        Assert.assertTrue(page.sendInstruction(), "The own instruction added no version within 90 s. On screen: "
                + page.describeScreen());
        titles.add(page.title());
    }

    /** Deletes the test thought (by tag, or by recorded title after checking V1 has the tag), then checks after a relaunch. */
    @After(value = "@thoughts-rethink", order = 30000)
    public void cleanUp() {
        if (!DriverManager.isStarted() || original == null) {
            return;
        }
        try {
            if (page.isEditorOpen()) {
                titles.add(page.title()); // the AI may have retitled it once more after the last step
            }
            page.relaunchApp();
            page.open();
            for (int round = 0; round < 2; round++) {
                page.deleteAllContaining(tag); // before a Rethink the preview still shows the tagged text
                for (String t : titles) {
                    if (!"Untitled thought".equals(t)) {
                        page.deleteByTitleIfTagged(t, tag); // after: AI title + newest text, V1 checked for the tag
                    }
                }
                page.relaunchApp(); // the list does not always refresh after a delete
                page.open();
                if (!page.lists(tag) && titles.stream().noneMatch(t -> !"Untitled thought".equals(t) && page.isListedExactly(t))) {
                    return;
                }
            }
            Log.info("WARNING: the Rethink test thought '" + tag + "' " + titles + " may still be there");
        } catch (RuntimeException e) {
            Log.info("WARNING: could not delete the Rethink test thought '" + tag + "' " + titles + ": " + e.getMessage());
        }
    }
}
