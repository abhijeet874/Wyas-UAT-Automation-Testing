package pages.searchrecordings;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.WebElement;
import pages.BasePage;
import utils.Log;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Bottom `Search` tab (explored 2026-10-16), used by the search-recordings and search-filters modules:
 * EditText "Enter search term..." with an unlabeled ✕ (clear) at its right; chips `Recordings` (default),
 * `Transcriptions`, `Summaries`, `Folders` (the last one partly off screen until the chip row is swiped).
 * - The selected chip is filled dark grey; that is not in the page source, so it is read from screenshot pixels.
 *   An element click on a chip is often swallowed (first tap only closes the keyboard): chips get a plain tap at
 *   their centre, repeated until the chip is filled.
 * - Results: Recordings → cards "<name>, 29 sec, <time>"; Transcriptions → "<title>, Speaker 2 · 0:20 – 0:28, <text>";
 *   Summaries → "<title>, …<snippet>, <dd/mm/yyyy>"; Folders → "<name>, <n> items".
 * - No match: Recordings "No Recordings Found", Summaries "No Summary Results", Folders "No Matching Folders".
 * - ✕ empties the box (placeholder "Enter search term..." again) and the results go away.
 */
public class SearchRecordingsPage extends BasePage {

    public static final String PLACEHOLDER = "Enter search term...";

    private static final By SEARCH_TAB = desc("Search"); // round button top right on Home since app 1.0.8 (was a tab)
    private static final By INPUT = className("android.widget.EditText");

    public void openSearchTab() {
        // Right after a relaunch Home can ignore the first tap on a tab: tap again if needed
        // (Home itself has a "Search recordings" box since app 1.0.8, so the Search screen is recognised by its chips)
        By searchScreen = desc("Transcriptions");
        for (int attempt = 0; attempt < 3 && !isVisible(searchScreen); attempt++) {
            tap(SEARCH_TAB);
            appears(searchScreen, 5);
        }
        if (!appears(searchScreen, 10)) {
            throw new IllegalStateException("The Search tab did not open. On screen: " + describeScreen());
        }
        dismissTipIfShown();
    }

    /** Taps the chip (plain tap at its centre) until it shows as selected. */
    public void chooseFilter(String chip) {
        Log.info("Search: choosing the '" + chip + "' filter");
        for (int attempt = 1; attempt <= 3; attempt++) {
            WebElement element = waitForVisible(desc(chip));
            Rectangle r = element.getRect();
            int screenWidth = driver.manage().window().getSize().width;
            if (r.x + r.width >= screenWidth - 2) {
                // partly off screen: swipe the chip row to the left first
                // (swipeGesture does not move this row; a drag does)
                int y = r.y + r.height / 2;
                driver.executeScript("mobile: dragGesture", Map.of("startX", screenWidth * 5 / 6, "startY", y,
                        "endX", screenWidth / 5, "endY", y, "speed", 1500));
                pause(800);
                r = waitForVisible(desc(chip)).getRect();
            }
            driver.executeScript("mobile: clickGesture", Map.of("x", r.x + r.width / 2, "y", r.y + r.height / 2));
            pause(1200);
            if (isChipSelected(chip)) {
                return;
            }
        }
        throw new IllegalStateException("The '" + chip + "' filter could not be selected. On screen: " + describeScreen());
    }

    /** A selected chip is filled dark grey; an unselected one is light with a thin border. */
    public boolean isChipSelected(String chip) {
        Rectangle r = waitForVisible(desc(chip)).getRect();
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(driver.getScreenshotAs(OutputType.BYTES)));
            double scale = (double) image.getWidth() / driver.manage().window().getSize().width;
            // share of dark pixels inside the chip (away from the rounded ends): a selected chip is mostly grey,
            // its white label is only a small part; an unselected chip is almost all light
            int dark = 0;
            int count = 0;
            for (int x = r.x + r.height / 2; x < r.x + r.width - r.height / 2; x += 3) {
                for (int y = r.y + r.height / 4; y < r.y + r.height * 3 / 4; y += 3) {
                    int rgb = image.getRGB((int) (x * scale), (int) (y * scale));
                    if (((rgb >> 16 & 0xff) + (rgb >> 8 & 0xff) + (rgb & 0xff)) / 3 < 170) {
                        dark++;
                    }
                    count++;
                }
            }
            return count > 0 && dark * 100 / count > 40;
        } catch (IOException e) {
            return false;
        }
    }

    public void search(String term) {
        Log.info("Search: '" + term + "'");
        WebElement box = waitForVisible(INPUT);
        box.clear();
        box.sendKeys(term);
        pause(2500);
    }

    public String boxText() {
        return waitForVisible(INPUT).getText();
    }

    /** Taps the unlabeled ✕ at the right end of the search box. */
    public void clearWithCross() {
        Log.info("Search: tapping ✕ to clear the box");
        tapCentre(unlabeledRightOf(INPUT));
        pause(1500);
    }

    /** Waits for a result whose label contains this text. */
    public boolean showsResult(String part, int seconds) {
        return appears(AppiumBy.xpath("//android.view.ViewGroup[contains(@content-desc,'" + part + "')]"), seconds);
    }

    /** Labels of the result cards shown under the chips. */
    public List<String> resultLabels() {
        List<String> labels = new ArrayList<>();
        for (WebElement e : driver.findElements(AppiumBy.xpath(
                "//android.view.ViewGroup[@clickable='true' and contains(@content-desc,', ')]"))) {
            labels.add(e.getAttribute("content-desc"));
        }
        return labels;
    }

    public boolean showsMessage(String message, int seconds) {
        return appears(text(message), seconds);
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
