package hooks;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import org.openqa.selenium.OutputType;

import java.net.MalformedURLException;

/** Opens the app before each scenario, and closes it after (with a screenshot if it failed). */
public class Hooks {

    @Before
    public void startApp() throws MalformedURLException {
        DriverManager.startDriver();
    }

    @After
    public void stopApp(Scenario scenario) {
        try {
            if (scenario.isFailed()) {
                byte[] screenshot = DriverManager.getDriver().getScreenshotAs(OutputType.BYTES);
                scenario.attach(screenshot, "image/png", "Screenshot on failure");
            }
        } finally {
            DriverManager.quitDriver();
        }
    }
}
