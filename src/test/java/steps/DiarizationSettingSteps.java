package steps;

import io.cucumber.java.en.Then;
import org.testng.Assert;
import pages.diarizationsetting.DiarizationSettingPage;

/**
 * Steps for diarization_setting.feature. "Speaker Diarization is turned on/off" (SpeakerDiarizationSteps) remembers
 * the switch's state before the scenario, and its clean-up puts it back.
 */
public class DiarizationSettingSteps {

    private final DiarizationSettingPage page = new DiarizationSettingPage();

    @Then("after a relaunch Speaker Diarization is still {word}")
    public void stillAfterRelaunch(String state) {
        page.relaunchApp();
        page.open();
        Assert.assertEquals(page.isOn(), state.equalsIgnoreCase("on"),
                "Speaker Diarization did not stay " + state + " after relaunching the app");
        page.backToHome();
    }
}
