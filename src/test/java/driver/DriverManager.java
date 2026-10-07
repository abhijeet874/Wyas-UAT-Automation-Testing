package driver;

import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import utils.Config;

import java.net.MalformedURLException;
import java.net.URI;
import java.time.Duration;

/**
 * Creates and holds the Appium session for the current scenario.
 * The app keeps its data (noReset), so a login and Bluetooth pairing done by hand stay in place.
 */
public final class DriverManager {

    private static final ThreadLocal<AndroidDriver> DRIVER = new ThreadLocal<>();

    private DriverManager() {
    }

    public static AndroidDriver getDriver() {
        AndroidDriver driver = DRIVER.get();
        if (driver == null) {
            throw new IllegalStateException("Driver not started. Is the Hooks class in the Cucumber glue?");
        }
        return driver;
    }

    public static void startDriver() throws MalformedURLException {
        UiAutomator2Options options = new UiAutomator2Options()
                .setDeviceName(Config.get("deviceName"))
                .setPlatformVersion(Config.get("platformVersion"))
                .setAppPackage(Config.get("appPackage"))
                .setAppActivity(Config.get("appActivity"))
                .setNoReset(true)
                .setFullReset(false)
                .setAutoGrantPermissions(true)
                .setNewCommandTimeout(Duration.ofSeconds(300));

        // The app is React Native with animations, so don't wait for the screen to be fully idle
        options.setCapability("appium:waitForIdleTimeout", 0);

        String udid = Config.get("udid");
        if (!udid.isEmpty()) {
            options.setUdid(udid);
        }

        AndroidDriver driver = new AndroidDriver(URI.create(Config.get("appiumUrl")).toURL(), options);
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(Config.getInt("implicitWait")));
        DRIVER.set(driver);
    }

    public static void quitDriver() {
        AndroidDriver driver = DRIVER.get();
        if (driver != null) {
            driver.quit();
            DRIVER.remove();
        }
    }
}
