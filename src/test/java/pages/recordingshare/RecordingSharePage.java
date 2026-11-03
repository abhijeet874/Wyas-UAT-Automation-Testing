package pages.recordingshare;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import pages.recordingdetails.RecordingDetailsPage;
import utils.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * Sharing from a recording's ⋮ menu: `Share` → `Share Audio` (Android share sheet "Sharing 1 file — <title>.mp3")
 * or `Share Link` ("Sharing link — https://app.oneverse.io/share/…", UAT: https://oneverse-uat.web.app/share/…); `Share Transcript` (Files → Transcript tab)
 * → `Share as PDF` / `Share as DOCX` / `Copy to Clipboard`. With no transcript, Share as PDF does nothing.
 * Tests only open the Android share sheet and close it again; nothing is sent.
 */
public class RecordingSharePage extends BasePage {

    private final RecordingDetailsPage details = new RecordingDetailsPage();

    public void shareAudio() {
        details.openMenu();
        tap(desc("Share"));
        tap(desc("Share Audio"));
    }

    public void shareLink() {
        details.openMenu();
        tap(desc("Share"));
        tap(desc("Share Link"));
    }

    /** Files → Transcript → ⋮ → Share Transcript → Share as PDF. */
    public void shareTranscriptAsPdf() {
        tap(AppiumBy.xpath("(//android.view.ViewGroup[@content-desc='Files'])[last()]"));
        tap(desc("Transcript"));
        details.openMenu();
        tap(desc("Share Transcript"));
        tap(desc("Share as PDF"));
    }

    /** Waits for the Android share sheet and returns all its texts; empty when it did not open within 20 s. */
    public List<String> shareSheetTexts() {
        long end = System.currentTimeMillis() + 20_000;
        while (System.currentTimeMillis() < end && isAppInFront()) {
            pause(500);
        }
        List<String> texts = new ArrayList<>();
        if (isAppInFront()) {
            return texts;
        }
        String sheet = frontApp();
        // The sheet can still be drawing when it comes to the front: read again for up to 10 s until it shows text
        long until = System.currentTimeMillis() + 10_000;
        while (texts.isEmpty() && System.currentTimeMillis() < until) {
            for (WebElement e : driver.findElements(AppiumBy.xpath("//*[@package='" + sheet + "' and string-length(@text) > 0]"))) {
                texts.add(e.getText());
            }
            if (texts.isEmpty()) {
                pause(1000);
            }
        }
        Log.info("Share sheet (" + sheet + "): " + texts);
        return texts;
    }

    /** Closes the share sheet without sharing anything. */
    public void closeShareSheet() {
        returnToApp();
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
