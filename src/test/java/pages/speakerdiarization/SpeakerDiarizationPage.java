package pages.speakerdiarization;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import pages.login.LoginPage;
import utils.Log;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * My Profile → Preferences → Transcription Preferences → "Speaker Diarization" switch ("Automatically identify and
 * separate different speakers"; `checked` is reliable). Explored 2026-10-16: with it ON, a new recording's transcript
 * (Files → Transcript, after a summary) is split into turns labelled "00:00 - Person 1:", "00:03 - Person 2:", …;
 * with it OFF the transcript is one plain paragraph.
 */
public class SpeakerDiarizationPage extends BasePage {

    private static final By PREFERENCES = desc("Preferences");
    private static final By TRANSCRIPTION_PREFERENCES = desc("Transcription Preferences");
    private static final By DIARIZATION_LABEL = text("Speaker Diarization");
    private static final By SWITCH = className("android.widget.Switch");
    private static final By HOME_TAB = desc("Home");
    private static final By FILES_TAB = AppiumBy.xpath("(//android.view.ViewGroup[@content-desc='Files'])[last()]");
    private static final By TRANSCRIPT_TAB = desc("Transcript");
    private static final By SPEAKER_TURNS = AppiumBy.androidUIAutomator(
            "new UiSelector().textMatches(\"^\\d{1,2}:\\d{2} - .+:$\")");
    private static final Pattern SPEAKER = Pattern.compile("^\\d{1,2}:\\d{2} - (.+):$");

    /** From Home: avatar → My Profile → Preferences → Transcription Preferences. */
    public SpeakerDiarizationPage open() {
        new LoginPage().openProfile();
        tap(PREFERENCES);
        tap(TRANSCRIPTION_PREFERENCES);
        if (!appears(DIARIZATION_LABEL, 10)) {
            throw new IllegalStateException("Transcription Preferences did not open. On screen: " + describeScreen());
        }
        return this;
    }

    public boolean isOn() {
        return Boolean.parseBoolean(waitForVisible(SWITCH).getAttribute("checked"));
    }

    public void set(boolean on) {
        for (int attempt = 0; attempt < 3 && isOn() != on; attempt++) {
            Log.info("Turning Speaker Diarization " + (on ? "ON" : "OFF"));
            waitForVisible(SWITCH).click();
            pause(1500);
        }
        if (isOn() != on) {
            throw new IllegalStateException("The Speaker Diarization switch did not turn " + (on ? "on" : "off"));
        }
    }

    public void backToHome() {
        for (int i = 0; i < 4 && !isVisible(HOME_TAB); i++) {
            driver.navigate().back();
            appears(HOME_TAB, 2);
        }
    }

    /** Inside a recording: Files → Transcript, and returns the speaker names of the turns shown ("Person 1", …). */
    public Set<String> transcriptSpeakers() {
        tap(FILES_TAB);
        tap(TRANSCRIPT_TAB);
        appears(SPEAKER_TURNS, 15);
        Set<String> speakers = new LinkedHashSet<>();
        for (WebElement turn : driver.findElements(SPEAKER_TURNS)) {
            Matcher m = SPEAKER.matcher(turn.getText().trim());
            if (m.find()) {
                speakers.add(m.group(1).trim());
            }
        }
        Log.info("Speakers in the transcript: " + speakers);
        return speakers;
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
