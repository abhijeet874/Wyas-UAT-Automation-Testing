package pages.recordinglong;

import pages.BasePage;
import pages.recording.RecordingPage;
import utils.Log;

import java.time.Duration;

/**
 * Recording under real-life conditions: for several minutes, with the screen switched off (lock, then unlock: the
 * test phone has a swipe-only lock screen), and with the app sent to the background. The recorder's timer must
 * keep counting through all of them.
 */
public class RecordingLongPage extends BasePage {

    private final RecordingPage recorder = new RecordingPage();

    public int timer() {
        return recorder.timerSeconds();
    }

    /** Switches the screen off for the given time, then turns it on and unlocks. */
    public void screenOffFor(int seconds) {
        Log.info("Screen off for " + seconds + " s");
        driver.lockDevice(Duration.ofSeconds(seconds));
        unlockPhone();
        bringRecorderBack();
    }

    /**
     * The phone must not stay locked after this test (it would block every later test): Appium's unlock first,
     * then wake + swipe up (the test phone's lock screen is swipe-only), then make sure it is really unlocked.
     */
    private void unlockPhone() {
        for (int attempt = 0; attempt < 3 && driver.isDeviceLocked(); attempt++) {
            if (attempt == 0) {
                driver.unlockDevice();
            } else {
                Log.info("Phone still locked, waking it and swiping up");
                driver.executeScript("mobile: pressKey", java.util.Map.of("keycode", 224)); // KEYCODE_WAKEUP
                org.openqa.selenium.Dimension size = driver.manage().window().getSize();
                driver.executeScript("mobile: swipeGesture", java.util.Map.of("left", size.width / 4, "top", size.height / 3,
                        "width", size.width / 2, "height", size.height / 2, "direction", "up", "percent", 0.9));
            }
            try {
                Thread.sleep(1500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        if (driver.isDeviceLocked()) {
            throw new IllegalStateException("The phone stayed locked after the screen-off test. Check phonePin in "
                    + "credentials.properties matches the phone's lock-screen PIN.");
        }
        Log.info("Phone unlocked again");
    }

    /** Sends the app to the background for the given time, then brings it back. */
    public void backgroundFor(int seconds) {
        Log.info("App in the background for " + seconds + " s");
        driver.runAppInBackground(Duration.ofSeconds(seconds));
        bringRecorderBack();
    }

    private void bringRecorderBack() {
        if (!isAppInFront()) {
            bringAppToFront();
        }
        // App 1.0.8 comes back on Home with a live "Recording, <n>s" card instead of the recorder screen
        try {
            waitForFirstOf(10, text("New Recording"), descStartsWith("Recording, "));
        } catch (org.openqa.selenium.TimeoutException e) {
            throw new IllegalStateException("Neither the recording screen nor the live Recording card came back. "
                    + "On screen: " + describeScreen());
        }
    }
}
