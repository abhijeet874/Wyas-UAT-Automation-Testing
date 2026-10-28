package pages.homefilter;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Log;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Home → filter button (unlabeled, right of "All Recordings") → "Filter" sheet: Date Range From / To
 * ("Select date" until picked, then "15 Oct 2026"), `Clear`, `Apply Filter`. A date field opens a calendar whose
 * days are Buttons with resource-id "undefined.day_YYYY-MM-DD". No match → "No Recordings Match The Filter".
 * Note (2026-10-15): `Clear` only takes effect together with `Apply Filter`.
 */
public class HomeFilterPage extends BasePage {

    // "Recordings" (with the count next to it) since app 1.0.8, "All Recordings" before
    private static final By ALL_RECORDINGS = AppiumBy.xpath("//android.widget.TextView[@text='All Recordings' or @text='Recordings']");
    private static final By DATE_RANGE = text("Date Range");
    private static final By APPLY = desc("Apply Filter");
    private static final By CLEAR = desc("Clear");
    private static final By DATE_FIELDS = AppiumBy.androidUIAutomator(
            "new UiSelector().clickable(true).descriptionMatches(\"Select date|\\d{2} [A-Z][a-z]{2} \\d{4}\")");
    private static final By NO_MATCH = text("No Recordings Match The Filter");
    private static final By DATE_HEADERS = AppiumBy.androidUIAutomator(
            "new UiSelector().textMatches(\"\\d{2} [A-Z][a-z]{2} \\d{4}\")");
    private static final DateTimeFormatter HEADER = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    public void openFilter() {
        // App 1.0.8: a labelled "Filter" button next to "Recordings"; older builds: unlabeled, right of "All Recordings"
        // (its label may change once a filter is applied, so any label starting with "Filter")
        By filterButton = AppiumBy.xpath("//android.widget.Button[starts-with(@content-desc,'Filter')]");
        if (appears(filterButton, 10)) {
            tapCentre(driver.findElement(filterButton));
        } else {
            tapCentre(unlabeledRightOf(ALL_RECORDINGS));
        }
        if (!appears(DATE_RANGE, 10)) {
            throw new IllegalStateException("The Filter sheet did not open. On screen: " + describeScreen());
        }
    }

    public boolean showsDateRangeFields() {
        return isVisible(text("From")) && isVisible(text("To")) && isVisible(APPLY) && isVisible(CLEAR)
                && driver.findElements(DATE_FIELDS).size() == 2;
    }

    /** Picks From and To in the calendar (both must be in the month the calendar opens on). */
    public void setRange(LocalDate from, LocalDate to) {
        Log.info("Filter: " + from + " → " + to);
        pickDate(0, from);
        pickDate(1, to);
    }

    private void pickDate(int field, LocalDate date) {
        List<WebElement> fields = driver.findElements(DATE_FIELDS);
        fields.get(field).click();
        By day = AppiumBy.xpath("//android.widget.Button[@resource-id='undefined.day_" + date + "']");
        if (!appears(day, 10)) {
            throw new IllegalStateException("Day " + date + " is not shown in the calendar. On screen: " + describeScreen());
        }
        tap(day);
        appears(DATE_RANGE, 5);
    }

    public void apply() {
        tap(APPLY);
        disappears(DATE_RANGE, 10);
    }

    /** Clear + Apply Filter (Clear alone does not change the list). */
    public void clearAndApply() {
        tap(CLEAR);
        // App 1.0.8: Clear closes the sheet and removes the filter at once; older builds also needed Apply Filter
        if (appears(APPLY, 3) && Boolean.parseBoolean(driver.findElement(APPLY).getAttribute("enabled"))) {
            tap(APPLY);
        }
        disappears(DATE_RANGE, 10);
    }

    /** Date headers in the visible list, e.g. ["15 Oct 2026", "09 Oct 2026"]. */
    public Set<String> dateHeaders() {
        appears(DATE_HEADERS, 5);
        Set<String> headers = new LinkedHashSet<>();
        for (WebElement e : driver.findElements(DATE_HEADERS)) {
            headers.add(e.getText());
        }
        return headers;
    }

    public boolean showsNoMatch() {
        return isVisible(NO_MATCH);
    }

    public static String header(LocalDate date) {
        return date.format(HEADER);
    }
}
