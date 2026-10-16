package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.foldermoves.FolderMovesPage;
import pages.folders.FoldersPage;
import pages.recording.RecordingPage;
import utils.Config;
import utils.Log;

import java.awt.Color;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Steps for folder_moves.feature. Recordings are test audio files imported by the scenario (clean-up in
 * ImportFileSteps); folders get the time added to their names and are deleted at the end, with anything in them.
 */
public class FolderMovesSteps {

    /** Largest hue difference (degrees) still counted as "the same colour" between a circle and the tinted icon. */
    private static final float SAME_HUE_DEGREES = 25;

    private final FolderMovesPage page = new FolderMovesPage();
    private final List<String> folders = new ArrayList<>();
    private final List<String> recordings = new ArrayList<>();
    private Color pickedColour;

    private static String unique(String base) {
        return base + " " + LocalTime.now().format(DateTimeFormatter.ofPattern("HHmmss"));
    }

    private void createFolders(String... bases) {
        FoldersPage folderPage = new FoldersPage();
        folderPage.openFoldersTab();
        for (String base : bases) {
            String name = unique(base);
            folders.add(name);
            folderPage.createFolder(name);
            Assert.assertTrue(folderPage.isFolderListed(name), "Folder was not created: " + name);
        }
    }

    @Given("I have imported the test audio file {string} {int} times under different names")
    public void iImportSeveral(String resourceFile, int times) {
        ImportFileSteps importer = new ImportFileSteps();
        for (int i = 0; i < times; i++) {
            if (i > 0) {
                sleep(1100); // file names carry the time to the second
            }
            importer.iImportTheTestAudioFile(resourceFile);
            recordings.add(ScenarioData.get().importedName);
        }
    }

    @Given("the imported recording is in a new folder {string}")
    public void recordingInNewFolder(String base) {
        createFolders(base);
        recordings.add(ScenarioData.get().importedName);
        page.moveFromHome(ScenarioData.get().importedName, folders.get(0));
    }

    @Given("the imported recordings are in a new folder {string}")
    public void recordingsInNewFolder(String base) {
        createFolders(base);
        for (String recording : recordings) {
            page.moveFromHome(recording, folders.get(0));
        }
    }

    @Given("another new folder {string}")
    public void anotherFolder(String base) {
        createFolders(base);
    }

    @When("I move the recording from the first folder to the second with Move to Another Folder")
    public void iMoveBetweenFolders() {
        page.openFolder(folders.get(0));
        page.moveToAnotherFolder(folders.get(0), recordings.get(0), folders.get(1));
    }

    @When("I move the recording out of the folder with Move to Home")
    public void iMoveToHome() {
        page.openFolder(folders.get(0));
        page.moveToHome(folders.get(0), recordings.get(0));
    }

    @Then("after a relaunch the first folder has {int} items and the second has {int} item(s) with the recording")
    public void foldersAfterMove(int first, int second) {
        FoldersPage folderPage = new FoldersPage();
        folderPage.relaunchApp();
        folderPage.openFoldersTab();
        Assert.assertEquals(folderPage.itemCount(folders.get(0)), first, "Items in " + folders.get(0) + " after the move");
        Assert.assertEquals(folderPage.itemCount(folders.get(1)), second, "Items in " + folders.get(1) + " after the move");
        page.openFolder(folders.get(1));
        Assert.assertTrue(page.folderShows(recordings.get(0)), recordings.get(0) + " is not inside " + folders.get(1));
    }

    @Then("after a relaunch the folder has {int} items and Home lists the recording outside any folder")
    public void recordingBackOnHome(int items) {
        FoldersPage folderPage = new FoldersPage();
        folderPage.relaunchApp();
        folderPage.openFoldersTab();
        Assert.assertEquals(folderPage.itemCount(folders.get(0)), items, "Items in " + folders.get(0) + " after Move to Home");
        RecordingPage home = new RecordingPage();
        home.relaunchApp();
        String recording = recordings.get(0);
        String label = home.recordingLabels().stream().filter(l -> l.contains(recording)).findFirst().orElse(null);
        Assert.assertNotNull(label, recording + " is not in All Recordings after Move to Home");
        Assert.assertTrue(label.startsWith(recording + ", "),
                "The Home card still shows a folder in front of the recording: " + label);
    }

    @When("I search the folder for the last imported recording's name")
    public void iSearchTheFolder() {
        page.openFolder(folders.get(0));
        Assert.assertEquals(page.shownFileCount(), recordings.size(), "Files in the folder before searching");
        page.searchInFolder(recordings.get(recordings.size() - 1));
    }

    @Then("only that recording is shown in the folder")
    public void onlyThatRecording() {
        Assert.assertEquals(page.shownFileCount(), 1, "Files shown after searching for one recording's name");
        Assert.assertTrue(page.folderShows(recordings.get(recordings.size() - 1)), "The searched recording is not shown");
    }

    @When("I search the folder for text no recording has")
    public void iSearchForNothing() {
        page.searchInFolder("zz no such recording " + LocalTime.now().toSecondOfDay());
    }

    @Then("the folder shows No Recordings Match")
    public void noRecordingsMatch() {
        Assert.assertTrue(page.isNoMatchShown(), "'No Recordings Match' is not shown. On screen: " + page.describeScreen());
        Assert.assertEquals(page.shownFileCount(), 0, "Files shown for a search nothing matches");
    }

    @When("I create a new folder {string} with colour number {int}")
    public void iCreateWithColour(String base, int which) {
        String name = unique(base);
        folders.add(name);
        pickedColour = page.createFolderWithColour(name, which);
        Assert.assertFalse(FolderMovesPage.isGrey(pickedColour),
                "Colour number " + which + " is grey (" + FolderMovesPage.hex(pickedColour) + "); pick a coloured one");
    }

    @Then("after a relaunch the folder icon has the picked colour")
    public void iconHasPickedColour() {
        page.relaunchApp();
        Color icon = page.folderIconColour(folders.get(0));
        Assert.assertNotNull(icon, "The folder icon is grey, the picked colour " + FolderMovesPage.hex(pickedColour)
                + " was not applied");
        float difference = FolderMovesPage.hueDifference(icon, pickedColour);
        Log.info("Hue difference between icon and picked colour: " + Math.round(difference) + "°");
        Assert.assertTrue(difference <= SAME_HUE_DEGREES, "Folder icon colour " + FolderMovesPage.hex(icon)
                + " does not match the picked colour " + FolderMovesPage.hex(pickedColour));
    }

    /** Deletes the folders this scenario made, with anything in them. Runs before the import clean-up. */
    @After(value = "@folder-moves", order = 30000)
    public void deleteFoldersLeftBehind() {
        if (folders.isEmpty() || !DriverManager.isStarted()) {
            return;
        }
        try {
            String app = Config.get("appPackage");
            DriverManager.getDriver().terminateApp(app);
            DriverManager.getDriver().activateApp(app);
            for (String name : folders) {
                new FoldersPage().deleteFolderIfPresent(name);
            }
        } catch (RuntimeException e) {
            Log.info("Clean-up could not delete folders " + folders + ": " + e.getMessage());
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
