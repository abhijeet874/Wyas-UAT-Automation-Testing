package pages.recordingplayer;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Log;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The audio player at the bottom of a recording's Files tab: waveform (tap = seek), "00:05" current time on the
 * left, "00:38" length on the right, and a row of five unlabeled round buttons, left to right:
 * note, back 15 s, play/pause, forward 15 s, search. Buttons are found by position under the time labels.
 */
public class RecordingPlayerPage extends BasePage {

    private static final By TIMES = AppiumBy.androidUIAutomator("new UiSelector().textMatches(\"^\\d\\d:\\d\\d$\")");

    public void openFilesTab() {
        tap(AppiumBy.xpath("(//android.view.ViewGroup[@content-desc='Files'])[last()]"));
        if (!appears(TIMES, 15)) {
            throw new IllegalStateException("The audio player is not shown on Files. On screen: " + describeScreen());
        }
    }

    private List<WebElement> times() {
        List<WebElement> t = new ArrayList<>(driver.findElements(TIMES));
        t.sort(Comparator.comparingInt(e -> e.getRect().x));
        return t;
    }

    private static int seconds(String mmss) {
        String[] p = mmss.split(":");
        return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
    }

    public int currentSeconds() {
        return seconds(times().get(0).getText());
    }

    public int lengthSeconds() {
        List<WebElement> t = times();
        return seconds(t.get(t.size() - 1).getText());
    }

    /** The five control buttons under the time labels, left to right. */
    private List<WebElement> controls() {
        Rectangle time = times().get(0).getRect();
        List<WebElement> row = new ArrayList<>();
        for (WebElement e : unlabeledTappables()) {
            Rectangle r = e.getRect();
            if (r.y > time.y + time.height - 5 && r.y < time.y + time.height + 160) {
                row.add(e);
            }
        }
        row.sort(Comparator.comparingInt(e -> e.getRect().x));
        if (row.size() < 5) {
            throw new IllegalStateException("Expected 5 player buttons, found " + row.size() + ". On screen: " + describeScreen());
        }
        return row;
    }

    public void tapPlayPause() {
        tapCentre(controls().get(2));
    }

    public void tapForward15() {
        tapCentre(controls().get(3));
    }

    /** Taps the waveform at a fraction of its width (0.75 = three quarters in). */
    public void tapWaveformAt(double fraction) {
        Rectangle time = times().get(0).getRect();
        WebElement wave = null;
        for (WebElement e : unlabeledTappables()) {
            Rectangle r = e.getRect();
            if (r.y + r.height <= time.y + 5 && r.y + r.height > time.y - 40 && r.width > 300) {
                wave = e;
            }
        }
        if (wave == null) {
            throw new IllegalStateException("Waveform not found above the player times");
        }
        Rectangle r = wave.getRect();
        int x = r.x + (int) (r.width * fraction);
        Log.info("Tapping the waveform at " + (int) (fraction * 100) + "%");
        driver.executeScript("mobile: clickGesture", java.util.Map.of("x", x, "y", r.y + r.height / 2));
    }

    public void waitSeconds(int s) {
        try {
            Thread.sleep(s * 1000L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
