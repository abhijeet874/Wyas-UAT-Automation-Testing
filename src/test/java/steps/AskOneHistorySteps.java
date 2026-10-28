package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.askonehistory.AskOneHistoryPage;
import utils.Log;

import java.util.List;

/**
 * Steps for ask_one_history.feature. Works with whatever chats the account already has (they are only counted, never
 * touched). The chat the scenario makes is deleted by AskOneChatSteps' clean-up; a "New Chat" entry made by
 * "+ New Chat" is deleted here (only as many as the scenario added, newest first).
 */
public class AskOneHistorySteps {

    private final AskOneHistoryPage page = new AskOneHistoryPage();
    private int newChatsBefore = -1;

    private String tag() {
        return AskOneChatSteps.CHAT_TAG.get() + " ";
    }

    @When("I open Chat History")
    public void iOpenHistory() {
        page.openHistory();
    }

    @Then("Chat History shows its chats, New Chat and Archived, or No Active Chats when there are none")
    public void historyShown() {
        Assert.assertTrue(page.isHistoryOpen(), "Chat History is not open");
        Assert.assertTrue(page.historyHasNewChatAndArchived(), "Chat History has no '+ New Chat' / 'Archived' / ✕. "
                + "On screen: " + page.describeScreen());
        List<String> chats = page.chatTitles();
        Log.info("Chat History lists " + chats.size() + " chat(s)");
        if (chats.isEmpty()) {
            Assert.assertTrue(page.showsNoActiveChats(), "Empty Chat History does not say 'No Active Chats'");
        } else {
            Assert.assertFalse(page.showsNoActiveChats(), "'No Active Chats' is shown although chats are listed");
        }
    }

    @Then("Chat History lists the chat")
    public void historyListsTheChat() {
        Assert.assertTrue(page.listsChatStartingWith(tag()), "The chat '" + tag() + "…' is not in Chat History: "
                + page.chatTitles());
    }

    @When("I start a New Chat from Chat History")
    public void iStartNewChat() {
        newChatsBefore = (int) page.chatTitles().stream().filter("New Chat"::equals).count();
        page.startNewChat();
    }

    @Then("an empty chat opens and the earlier chat stays in Chat History")
    public void emptyChatOpens() {
        // app 1.0.8 shows the greeting ("Good afternoon, <name>…") for a new chat; older builds a hint text
        Assert.assertTrue(page.isOnScreen("Send a message to start the conversation") || page.isGreetingShown(),
                "The new chat is not empty. On screen: " + page.describeScreen());
        Assert.assertFalse(page.isTextContainingShown(AskOneChatSteps.CHAT_TAG.get()), "The earlier question is still on screen");
        page.openHistory();
        Assert.assertTrue(page.listsChatStartingWith(tag()), "The earlier chat is gone from Chat History");
    }

    @When("I archive the chat")
    public void iArchive() {
        page.chatAction(tag(), "Archive");
    }

    @Then("the chat is no longer in the active list")
    public void notInActiveList() {
        Assert.assertFalse(page.listsChatStartingWith(tag()), "The archived chat is still in the active list");
    }

    @When("I open Archived")
    public void iOpenArchived() {
        page.openArchived();
    }

    @Then("Archived lists the chat")
    public void archivedListsIt() {
        Assert.assertTrue(page.listsChatStartingWith(tag()), "Archived does not list '" + tag() + "…'. On screen: "
                + page.describeScreen());
    }

    @When("I close Chat History with the cross")
    public void iCloseHistory() {
        page.closeHistory();
    }

    @Then("Chat History is closed and the Ask One box is shown")
    public void historyClosed() {
        Assert.assertFalse(page.isHistoryOpen(), "Chat History is still open after ✕");
        Assert.assertTrue(page.isAskBoxShown(), "The Ask One box is not shown");
    }

    /** Deletes "New Chat" entries this scenario added (newest first). Runs before the chat clean-up. */
    @After(value = "@ask-one-history", order = 35000)
    public void deleteNewChats() {
        if (newChatsBefore < 0 || !DriverManager.isStarted()) {
            return;
        }
        try {
            page.relaunchApp();
            page.openAskOneTab();
            page.openHistory();
            int added = (int) page.chatTitles().stream().filter("New Chat"::equals).count() - newChatsBefore;
            for (int i = 0; i < added; i++) {
                page.chatAction("New Chat, ", "Delete");
            }
            Log.info("Clean-up: deleted " + Math.max(added, 0) + " 'New Chat' entr(y/ies) made by this scenario");
        } catch (RuntimeException e) {
            Log.info("Clean-up could not delete the New Chat entry: " + e.getMessage());
        }
    }
}
