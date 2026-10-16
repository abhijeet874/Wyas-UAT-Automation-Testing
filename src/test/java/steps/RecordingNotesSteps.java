package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.recording.RecordingPage;
import pages.recordingdetails.RecordingDetailsPage;
import pages.recordingnotes.RecordingNotesPage;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Steps for recording_notes.feature. The recording made here is deleted at the end (ScenarioData clean-up). */
public class RecordingNotesSteps {

    private final RecordingPage recorder = new RecordingPage();
    private final RecordingNotesPage notes = new RecordingNotesPage();
    private Set<String> before;
    private String note;

    @When("I start recording and after {int} seconds add a note")
    public void iStartAndAddNote(int seconds) {
        recorder.relaunchApp();
        before = recorder.recordingLabels();
        recorder.openNewRecording();
        recorder.keepRecording(seconds);
        note = "Auto note " + LocalTime.now().format(DateTimeFormatter.ofPattern("HHmmss"));
        notes.addNote(note);
    }

    @Then("the note card shows the note with its time in the recording")
    public void noteCardShows() {
        Assert.assertTrue(notes.noteCardShows(note), "The note card does not show '" + note + "' with a time stamp");
    }

    @When("I stop that recording")
    public void iStopThatRecording() {
        recorder.stopAndWaitForImport();
        ScenarioData data = ScenarioData.get();
        data.importedLabel = recorder.waitForNewRecording(before, 120);
        Matcher end = Pattern.compile("(, [0-9:]+ (?:sec|min), [^,]+)").matcher(data.importedLabel);
        if (end.find()) {
            data.importedLabelEnd = end.group(1);
            data.recordingsToDelete.add(data.importedLabelEnd);
        }
    }

    @Then("the recording's Notes tab shows the note")
    public void notesTabShowsIt() {
        RecordingDetailsPage details = new RecordingDetailsPage();
        details.relaunchApp();
        details.open(ScenarioData.get().importedLabelEnd);
        Assert.assertTrue(notes.notesTabShows(note), "Files → Notes does not list '" + note + "'");
    }
}
