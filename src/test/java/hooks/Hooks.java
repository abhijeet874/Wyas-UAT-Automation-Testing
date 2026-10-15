package hooks;

import driver.DriverManager;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.SessionNotCreatedException;
import org.openqa.selenium.TimeoutException;
import pages.BasePage;
import utils.AppInfo;
import utils.Log;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Around every scenario: open the app before; on failure, collect the evidence right away (before any
 * clean-up hook moves the app elsewhere); close the app at the end.
 * <p>
 * Hook order for @After: higher number runs first.
 * 100000 collectFailureEvidence → 20000 module clean-up (log back in, delete data) → 10000 stopApp.
 */
public class Hooks {

    /** Every failure of a run is appended here; `make failures` prints it. */
    public static final Path FAILURE_FILE = Path.of("target", "failure-summary.txt");

    private static boolean runInfoPrinted;
    private static final ThreadLocal<Boolean> EVIDENCE_TAKEN = ThreadLocal.withInitial(() -> false);

    @Before(order = 0)
    public void startApp(Scenario scenario) throws MalformedURLException {
        EVIDENCE_TAKEN.set(false);
        Log.info("Scenario: " + scenario.getName() + " — opening the app");
        DriverManager.startDriver();
        if (!runInfoPrinted) {
            runInfoPrinted = true;
            String info = AppInfo.summary(DriverManager.getDriver());
            Log.info("Testing " + info);
            writeAllureEnvironment(info);
        }
        Log.info("App open");
    }

    /** Runs first after a failed scenario, while the app still shows the screen where it failed. */
    @After(order = 100000)
    public void collectFailureEvidence(Scenario scenario) {
        if (scenario.isFailed()) {
            reportFailure(scenario);
        }
    }

    @After(order = 10000)
    public void stopApp(Scenario scenario) {
        try {
            // A clean-up hook may have failed after the steps passed: report that too
            if (scenario.isFailed() && !EVIDENCE_TAKEN.get()) {
                reportFailure(scenario);
            }
        } finally {
            DriverManager.quitDriver();
        }
    }

    // ---- Failure report ----

    private void reportFailure(Scenario scenario) {
        EVIDENCE_TAKEN.set(true);
        StepTracker.Failure failure = StepTracker.current();
        Throwable error = failure.error;
        String screen = "not available (app session not running)";

        if (DriverManager.isStarted()) {
            try {
                scenario.attach(DriverManager.getDriver().getScreenshotAs(OutputType.BYTES), "image/png",
                        "Screenshot at failure");
                scenario.attach(DriverManager.getDriver().getPageSource().getBytes(StandardCharsets.UTF_8),
                        "text/xml", "Screen XML at failure (all elements, for developers)");
                screen = new BasePage() { }.describeScreen();
            } catch (RuntimeException e) {
                screen = "could not capture (" + firstLine(e.getMessage()) + ")";
            }
        }

        String summary = String.join("\n",
                "==================== TEST FAILED ====================",
                "Scenario  : " + scenario.getName(),
                "Feature   : " + scenario.getUri().toString().replaceFirst(".*/features/", "features/")
                        + ":" + scenario.getLine(),
                "Step      : " + (failure.step == null ? "unknown" : failure.step),
                "Cause     : " + likelyCause(error),
                "Error     : " + (error == null ? "unknown" : firstLine(error.getMessage())),
                "On screen : " + screen,
                "App/phone : " + (DriverManager.isStarted() ? AppInfo.summary(DriverManager.getDriver()) : AppInfo.versionName()),
                "Time      : " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                "Evidence  : screenshot + screen XML in the Allure report (make allure-report)",
                "=====================================================");

        System.out.println("\n" + summary + "\n");
        scenario.attach(summary, "text/plain", "Failure summary (copy this into the bug report)");
        try {
            Files.createDirectories(FAILURE_FILE.getParent());
            Files.writeString(FAILURE_FILE, summary + "\n\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            Log.info("Could not write " + FAILURE_FILE + ": " + e.getMessage());
        }
    }

    /** Plain-language guess at what kind of problem this is, so it goes to the right person. */
    static String likelyCause(Throwable error) {
        if (error == null) {
            return "Unknown";
        }
        String message = String.valueOf(error.getMessage());
        if (message.contains("mail.tm")) {
            return "TEST SERVICE — the temporary email service (mail.tm) failed or was slow. Not an app bug; rerun.";
        }
        if (error instanceof SessionNotCreatedException || message.contains("instrumentation process is not running")
                || message.contains("socket hang up") || message.contains("Could not start a new session")
                || message.contains("cannot be proxied to UiAutomator2")) {
            return "TEST SETUP — Appium/phone problem (phone locked, unplugged, or Appium helper crashed). "
                    + "Not an app bug; check the phone and rerun.";
        }
        if (message.contains("Could not recognise the screen") || message.contains("did not open")
                || message.contains("did not reach")) {
            return "UI CHANGE or NAVIGATION — the app showed a screen the test does not know (new/changed screen, "
                    + "or a screen did not open). See 'On screen'.";
        }
        if (error instanceof TimeoutException || error instanceof NoSuchElementException) {
            return "UI CHANGE — an element the test looks for was not found (text/label renamed, moved or removed, "
                    + "or the screen was slow). The locator is in 'Error'.";
        }
        if (error instanceof AssertionError) {
            return "APP BEHAVIOUR — the screen opened but showed something different from what is expected "
                    + "(possible bug or intended change). Expected vs found is in 'Error'.";
        }
        return "OTHER — " + error.getClass().getSimpleName() + ". See 'Error' and the screenshot.";
    }

    private static String firstLine(String text) {
        if (text == null) {
            return "";
        }
        String line = text.split("\n")[0];
        return line.length() > 400 ? line.substring(0, 400) + "…" : line;
    }

    /** Shown in the Allure report's Environment section. */
    private static void writeAllureEnvironment(String info) {
        try {
            Path dir = Path.of("target", "allure-results");
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("environment.properties"), String.join("\n",
                    "App.version=" + AppInfo.versionName(),
                    "App.and.phone=" + info,
                    "Appium.server=" + utils.Config.get("appiumUrl")) + "\n");
        } catch (IOException e) {
            Log.info("Could not write Allure environment info: " + e.getMessage());
        }
    }
}
