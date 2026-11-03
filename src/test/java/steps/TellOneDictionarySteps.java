package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.tellonedictionary.TellOneDictionaryPage;
import utils.Log;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Steps for tellone_dictionary.feature. Test words are made of letters only ("Zqat" + the time as letters),
 * so they never match a real word; each one is deleted at the end. Whether a word is spelled right in a
 * dictation needs speaking and stays manual.
 */
public class TellOneDictionarySteps {

    private final TellOneDictionaryPage page = new TellOneDictionaryPage();
    private final List<String> added = new ArrayList<>();
    private int countBefore;
    private String word;

    /** "Zqat" + the time HHmmss turned into letters (0 → a, 1 → b, …). */
    private static String testWord(String prefix) {
        StringBuilder sb = new StringBuilder(prefix);
        for (char c : LocalTime.now().format(DateTimeFormatter.ofPattern("HHmmss")).toCharArray()) {
            sb.append((char) ('a' + (c - '0')));
        }
        return sb.toString();
    }

    @When("I add a test word to Personal Dictionary")
    public void addWord() {
        countBefore = page.wordCount();
        word = testWord("Zqat");
        page.openDictionary();
        page.addWord(word);
        added.add(word);
    }

    @Then("the word is listed and the word count goes up by 1")
    public void wordListed() {
        Assert.assertTrue(page.lists(word), "'" + word + "' is not listed. On screen: " + page.describeScreen());
        page.relaunchApp();
        page.openWithManage();
        Assert.assertEquals(page.wordCount(), countBefore + 1, "Personal Dictionary word count");
    }

    @When("I open the Add word sheet")
    public void openAddSheet() {
        page.openDictionary();
        page.openAddSheet();
    }

    @Then("its Add word button is disabled while the word box is empty")
    public void addDisabled() {
        Assert.assertFalse(page.isSheetAddEnabled(), "Add word is enabled with an empty word box");
        page.closeSheet();
    }

    @When("I add a test word with Fix how a word is heard")
    public void addHeardAs() {
        word = testWord("Zqfix");
        String heard = testWord("Zqheard");
        page.openDictionary();
        page.addHeardAs(heard, word);
        added.add(word);
        word = heard + " written as " + word;
    }

    @Then("the list shows it as {string}")
    public void listedAs(String ignored) {
        Assert.assertTrue(page.lists(word), "'" + word + "' is not listed. On screen: " + page.describeScreen());
    }

    @Then("searching Personal Dictionary finds it, and a word that is not there shows No words match your search.")
    public void searchDictionary() {
        page.search(word);
        Assert.assertTrue(page.lists(word), "Search did not find '" + word + "'");
        page.search("Zqnothingxyz");
        Assert.assertTrue(page.showsNoMatch(), "No 'No words match your search.' message. On screen: " + page.describeScreen());
        page.search("");
    }

    @When("I delete the test word")
    public void deleteWord() {
        page.delete(word);
    }

    @Then("the word is gone and the word count is back")
    public void wordGone() {
        Assert.assertFalse(page.hasDeleteFor(word), "'" + word + "' is still listed after Delete");
        added.remove(word);
        page.relaunchApp();
        page.openWithManage();
        Assert.assertEquals(page.wordCount(), countBefore, "Personal Dictionary word count after Delete");
    }

    /** Deletes every word this scenario added. */
    @After(value = "@tellone-dictionary", order = 30000)
    public void cleanUp() {
        if (!DriverManager.isStarted() || added.isEmpty()) {
            return;
        }
        try {
            page.relaunchApp();
            page.openWithManage();
            page.openDictionary();
            for (String w : added) {
                page.deleteIfListed(w);
            }
            Log.info("Clean-up: Personal Dictionary test words deleted " + added);
        } catch (RuntimeException e) {
            Log.info("WARNING: could not delete the test words " + added + ": " + e.getMessage());
        }
    }
}
