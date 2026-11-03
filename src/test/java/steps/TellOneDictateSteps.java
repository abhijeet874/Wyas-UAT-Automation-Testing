package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.tellonedictate.TellOneDictatePage;

import java.util.Arrays;

/**
 * Steps for tellone_dictate.feature: the Dictate screen with typed text (speaking cannot be automated).
 * The typed text is cleared and the style chip set back at the end.
 */
public class TellOneDictateSteps {

    private final TellOneDictatePage page = new TellOneDictatePage();
    private String styleBefore;

    @Given("the Dictate screen is open")
    public void dictateOpen() {
        page.open();
        styleBefore = page.styleOnChip();
    }

    @Then("it shows the text box, Clean up filler words, the style chip, Copy and the mic")
    public void showsParts() {
        Assert.assertTrue(page.showsAllParts(), "Dictate screen is missing a part. On screen: " + page.describeScreen());
    }

    @Then("Copy is disabled")
    public void copyDisabled() {
        Assert.assertFalse(page.isCopyEnabled(), "Copy is enabled with an empty box");
    }

    @When("I type {string} in the dictation box")
    public void iType(String text) {
        page.type(text);
    }

    @Then("Copy is enabled")
    public void copyEnabled() {
        Assert.assertTrue(page.isCopyEnabled(), "Copy is still disabled with text in the box");
    }

    @When("I tap Copy")
    public void iTapCopy() {
        page.copy();
    }

    @Then("the clipboard holds {string}")
    public void clipboardHolds(String text) {
        Assert.assertEquals(page.clipboard().trim(), text, "Clipboard after Copy");
    }

    @Then("the style chip lists Formal, Casual, Very casual and Excited")
    public void chipListsStyles() {
        Assert.assertTrue(page.openStyleMenuShowsAll(), "The style menu does not list " + Arrays.toString(TellOneDictatePage.STYLES));
    }

    @When("I pick a different style on the chip")
    public void iPickDifferentStyle() {
        page.pickStyle(otherStyle());
    }

    @Then("the chip shows that style")
    public void chipShowsIt() {
        Assert.assertEquals(page.styleOnChip(), otherStyle(), "Style on the chip");
    }

    private String otherStyle() {
        return "Formal".equals(styleBefore) ? "Excited" : "Formal";
    }

    @After(value = "@tellone-dictate", order = 30000)
    public void restore() {
        if (!DriverManager.isStarted() || styleBefore == null) {
            return;
        }
        try {
            if (!styleBefore.equals(page.styleOnChip())) {
                page.openStyleMenuShowsAll();
                page.pickStyle(styleBefore);
            }
            page.type("");
        } catch (RuntimeException e) {
            utils.Log.info("Clean-up could not reset the Dictate screen: " + e.getMessage());
        }
    }
}
