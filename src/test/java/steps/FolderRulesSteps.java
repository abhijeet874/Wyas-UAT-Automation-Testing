package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import org.testng.SkipException;
import pages.folderrules.FolderRulesPage;
import pages.folders.FoldersPage;
import utils.Config;
import utils.Log;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Steps for folder_rules.feature. Nothing is assumed about the account: the folder count is read before and after,
 * and the "No Folders Yet" case is skipped when the account already has folders (the test never deletes folders it
 * did not make). Folder names get the time added; folders made here are deleted at the end.
 */
public class FolderRulesSteps {

    private final FolderRulesPage page = new FolderRulesPage();
    private final List<String> foldersToCleanUp = new ArrayList<>();
    private String folderName;
    private int countBefore = -1;

    private static String unique(String base) {
        return base + " " + LocalTime.now().format(DateTimeFormatter.ofPattern("HHmmss"));
    }

    @Given("the account has no folders")
    public void theAccountHasNoFolders() {
        page.openFoldersTab();
        int count = page.folderCount();
        if (count > 0) {
            throw new SkipException("This account has " + count + " folder(s); 'No Folders Yet' can only be checked "
                    + "on an account without folders (the test does not delete folders it did not make)");
        }
    }

    @Then("the Folders tab shows No Folders Yet with a New Folder button")
    public void showsNoFoldersYet() {
        Assert.assertTrue(page.isNoFoldersYetShown(), "'No Folders Yet' is not shown. On screen: " + page.describeScreen());
        Assert.assertTrue(page.isNewFolderButtonShown(), "No 'New Folder' button on the empty Folders tab");
        // app 1.0.8 always shows the line ("0 folders · 0 recordings"); older builds showed none
        String line = page.countLine().toLowerCase();
        Assert.assertTrue(line.isEmpty() || line.startsWith("0 folders"), "Folder count line with no folders: " + line);
    }

    @Given("I note the folder count")
    public void iNoteTheFolderCount() {
        page.openFoldersTab();
        countBefore = page.folderCount();
        Log.info("Folders before: " + countBefore);
    }

    @When("I create a new folder {string}")
    public void iCreateANewFolder(String base) {
        folderName = unique(base);
        foldersToCleanUp.add(folderName);
        new FoldersPage().createFolder(folderName);
        Assert.assertTrue(new FoldersPage().isFolderListed(folderName), "Folder was not created: " + folderName);
    }

    @Then("the folder count has gone up by 1 after a relaunch, with the right word")
    public void countWentUp() {
        int expected = countBefore + 1;
        page.relaunchApp();
        page.openFoldersTab();
        Assert.assertEquals(page.folderCount(), expected, "Folder count after creating one (before: " + countBefore + ")");
        String words = expected + (expected == 1 ? " folder" : " folders"); // "1 folder · 0 recordings" since app 1.0.8
        Assert.assertTrue(page.countLine().toLowerCase().matches(words + "( · .*)?"), "Folder count line: " + page.countLine());
    }

    @When("I delete that folder")
    public void iDeleteThatFolder() {
        FoldersPage folders = new FoldersPage();
        folders.openFolder(folderName);
        folders.deleteOpenFolder(folderName, true);
    }

    @Then("the folder count is back to what it was after a relaunch")
    public void countIsBack() {
        page.relaunchApp();
        page.openFoldersTab();
        Assert.assertEquals(page.folderCount(), countBefore, "Folder count after deleting the folder");
        if (countBefore == 0) {
            Assert.assertTrue(page.isNoFoldersYetShown(), "'No Folders Yet' did not come back after deleting the only folder");
        }
        foldersToCleanUp.remove(folderName);
    }

    @When("I try to create another folder with the same name")
    public void iTryTheSameName() {
        page.openFoldersTab();
        page.tryToCreate(folderName);
    }

    @When("I try to create a folder with an empty name")
    public void iTryAnEmptyName() {
        page.openFoldersTab();
        page.tryToCreate("");
    }

    @When("I try to create a folder whose name is only spaces")
    public void iTryOnlySpaces() {
        page.tryToCreate("   ");
    }

    @Then("the New Folder pop-up stays open")
    public void popUpStaysOpen() {
        Assert.assertTrue(page.popUpStaysOpen(), "The New Folder pop-up closed: the name was accepted. On screen: "
                + page.describeScreen());
    }

    @Then("after cancelling and relaunching there is still only one folder with that name")
    public void stillOneFolder() {
        page.cancelPopUp();
        page.relaunchApp();
        page.openFoldersTab();
        Assert.assertEquals(page.cardsNamed(folderName), 1, "Folders named " + folderName);
    }

    @Then("after cancelling and relaunching the folder count has not changed")
    public void countUnchanged() {
        page.cancelPopUp();
        page.relaunchApp();
        page.openFoldersTab();
        Assert.assertEquals(page.folderCount(), countBefore, "Folder count after trying names that should be refused");
    }

    /** Deletes folders this scenario made. Runs before Hooks.stopApp. */
    @After(value = "@folder-rules", order = 30000)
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
