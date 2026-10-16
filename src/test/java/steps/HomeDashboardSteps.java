package steps;

import io.cucumber.java.en.Then;
import org.testng.Assert;
import pages.device.DevicePage;
import pages.homedashboard.HomeDashboardPage;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Steps for home_dashboard.feature. Nothing is fixed: names, battery and counts are read from the screen. */
public class HomeDashboardSteps {

    private final HomeDashboardPage page = new HomeDashboardPage();

    @Then("Home shows the connected device's name and battery, same as My Devices")
    public void homeShowsDeviceNameAndBattery() {
        page.relaunchApp();
        String[] chip = page.deviceChip();
        DevicePage devices = new DevicePage();
        devices.openMyDevices();
        DevicePage.Device device = devices.connectedDevice();
        String card = devices.connectedCardLabel();
        Matcher battery = Pattern.compile(", (\\d+)%").matcher(card);
        Assert.assertEquals(chip[0], device.name(), "Device name on Home vs My Devices");
        Assert.assertTrue(battery.find(), "No battery % on the My Devices card: " + card);
        Assert.assertEquals(chip[1], battery.group(1), "Battery % on Home vs My Devices");
    }

    @Then("the {string} card count matches its list")
    public void cardCountMatchesList(String cardName) {
        page.relaunchApp();
        int inList = page.openAndCountWaiting(cardName);
        page.relaunchApp();
        // Right after launch the cards show 0 until the device has synced: give the card time to catch up
        long end = System.currentTimeMillis() + 30_000;
        int onCard;
        do {
            onCard = cardName.equals("Pending Import") ? page.pendingImportOnCard() : page.pendingGenerationOnCard();
            if (onCard == inList) {
                break;
            }
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        } while (System.currentTimeMillis() < end);
        Assert.assertEquals(onCard, inList, cardName + ": Home card count vs list count (\"files waiting\")");
    }
}
