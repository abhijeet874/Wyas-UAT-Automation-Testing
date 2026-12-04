package steps;

import io.cucumber.java.en.Given;
import pages.login.LoginPage;

public class LoginFlowsSteps {
    private final LoginPage login = new LoginPage();

    @Given("I am logged out on the start screen")
    public void iAmOnTheStartScreen() {
        login.openWelcomeScreen();
    }
}
