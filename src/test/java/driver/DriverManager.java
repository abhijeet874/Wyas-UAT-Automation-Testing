package driver;

import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import utils.Adb;
import utils.Config;
import utils.Log;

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

    public static boolean isStarted() {
        return DRIVER.get() != null;
    }

    private static boolean permissionsGranted;

    /**
     * A new app build installed from scratch loses its permissions (mic, notifications, "show over other apps"),
     * and the recording tests then stop at Android pop-ups. Granted once per run, before the first session.
     */
    private static synchronized void grantAppPermissions() {
        if (permissionsGranted) {
            return;
        }
        String udid = Config.get("udid");
        String app = Config.get("appPackage");
        Adb.run(udid, "shell", "pm", "grant", app, "android.permission.RECORD_AUDIO");
        Adb.run(udid, "shell", "pm", "grant", app, "android.permission.POST_NOTIFICATIONS");
        Adb.run(udid, "shell", "appops", "set", app, "SYSTEM_ALERT_WINDOW", "allow");
        Log.info("Permissions granted to " + app + ": microphone, notifications, show over other apps");
        permissionsGranted = true;
    }

    public static void startDriver() throws MalformedURLException {
        grantAppPermissions();
        UiAutomator2Options options = new UiAutomator2Options()
                .setDeviceName(Config.get("deviceName"))
                .setAppPackage(Config.get("appPackage"))
                .setAppActivity(Config.get("appActivity"))
                .setNoReset(true)
                .setFullReset(false)
                .setAutoGrantPermissions(true)
                .setNewCommandTimeout(Duration.ofSeconds(300));

        // The app is React Native with animations, so don't wait for the screen to be fully idle
        options.setCapability("appium:waitForIdleTimeout", 0);
        // Cold-start the app for every scenario (it reopens on Home), and close it at the end,
        // so one scenario never starts on the tab the previous one left open
        options.setCapability("appium:forceAppLaunch", true);
        options.setCapability("appium:shouldTerminateApp", true);
        // Slower phones can take more than Appium's default 20 s to launch the app
        options.setCapability("appium:adbExecTimeout", Config.getInt("appLaunchTimeout") * 1000);

        String platformVersion = Config.get("platformVersion");
        if (!platformVersion.isEmpty()) {
            options.setPlatformVersion(platformVersion);
        }

        // Lock-screen PIN (credentials.properties): Appium unlocks the phone with it at session start and on unlockDevice()
        String pin = Config.get("phonePin");
        if (!pin.isEmpty()) {
            options.setCapability("appium:unlockType", "pin");
            options.setCapability("appium:unlockKey", pin);
        }

        String udid = Config.get("udid");
        if (!udid.isEmpty()) {
            options.setUdid(udid);
        }

        AndroidDriver driver = new AndroidDriver(URI.create(Config.get("appiumUrl")).toURL(), options);
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(Config.getInt("implicitWait")));
        // Pop-ups such as "Delete Recording?" and some app-tour cards live in a separate window;
        // without this they are invisible to Appium (but still block taps)
        driver.setSetting("enableMultiWindows", true);
        // Appium's default XPath 2 engine crashes on some axes (e.g. preceding::) with this app's tree
        driver.setSetting("enforceXPath1", true);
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
