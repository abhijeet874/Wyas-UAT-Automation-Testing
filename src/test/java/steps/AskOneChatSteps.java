package steps;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.askonechat.AskOneChatPage;
import pages.askonehistory.AskOneHistoryPage;
import utils.Log;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Steps for ask_one_chat.feature. Questions start with a unique tag ("T143501 …") so the chat they create can be
 * found and deleted at the end; chats the test did not make are never touched.
 */
public class AskOneChatSteps {

    private static final int ANSWER_WAIT_SECONDS = 60;

    private final AskOneChatPage page = new AskOneChatPage();
    private String question;
    private String answer;

    /** Shared with AskOneHistorySteps: the tag of the chat this scenario made (null if none). */
    static final ThreadLocal<String> CHAT_TAG = new ThreadLocal<>();

    static String tagged(String text) {
        String tag = "T" + LocalTime.now().format(DateTimeFormatter.ofPattern("HHmmss"));
        CHAT_TAG.set(tag);
        return tag + " " + text;
    }

    @Given("I am on the Ask One tab")
    public void iAmOnAskOne() {
        page.relaunchApp();
        page.openAskOneTab();
    }

    @When("I ask Ask One {string}")
    public void iAsk(String text) {
        question = tagged(text);
        page.ask(question);
        answer = page.waitForAnswer(question, ANSWER_WAIT_SECONDS);
    }

    @Then("the question is shown and the answer mentions {string}")
    public void answerMentions(String words) {
        Assert.assertTrue(page.isOnScreen(question), "The question is not shown in the chat: " + question);
        Assert.assertFalse(answer.isEmpty(), "No answer within " + ANSWER_WAIT_SECONDS + " s. On screen: " + page.describeScreen());
        for (String word : words.split(",")) {
            Assert.assertTrue(answer.toLowerCase().contains(word.trim().toLowerCase()),
                    "The answer does not mention " + word.trim() + ". Answer: " + answer);
        }
    }

    @Then("the send button is disabled")
    public void sendDisabled() {
        Assert.assertFalse(page.isSendEnabled(), "Send is enabled although the box is empty");
    }

    @When("I type {string} in the Ask One box")
    public void iType(String text) {
        page.typeInBox(text);
    }

    @Then("the send button is enabled")
    public void sendEnabled() {
        Assert.assertTrue(page.isSendEnabled(), "Send is still disabled with text in the box");
    }

    @When("I empty the Ask One box")
    public void iEmptyTheBox() {
        page.typeInBox("");
    }

    /** Deletes the chat this scenario made (active or archived). Runs before Hooks.stopApp. */
    @After(value = "@ask-one-chat or @ask-one-history or @ask-one-recording", order = 30000)
    public void deleteTestChat() {
        String tag = CHAT_TAG.get();
        CHAT_TAG.remove();
        if (tag == null || !DriverManager.isStarted()) {
            return;
        }
        try {
            AskOneHistoryPage history = new AskOneHistoryPage();
            history.relaunchApp();
            history.openAskOneTab();
            history.openHistory();
            if (history.listsChatStartingWith(tag + " ")) {
                history.chatAction(tag + " ", "Delete");
            } else {
                history.openArchived();
                if (history.listsChatStartingWith(tag + " ")) {
                    history.chatAction(tag + " ", "Delete");
                }
            }
            Log.info("Clean-up: chat " + tag + " deleted");
        } catch (RuntimeException e) {
            Log.info("Clean-up could not delete chat " + tag + ": " + e.getMessage());
        }
    }
}
