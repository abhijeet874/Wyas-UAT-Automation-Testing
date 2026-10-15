package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.folders.FoldersPage;
import pages.recording.RecordingPage;
import utils.Config;
import utils.Log;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Steps for folders.feature. Folder names get the current time added ("Auto Folder 174512") so every run uses
 * fresh names. Folders made here (and recordings imported for them) are deleted at the end.
 */
public class FoldersSteps {

    private FoldersPage page;
    private String folderName;
    private final List<String> foldersToCleanUp = new ArrayList<>();

    private FoldersPage page() {
        if (page == null) {
            page = new FoldersPage();
        }
        return page;
    }

    private static String unique(String base) {
        return base + " " + LocalTime.now().format(DateTimeFormatter.ofPattern("HHmmss"));
    }

    @When("I create a folder named {string}")
    public void iCreateAFolder(String base) {
        folderName = unique(base);
        page().openFoldersTab();
        page().createFolder(folderName);
        foldersToCleanUp.add(folderName);
    }

    @When("I start a folder named {string} but cancel")
    public void iStartAFolderButCancel(String base) {
        folderName = unique(base);
        page().openFoldersTab();
        page().startFolderButCancel(folderName);
    }

    @Then("the folder is listed with {int} items")
    public void theFolderIsListedWith(int items) {
        page().relaunchApp();
        page().openFoldersTab();
        Assert.assertTrue(page().isFolderListed(folderName), "Folder not listed: " + folderName);
        Assert.assertEquals(page().itemCount(folderName), items, "Items on the folder card");
    }

    @Then("no such folder exists")
    public void noSuchFolder() {
        page().relaunchApp();
        page().openFoldersTab();
        Assert.assertTrue(page().isFolderGone(folderName), "Folder exists although creation was cancelled: " + folderName);
    }

    @When("I move the imported recording into the folder")
    public void iMoveTheImportedRecording() {
        page().moveRecordingToFolder(ScenarioData.get().importedName, folderName);
    }

    @Then("the folder contains the imported recording")
    public void theFolderContainsIt() {
        page().relaunchApp();
        page().openFoldersTab();
        page().openFolder(folderName);
        Assert.assertTrue(page().folderContains(ScenarioData.get().importedName),
                "The imported recording is not inside folder " + folderName);
    }

    @When("I rename the folder to {string}")
    public void iRenameTheFolder(String base) {
        String newName = unique(base);
        page().openFoldersTab();
        page().openFolder(folderName);
        page().renameOpenFolder(folderName, newName);
        foldersToCleanUp.add(newName);
        folderName = newName;
    }

    @When("I delete the folder but keep its recordings")
    public void iDeleteTheFolderKeepRecordings() {
        page().openFoldersTab();
        page().openFolder(folderName);
        page().deleteOpenFolder(folderName, false);
    }

    @When("I delete the folder together with its recordings")
    public void iDeleteTheFolderWithRecordings() {
        page().openFoldersTab();
        page().openFolder(folderName);
        page().deleteOpenFolder(folderName, true);
    }

    @Then("the imported recording is no longer in All Recordings")
    public void theRecordingIsGone() {
        RecordingPage home = new RecordingPage();
        home.relaunchApp();
        Assert.assertTrue(home.recordingLabels().stream().noneMatch(l -> l.contains(ScenarioData.get().importedName)),
                "The recording is still listed after deleting its folder with 'Also delete all recordings'");
    }

    @Then("the folder is gone")
    public void theFolderIsGone() {
        page().relaunchApp();
        page().openFoldersTab();
        Assert.assertTrue(page().isFolderGone(folderName), "Folder still listed: " + folderName);
        foldersToCleanUp.remove(folderName);
    }

    @Then("the imported recording is still in All Recordings")
    public void theRecordingIsStillListed() {
        RecordingPage home = new RecordingPage();
        home.relaunchApp();
        Assert.assertTrue(home.recordingLabels().stream().anyMatch(l -> l.contains(ScenarioData.get().importedName)),
                "The recording was deleted together with the folder");
    }

    /** Deletes folders this scenario made. Runs before the import clean-up and Hooks.stopApp. */
    @After(value = "@folders", order = 30000)
    public void deleteFoldersLeftBehind() {
        if (foldersToCleanUp.isEmpty() || !DriverManager.isStarted()) {
            return;
        }
        try {
            String app = Config.get("appPackage");
            DriverManager.getDriver().terminateApp(app);
            DriverManager.getDriver().activateApp(app);
            for (String name : foldersToCleanUp) {
                new FoldersPage().deleteFolderIfPresent(name);
            }
        } catch (RuntimeException e) {
            Log.info("Clean-up could not delete folders " + foldersToCleanUp + ": " + e.getMessage());
        }
    }
}
