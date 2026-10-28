package steps;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.askonerecording.AskOneRecordingPage;

/**
 * Steps for ask_one_recording.feature: a question about the test's own recording, answered from that recording.
 * The clear test audio says Rahul fixes the refresh bug by Wednesday.
 */
public class AskOneRecordingSteps {

    private static final int ANSWER_WAIT_SECONDS = 60;

    private final AskOneRecordingPage page = new AskOneRecordingPage();
    private String question;
    private String answer;

    @When("I ask the recording {string}")
    public void iAskTheRecording(String text) {
        question = AskOneChatSteps.tagged(text); // unique tag first, so clean-up can delete this chat afterwards
        page.openAskOneTab();
        page.ask(question);
        answer = page.waitForAnswer(question, ANSWER_WAIT_SECONDS);
    }

    @Then("the answer mentions {string}")
    public void theAnswerMentions(String words) {
        Assert.assertFalse(answer.isEmpty(), "No answer to '" + question + "' within " + ANSWER_WAIT_SECONDS
                + " s. On screen: " + page.describeScreen());
        for (String word : words.split(",")) {
            Assert.assertTrue(answer.toLowerCase().contains(word.trim().toLowerCase()),
                    "The answer does not mention " + word.trim() + ". Answer: " + answer);
        }
    }
}
