package steps;

import driver.DriverManager;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.wordsdictate.WordsDictatePage;
import pages.wordshome.WordsHomePage;
import utils.Log;

import java.util.List;

/**
 * Steps for words_dictate.feature: the Words tab → `+` → mic → the PC speaks the phrases → mic again → the box
 * must hold what was said. The History entry the dictation creates is deleted at the end.
 */
public class WordsDictateSteps {

    private final WordsHomePage words = new WordsHomePage();
    private final WordsDictatePage dictate = new WordsDictatePage();
    private List<String> said = List.of();
    private String boxText = "";
    private boolean listened;

    @Given("the Words tab is open")
    public void wordsTabOpen() {
        words.open();
    }

    @When("I tap the plus button")
    public void plus() {
        dictate.openWithPlus();
    }

    @When("I tap the mic and say these phrases:")
    public void micAndSay(DataTable phrases) {
        said = phrases.asList();
        dictate.startListening();
        listened = true;
        dictate.speak(said);
    }

    @When("I tap the mic again to stop")
    public void stop() {
        dictate.stopListening();
        boxText = dictate.dictatedText();
    }

    @Then("the text box holds exactly what I said")
    public void holdsWhatISaid() {
        String expected = String.join(" ", said);
        Assert.assertEquals(boxText.replaceAll("\\s+", " ").trim(), expected, "Text in the dictation box");
    }

    @After(value = "@words-dictate", order = 30000)
    public void cleanUp() {
        String start = boxText.split("\"")[0].trim();
        String key = start.length() > 30 ? start.substring(0, 30) : start;
        if (!DriverManager.isStarted() || !listened || key.length() < 6) {
            return;
        }
        try {
            words.deleteDictationContaining(key);
        } catch (RuntimeException e) {
            Log.info("WARNING: could not delete the test dictation '" + key + "': " + e.getMessage());
        }
    }
}
