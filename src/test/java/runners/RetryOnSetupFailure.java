package runners;

import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;
import utils.Log;

/**
 * Runs a scenario once more when it failed because of the test setup (Appium helper crashed on the phone,
 * session could not start), never for app bugs: an assertion or a missing element fails right away.
 */
public class RetryOnSetupFailure implements IRetryAnalyzer {

    private static final String[] SETUP_SIGNS = {
            "instrumentation process is not running", "socket hang up", "Could not start a new session",
            "cannot be proxied to UiAutomator2", "Could not proxy command to the remote server"};

    private int retries;

    @Override
    public boolean retry(ITestResult result) {
        Throwable error = result.getThrowable();
        String message = error == null ? "" : String.valueOf(error.getMessage());
        for (String sign : SETUP_SIGNS) {
            if (message.contains(sign) && retries == 0) {
                retries++;
                Log.info("TEST SETUP problem (" + sign + "): running this scenario once more");
                return true;
            }
        }
        return false;
    }
}
