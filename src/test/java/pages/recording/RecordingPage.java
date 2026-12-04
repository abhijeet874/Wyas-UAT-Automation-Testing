package pages.recording;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Log;

import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Phone-microphone recordings and the "All Recordings" list on Home.
 * Record: bottom `Recording` tab → `Start New Recording` → "New Recording" screen (timer, and three unlabeled
 * buttons under "Recording": pause, stop, notes) → stop → "Importing n%" → back on Home with the new card.
 * Delete (2.0.0): open the card → top-right ⋮ menu → `Delete Recording` → pop-up "Delete Recording?" → `Delete`.
 * Nothing here is fixed: counts are read from the screen and the new card is found by comparing before/after.
 */
public class RecordingPage extends BasePage {

    private static final By RECORDING_TAB = desc("Record or import"); // floating button since app 1.0.8
    private static final By START_NEW_RECORDING = desc("Start New Recording");
    private static final By OVERLAY_NOT_NOW = desc("Not now"); // "Allow OneVerse to show over other apps?"
    private static final By NEW_RECORDING_TITLE = text("New Recording");
    // UiSelector regexes are passed through as-is: write \\d in Java for \d (no extra escaping)
    private static final By TIMER = AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"^\\d+(m \\d+)?s$|^\\d+:\\d+$\")");
    // The three round buttons follow the red "Recording" label: 1 pause/resume, 2 stop, 3 notes
    private static final String CONTROL = "//android.widget.TextView[@text='Recording' or @text='Paused']"
            + "/following-sibling::android.view.ViewGroup[@clickable='true'][%d]";
    private static final By IMPORTING = textStartsWith("Importing");
    // App 1.0.8 Home cards while recording / after stopping: "Recording, 50s" (pause, stop), "Stopping..., 1m 14s",
    // "Importing, 1, of, 1, View >"
    private static final By LIVE_CARD = descStartsWith("Recording, ");
    private static final By LIVE_CARD_STOP = AppiumBy.xpath(
            "(//android.view.ViewGroup[starts-with(@content-desc,'Recording, ')]/android.view.ViewGroup[@clickable='true'])[2]");
    private static final By BUSY_CARD = AppiumBy.xpath(
            "//*[starts-with(@content-desc,'Stopping') or starts-with(@content-desc,'Importing,')]");
    // Recording cards on Home: "oneverse_x, Note · 2:53 PM, 29 sec" (app 1.0.8) / "13 Oct 26  5:01 PM, 41 sec, 5:01 PM" (1.0.6)
    private static final By RECORDING_CARD = AppiumBy.androidUIAutomator(
            "new UiSelector().clickable(true).descriptionMatches(\".*, [0-9:]+.?(sec|min).*\")");
    private static final By PENDING_GENERATION_CARD = descStartsWith("Pending Generation, ");
    private static final By BACK = desc("Back");
    private static final By MENU_DELETE = desc("Delete Recording");
    private static final By DELETE_DIALOG = text("Delete Recording?");
    private static final By DIALOG_DELETE = AppiumBy.xpath("(//android.view.ViewGroup[@content-desc='Delete'])[last()]");
    private static final By DIALOG_CANCEL = desc("Cancel");

    // ---- Home list ----

    /** Bottom Home tab, then pull to refresh so the list is current. */
    public void goHomeAndRefresh() {
        tap(HOME_TAB);
        waitForVisible(HOME_TAB);
        pullToRefresh();
    }

    /** Labels of all recording cards currently on Home (top of the list only; enough for new ones). */
    public Set<String> recordingLabels() {
        waitForVisible(HOME_TAB);
        // App 1.0.8 loads the cards a few seconds after Home: wait for them unless the list is really empty
        if (driver.findElements(RECORDING_CARD).isEmpty()) {
            try {
                waitForFirstOf(10, RECORDING_CARD, text("No Recordings Yet!"));
            } catch (org.openqa.selenium.TimeoutException e) {
                // nothing loaded: the caller decides what that means
            }
        }
        Set<String> labels = new java.util.LinkedHashSet<>();
        for (WebElement card : driver.findElements(RECORDING_CARD)) {
            labels.add(card.getAttribute("content-desc"));
        }
        return labels;
    }

    /** The number on the "Pending Generation" card, e.g. 2 for "Pending Generation, 02, Recordings, View >". */
    public int pendingGenerationCount() {
        String label = waitForVisible(PENDING_GENERATION_CARD).getAttribute("content-desc");
        Matcher m = Pattern.compile("Pending Generation, (\\d+)").matcher(label);
        if (!m.find()) {
            throw new IllegalStateException("Could not read the Pending Generation count from: " + label);
        }
        return Integer.parseInt(m.group(1));
    }

    /**
     * Waits until a card appears that was not in {@code before}, and returns its label.
     * Seen on 2026-10-13: sometimes the Home list does not refresh after an import until the app is reopened
     * (possible app bug). After 30 s the app is reopened once and this is logged as a WARNING.
     */
    public String waitForNewRecording(Set<String> before, int seconds) {
        return waitForNewRecording(before, seconds, java.time.LocalTime.now().minusMinutes(10));
    }

    /**
     * Like {@link #waitForNewRecording(Set, int)}, but a card only counts as new when the time on it is between
     * {@code notBefore} and now. SAFETY (2026-10-16): when the "before" list was read while Home was still loading,
     * an OLD recording looked new and clean-up deleted the user's real recording. A card whose time is outside the
     * test's own time window is never taken as the test's recording.
     */
    public String waitForNewRecording(Set<String> beforeList, int seconds, java.time.LocalTime notBefore) {
        Set<String> before = new java.util.HashSet<>(beforeList);
        long start = System.currentTimeMillis();
        long end = start + seconds * 1000L;
        boolean pulled = false;
        boolean reopened = false;
        while (System.currentTimeMillis() < end) {
            for (String label : recordingLabels()) {
                if (!before.contains(label) && !madeBetween(label, notBefore, java.time.LocalTime.now().plusMinutes(2))) {
                    Log.info("Ignoring " + label + ": its time is not within this test's run (an older recording)");
                    before.add(label);
                } else if (!before.contains(label)) {
                    Log.info("New recording in the list: " + label);
                    return label;
                }
            }
            long waited = System.currentTimeMillis() - start;
            if (!pulled && waited > 20_000) {
                pulled = true;
                listRefreshProblem = "WARNING (possible app bug): the new recording did not show in All Recordings "
                        + "for 20 s after import; needed a pull-to-refresh";
                Log.info(listRefreshProblem);
                pullToRefresh();
            } else if (!reopened && waited > 45_000) {
                reopened = true;
                listRefreshProblem = "WARNING (possible app bug): the new recording did not show in All Recordings "
                        + "even after pull-to-refresh; it needed the app to be reopened";
                Log.info(listRefreshProblem);
                String app = utils.Config.get("appPackage");
                driver.terminateApp(app);
                driver.activateApp(app);
                dismissTipIfShown();
            }
            pause(2);
        }
        throw new IllegalStateException("No new recording appeared in All Recordings within " + seconds
                + " s, even after reopening the app. On screen: " + describeScreen());
    }

    /** True when the card's time (label end ", 3:49 PM") lies between the two times (same day assumed). */
    static boolean madeBetween(String label, java.time.LocalTime from, java.time.LocalTime to) {
        java.time.LocalTime time = utils.RecordingLabel.time(label);
        if (time == null) {
            return false;
        }
        java.time.LocalTime fromMinute = from.withSecond(0).withNano(0);
        if (fromMinute.isAfter(to)) { // the window crosses midnight
            return !time.isBefore(fromMinute) || !time.isAfter(to);
        }
        return !time.isBefore(fromMinute) && !time.isAfter(to);
    }

    /** Pull-to-refresh on the Home list (swipe down from the top of the list). */
    public void pullToRefresh() {
        org.openqa.selenium.Dimension size = driver.manage().window().getSize();
        driver.executeScript("mobile: swipeGesture", Map.of(
                "left", size.width / 10, "top", size.height / 3, "width", size.width * 8 / 10,
                "height", size.height / 2, "direction", "down", "percent", 0.9));
        pause(3);
    }

    /** Set when the list needed a reopen to show a new recording (reported in the scenario). */
    public String listRefreshProblem;

    public boolean isRecordingListed(String label) {
        return recordingLabels().contains(label);
    }

    // ---- Recording with the phone microphone ----

    public void openNewRecording() {
        dismissTipIfShown();
        Log.info("Opening Recording tab → Start New Recording");
        // Right after a relaunch (and on app 1.0.8 with the device connected) a tap on the menu or on "Start New
        // Recording" is sometimes lost: open the menu and the recorder again until the recorder shows, 3 tries
        for (int attempt = 0; attempt < 3 && !isVisible(NEW_RECORDING_TITLE) && !isVisible(OVERLAY_NOT_NOW); attempt++) {
            if (!isVisible(START_NEW_RECORDING)) {
                tap(RECORDING_TAB);
                appears(START_NEW_RECORDING, 5);
            }
            if (isVisible(START_NEW_RECORDING)) {
                tap(START_NEW_RECORDING);
            }
            waitForFirstOrNothing(8, NEW_RECORDING_TITLE, OVERLAY_NOT_NOW);
            if (!isVisible(NEW_RECORDING_TITLE) && !isVisible(OVERLAY_NOT_NOW)) {
                Log.info("The recorder did not open, trying again (" + (attempt + 1) + "/3)");
            }
        }
        if (appears(OVERLAY_NOT_NOW, 4)) {
            Log.info("Skipping the 'show over other apps' prompt");
            tap(OVERLAY_NOT_NOW);
        }
        if (!appears(NEW_RECORDING_TITLE, 10)) {
            throw new IllegalStateException("The New Recording screen did not open. On screen: " + describeScreen());
        }
    }

    /** Seconds shown on the recording timer ("41s" → 41, "1m 5s" → 65, "01:05" → 65). */
    public int timerSeconds() {
        String value = waitForVisible(TIMER).getText();
        Matcher m = Pattern.compile("^(?:(\\d+)m )?(\\d+)s$").matcher(value);
        if (m.find()) {
            return (m.group(1) == null ? 0 : Integer.parseInt(m.group(1)) * 60) + Integer.parseInt(m.group(2));
        }
        String[] parts = value.split(":");
        return Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
    }

    /**
     * Keeps recording. Long waits read the timer every 30 s: Appium closes a session after 300 s without commands,
     * and the log shows progress.
     */
    public void keepRecording(int seconds) {
        Log.info("Recording for " + seconds + " s");
        long end = System.currentTimeMillis() + seconds * 1000L;
        while (System.currentTimeMillis() < end) {
            long left = end - System.currentTimeMillis();
            pause((int) Math.min(30, Math.max(1, left / 1000)));
            if (seconds > 60 && System.currentTimeMillis() < end) {
                Log.info("Still recording, timer " + timerSeconds() + " s");
            }
        }
    }

    public void tapPauseOrResume() {
        tap(AppiumBy.xpath(String.format(CONTROL, 1)));
    }

    /** Stops the recording and waits until the app has imported it and is back on Home. */
    public void stopAndWaitForImport() {
        Log.info("Stopping the recording");
        By recorderStop = AppiumBy.xpath(String.format(CONTROL, 2));
        if (!isVisible(recorderStop) && isVisible(LIVE_CARD)) {
            // App 1.0.8: back from the background the app shows Home with a live "Recording, 50s" card (pause, stop)
            Log.info("Stopping from the live Recording card on Home");
            tap(LIVE_CARD_STOP);
        } else {
            tap(recorderStop);
        }
        appears(IMPORTING, 10);
        long end = System.currentTimeMillis() + 120_000;
        while (System.currentTimeMillis() < end
                && (!onHome() || isVisible(LIVE_CARD) || isVisible(BUSY_CARD) || isVisible(IMPORTING))) {
            try {
                for (WebElement progress : driver.findElements(IMPORTING)) {
                    Log.info(progress.getText());
                }
            } catch (org.openqa.selenium.StaleElementReferenceException e) {
                // the progress text was replaced while reading it: read again next round
            }
            pause(4);
        }
        if (!onHome()) {
            throw new IllegalStateException("The recording was not imported within 2 minutes. On screen: "
                    + describeScreen());
        }
    }

    /** Home is shown: the Home tab, or (app 1.0.8, where the tab bar is sometimes missing from the page source) the
     * "Account and settings" button that only Home has. */
    private boolean onHome() {
        return isVisible(HOME_TAB) || isVisible(descStartsWith("Account and settings"));
    }

    private void waitForFirstOrNothing(int seconds, By... locators) {
        try {
            waitForFirstOf(seconds, locators);
        } catch (org.openqa.selenium.TimeoutException e) {
            // the caller checks again
        }
    }

    // ---- Deleting ----

    /** Open the card → ⋮ menu → Delete Recording → the "Delete Recording?" pop-up opens. */
    public void startDelete(String label) {
        // The "One last step" sheet can swallow the first tap on a card: tap again until the recording opens
        WebElement menu = null;
        for (int attempt = 1; attempt <= 3 && menu == null; attempt++) {
            tap(AppiumBy.accessibilityId(label));
            menu = findMenuButton(6);
        }
        if (menu == null) {
            throw new IllegalStateException("The recording " + label + " did not open. On screen: " + describeScreen());
        }
        menu.click();
        tap(MENU_DELETE);
        if (!appears(DELETE_DIALOG, 8)) {
            throw new IllegalStateException("The 'Delete Recording?' pop-up did not open. On screen: " + describeScreen());
        }
    }

    /** The ⋮ button of an open recording (drawn a moment after the screen slides in), or null if it never shows. */
    private WebElement findMenuButton(int seconds) {
        long end = System.currentTimeMillis() + seconds * 1000L;
        while (System.currentTimeMillis() < end) {
            try {
                return unlabeledTopRight();
            } catch (IllegalStateException notThereYet) {
                try {
                    Thread.sleep(500);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return null;
                }
            }
        }
        return null;
    }

    public void confirmDelete() {
        Log.info("Confirming delete (from cloud)");
        tap(DIALOG_DELETE);
        disappears(DELETE_DIALOG, 10);
    }

    public void cancelDelete() {
        tap(DIALOG_CANCEL);
        disappears(DELETE_DIALOG, 10);
        // back from the recording to Home
        if (isVisible(BACK)) {
            tap(BACK);
            appears(HOME_TAB, 10);
        }
    }

    /** Deletes the recording if it is still listed (used by clean-up). */
    public void deleteIfListed(String label) {
        // Cards load a moment after Home appears, so wait for this one before deciding it is gone
        if (appears(AppiumBy.accessibilityId(label), 15)) {
            Log.info("Clean-up: deleting recording " + label);
            startDelete(label);
            confirmDelete();
        } else {
            Log.info("Clean-up: recording " + label + " is not in the list (already deleted)");
        }
    }

    /**
     * Clean-up helper: deletes every Home card whose label contains {@code namePart}
     * (a test file name, or the AI title a recording got after its summary). "Contains", because after a move
     * the label starts with the folder name ("Auto Folder, oneverse_…, 29 sec, …").
     */
    public void deleteAllStartingWith(String namePart) {
        // Safety: a blank or very short pattern would match the account's real recordings
        if (namePart == null || namePart.replace(",", "").trim().length() < 8) {
            Log.info("Clean-up: refusing to delete by the too-short pattern '" + namePart + "'");
            return;
        }
        By cards = AppiumBy.xpath("//android.view.ViewGroup[contains(@content-desc,'" + namePart + "') "
                + "and (contains(@content-desc,'sec') or contains(@content-desc,'min'))]");
        appears(cards, 15);
        for (int i = 0; i < 5 && isVisible(cards); i++) {
            String label = driver.findElement(cards).getAttribute("content-desc");
            Log.info("Clean-up: deleting recording " + label);
            startDelete(label);
            confirmDelete();
            appears(HOME_TAB, 10);
            pause(2);
        }
    }

    public boolean waitUntilGone(String label, int seconds) {
        long end = System.currentTimeMillis() + seconds * 1000L;
        while (System.currentTimeMillis() < end) {
            if (!isRecordingListed(label)) {
                return true;
            }
            pause(2);
        }
        return false;
    }

    private static By textMatches(String regex) {
        return AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"" + regex + "\")");
    }

    private static void pause(int seconds) {
        try {
            Thread.sleep(Duration.ofSeconds(seconds).toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
