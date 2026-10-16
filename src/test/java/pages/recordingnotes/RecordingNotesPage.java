package pages.recordingnotes;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import pages.BasePage;
import utils.Log;

/**
 * Notes while recording: on the "New Recording" screen the third unlabeled button (after pause and stop) opens a
 * note card: time stamp ("9s"), box "Add Comments...", "Attached Media", `+ Add Images`.
 * Afterwards the recording's Files → `Notes` tab lists it as "<time>, <text>".
 */
public class RecordingNotesPage extends BasePage {

    private static final String CONTROL = "//android.widget.TextView[@text='Recording' or @text='Paused']"
            + "/following-sibling::android.view.ViewGroup[@clickable='true'][%d]";
    private static final By NOTE_BOX = className("android.widget.EditText");
    private static final By ATTACHED_MEDIA = text("Attached Media");
    private static final By NOTE_TIME = AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"^\\d+s$\")");

    /** Opens the note card on the recording screen and types the note. */
    public void addNote(String note) {
        Log.info("Adding a note while recording: " + note);
        tap(AppiumBy.xpath(String.format(CONTROL, 3)));
        if (!appears(ATTACHED_MEDIA, 10)) {
            throw new IllegalStateException("The note card did not open. On screen: " + describeScreen());
        }
        waitForVisible(NOTE_BOX).sendKeys(note);
    }

    /** The note card on the recording screen shows the typed text and a time stamp like "9s". */
    public boolean noteCardShows(String note) {
        return appears(text(note), 5) && isVisible(NOTE_TIME);
    }

    /** Files → Notes tab: true when a note "<time>, <text>" is listed. */
    public boolean notesTabShows(String note) {
        tap(AppiumBy.xpath("(//android.view.ViewGroup[@content-desc='Files'])[last()]"));
        tap(desc("Notes"));
        return appears(AppiumBy.androidUIAutomator(
                "new UiSelector().descriptionMatches(\"^\\d+s, " + note + "$\")"), 10);
    }
}
