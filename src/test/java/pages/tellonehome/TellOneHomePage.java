package pages.tellonehome;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Log;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Bottom `TellOne` tab (app 1.0.8, explored 2026-10-28): "This week: N words", one Button per day
 * ("Mon: 0 words" … "Sun: 0 words"; tapping one shows that day's count on top), "History" + its count, `Manage`
 * (opens "TellOne settings"), `Filter` (sheet: Date range "From date, Select date" / "To date, Select date",
 * Sort `Newest first` / `Oldest first`, `Clear all` disabled until something is chosen), floating `Dictate`.
 * With no dictations: "Nothing dictated yet". History entries only come from spoken dictation.
 */
public class TellOneHomePage extends BasePage {

    private static final By TAB = AppiumBy.xpath("//android.view.View[@content-desc='TellOne']");
    private static final By MANAGE = desc("Manage");
    private static final By FILTER = desc("Filter");
    private static final By DICTATE = desc("Dictate");
    private static final By HISTORY = text("History");
    private static final By NOTHING_DICTATED = text("Nothing dictated yet");
    private static final By WEEK = AppiumBy.xpath("//*[starts-with(@content-desc,'This week: ') or starts-with(@text,'This week')]");
    private static final By DAY_BARS = AppiumBy.androidUIAutomator(
            "new UiSelector().className(\"android.widget.Button\").descriptionMatches(\"^(Mon|Tue|Wed|Thu|Fri|Sat|Sun): \\d+ words?$\")");
    private static final By SETTINGS_TITLE = desc("TellOne settings");

    public void open() {
        for (int attempt = 0; attempt < 3 && !isVisible(MANAGE); attempt++) {
            tap(TAB);
            appears(MANAGE, 5);
        }
        if (!appears(MANAGE, 5)) {
            throw new IllegalStateException("The TellOne tab did not open. On screen: " + describeScreen());
        }
        dismissTipIfShown();
    }

    public boolean showsWeekTotal() {
        return appears(WEEK, 5);
    }

    public boolean showsHistoryManageFilterDictate() {
        return isVisible(HISTORY) && isVisible(MANAGE) && isVisible(FILTER) && isVisible(DICTATE);
    }

    /** Day bars as their labels, e.g. ["Mon: 0 words", …]. */
    public List<String> dayBars() {
        appears(DAY_BARS, 5);
        List<String> labels = new ArrayList<>();
        for (WebElement e : driver.findElements(DAY_BARS)) {
            labels.add(e.getAttribute("content-desc"));
        }
        return labels;
    }

    /** Taps the bar and returns true when its label then also shows as the heading (bar + heading = 2 elements). */
    public boolean tapDayBarAndSeeItOnTop(String label) {
        Log.info("TellOne: tapping the day bar '" + label + "'");
        tap(desc(label));
        pause(1000);
        return driver.findElements(AppiumBy.xpath("//*[@content-desc=\"" + label + "\" or @text=\"" + label + "\"]")).size() >= 2;
    }

    /** The number next to "History" (0 when nothing was dictated). */
    public int historyCount() {
        WebElement next = waitForVisible(AppiumBy.xpath("(//*[@text='History']/following::android.widget.TextView)[1]"));
        Matcher m = Pattern.compile("^(\\d+)$").matcher(next.getText().trim());
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    public boolean showsNothingDictated() {
        return appears(NOTHING_DICTATED, 5);
    }

    public void openFilter() {
        tap(FILTER);
        if (!appears(desc("Newest first"), 10)) {
            throw new IllegalStateException("The TellOne Filter sheet did not open. On screen: " + describeScreen());
        }
    }

    public boolean filterShows(String label) {
        return isVisible(desc(label));
    }

    public boolean isClearAllEnabled() {
        return Boolean.parseBoolean(waitForVisible(desc("Clear all")).getAttribute("enabled"));
    }

    public void closeSheet() {
        driver.navigate().back();
        appears(MANAGE, 5);
    }

    public void openSettingsWithManage() {
        tap(MANAGE);
        if (!appears(SETTINGS_TITLE, 10)) {
            throw new IllegalStateException("Manage did not open TellOne settings. On screen: " + describeScreen());
        }
    }

    public boolean isSettingsOpen() {
        return appears(SETTINGS_TITLE, 10);
    }

    protected static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
