package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.tellonesettings.TellOneSettingsPage;
import utils.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Steps for tellone_settings.feature. Every setting a scenario changes is remembered first and put back at the end,
 * so the account keeps its own TellOne settings. Speaking is not automated: these cases check that a setting is saved.
 */
public class TellOneSettingsSteps {

    private final TellOneSettingsPage page = new TellOneSettingsPage();
    private String styleBefore;
    private String styleSet;
    private final Map<String, Boolean> switchesBefore = new LinkedHashMap<>();

    @Given("TellOne settings is open")
    public void settingsOpen() {
        page.relaunchApp();
        page.openWithManage();
    }

    @When("I open TellOne settings from My Profile")
    public void openFromProfile() {
        page.relaunchApp();
        page.openFromProfile();
    }

    @Then("TellOne settings shows Languages, Writing Styles and Personal Dictionary")
    public void showsRows() {
        Assert.assertTrue(page.isOpen(), "TellOne settings is not open");
        for (String row : new String[]{"Languages", "Writing Styles", "Personal Dictionary"}) {
            Assert.assertTrue(page.hasRow(row), "TellOne settings has no '" + row + "' row");
        }
    }

    @When("I change Writing Styles to another style")
    public void changeStyle() {
        styleBefore = page.rowValue("Writing Styles");
        styleSet = "Formal".equals(styleBefore) ? "Excited" : "Formal";
        page.setStyle(styleSet);
    }

    @Then("Writing Styles shows the new style, also after a relaunch")
    public void styleKept() {
        Assert.assertEquals(page.rowValue("Writing Styles"), styleSet, "Writing Styles right after Done");
        settingsOpen();
        Assert.assertEquals(page.rowValue("Writing Styles"), styleSet, "Writing Styles after a relaunch");
    }

    @When("I flip the {string} switch")
    public void flipSwitch(String label) {
        if (!page.hasSwitch(label) && "Auto-delete my history".equals(label)) {
            // hidden while Save dictation history is OFF on this account: turn that on first (put back at the end)
            switchesBefore.putIfAbsent("Save dictation history", false);
            page.setSwitch("Save dictation history", true);
        }
        boolean now = page.isSwitchOn(label);
        switchesBefore.putIfAbsent(label, now);
        page.setSwitch(label, !now);
    }

    @Then("the {string} switch is flipped, also after a relaunch")
    public void switchKept(String label) {
        boolean wanted = !switchesBefore.get(label);
        settingsOpen();
        Assert.assertEquals(page.isSwitchOn(label), wanted, "'" + label + "' after a relaunch");
    }

    @Then("{string} shows only while Save dictation history is ON")
    public void shownOnlyWithHistory(String label) {
        boolean saveOn = page.isSwitchOn("Save dictation history");
        Assert.assertEquals(page.hasSwitch(label), saveOn,
                "'" + label + "' with Save dictation history " + (saveOn ? "ON" : "OFF"));
    }

    @When("I open Bubble & keyboard")
    public void openBubble() {
        page.openBubbleAndKeyboard();
    }

    @Then("it shows Microphone, the dictation bubble, Notifications, Battery and the Oneverse keyboard")
    public void bubbleShows() {
        for (String t : new String[]{"Microphone", "Turn on the dictation bubble", "Notifications", "Battery",
                "Oneverse keyboard (optional)"}) {
            Assert.assertTrue(page.bubblePageShows(t), "Bubble & keyboard has no '" + t + "'. On screen: " + page.describeScreen());
        }
    }

    @Then("Turn on asks first and Not now closes the question")
    public void turnOnAsks() {
        Assert.assertTrue(page.turnOnShowsDisclosureAndNotNowCloses(),
                "Turn on did not show 'Allow the dictation bubble?' or Not now did not close it. On screen: " + page.describeScreen());
    }

    @Then("Open shows the Android keyboard settings")
    public void openShowsKeyboardSettings() {
        String front = page.openKeyboardSettingsAndComeBack();
        Assert.assertEquals(front, "com.android.settings", "'Open' did not show the Android settings");
        Assert.assertTrue(page.isAppInFront(), "Did not get back to Oneverse");
    }

    /** Puts back the style and every switch this scenario changed. */
    @After(value = "@tellone-settings", order = 30000)
    public void restore() {
        if (!DriverManager.isStarted() || (styleBefore == null && switchesBefore.isEmpty())) {
            return;
        }
        try {
            settingsOpen();
            if (styleBefore != null && !styleBefore.equals(page.rowValue("Writing Styles"))) {
                page.setStyle(styleBefore);
            }
            // last changed first, so Auto-delete is put back while Save dictation history still shows it
            List<Map.Entry<String, Boolean>> changed = new ArrayList<>(switchesBefore.entrySet());
            Collections.reverse(changed);
            for (Map.Entry<String, Boolean> e : changed) {
                page.setSwitch(e.getKey(), e.getValue());
            }
            Log.info("TellOne settings restored");
        } catch (RuntimeException e) {
            Log.info("WARNING: could not restore TellOne settings: " + e.getMessage());
        }
    }
}
