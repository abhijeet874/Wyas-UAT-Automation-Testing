package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.tellonelanguages.TellOneLanguagesPage;
import utils.Log;

import java.util.Arrays;
import java.util.List;

/**
 * Steps for tellone_languages.feature. Only the supported languages are used (English, Hindi, Hinglish).
 * The account's languages and Auto-detect are remembered first and put back at the end.
 */
public class TellOneLanguagesSteps {

    private static final List<String> SUPPORTED = List.of("English", "Hindi", "Hinglish");

    private final TellOneLanguagesPage page = new TellOneLanguagesPage();
    private List<String> languagesBefore;
    private Boolean autoDetectBefore;

    private void reopenSettings() {
        page.relaunchApp();
        page.openWithManage();
    }

    private void rememberLanguages() {
        if (languagesBefore == null) {
            languagesBefore = Arrays.asList(page.rowValue("Languages").split(", "));
            Log.info("Languages before: " + languagesBefore);
        }
    }

    @When("I choose English, Hindi and Hinglish and save")
    public void chooseThree() {
        rememberLanguages();
        page.openLanguages();
        for (String l : SUPPORTED) {
            page.choose(l, true);
        }
        page.saveAndClose();
    }

    @Then("Languages shows English, Hindi and Hinglish, also after a relaunch")
    public void threeKept() {
        reopenSettings();
        String value = page.rowValue("Languages");
        for (String l : SUPPORTED) {
            Assert.assertTrue(Arrays.asList(value.split(", ")).contains(l), "Languages after a relaunch: " + value);
        }
    }

    @When("I search the languages for {string}")
    public void searchLanguages(String text) {
        page.openLanguages();
        page.search(text);
    }

    @Then("the list shows Hindi and Hinglish")
    public void showsHindiHinglish() {
        List<String> listed = page.listed();
        Log.info("Languages found: " + listed);
        Assert.assertTrue(listed.stream().anyMatch(l -> l.startsWith("Hindi")), "Hindi not found: " + listed);
        Assert.assertTrue(listed.contains("Hinglish"), "Hinglish not found: " + listed);
        page.search("");
        page.closeWithoutSaving();
    }

    @When("I flip Auto-detect language and save")
    public void flipAutoDetect() {
        rememberLanguages();
        page.openLanguages();
        autoDetectBefore = page.isAutoDetectOn();
        page.setAutoDetect(!autoDetectBefore);
        page.saveAndClose();
    }

    @Then("Auto-detect language is flipped, also after a relaunch")
    public void autoDetectKept() {
        reopenSettings();
        page.openLanguages();
        Assert.assertEquals(page.isAutoDetectOn(), !autoDetectBefore, "Auto-detect language after a relaunch");
        page.closeWithoutSaving();
    }

    @When("I remove every chosen language")
    public void removeAll() {
        rememberLanguages();
        page.openLanguages();
        for (String l : languagesBefore) {
            page.removeWithChip(l);
        }
    }

    @Then("Save & Close is disabled, and closing without saving keeps the languages")
    public void saveDisabled() {
        Assert.assertFalse(page.isSaveEnabled(), "Save & Close is enabled with no language chosen");
        page.closeWithoutSaving();
        reopenSettings();
        Assert.assertEquals(Arrays.asList(page.rowValue("Languages").split(", ")), languagesBefore,
                "Languages changed although nothing was saved");
    }

    /** Puts back the account's languages and Auto-detect. */
    @After(value = "@tellone-languages", order = 30000)
    public void restore() {
        if (!DriverManager.isStarted() || (languagesBefore == null && autoDetectBefore == null)) {
            return;
        }
        try {
            reopenSettings();
            page.openLanguages();
            if (languagesBefore != null) {
                for (String l : languagesBefore) {
                    page.choose(l, true);
                }
                for (String l : SUPPORTED) {
                    if (!languagesBefore.contains(l)) {
                        page.choose(l, false);
                    }
                }
            }
            if (autoDetectBefore != null) {
                page.setAutoDetect(autoDetectBefore);
            }
            page.saveAndClose();
            Log.info("TellOne languages restored to " + languagesBefore);
        } catch (RuntimeException e) {
            Log.info("WARNING: could not restore TellOne languages: " + e.getMessage());
        }
    }
}
