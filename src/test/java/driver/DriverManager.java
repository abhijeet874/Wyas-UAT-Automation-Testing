package driver;

import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import utils.Adb;
import utils.Config;
import utils.Log;

import java.net.MalformedURLException;
import java.net.URI;
import java.time.Duration;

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

    public static void startDriver(boolean closeAppAtEnd) throws MalformedURLException {
        grantAppPermissions();
        UiAutomator2Options options = new UiAutomator2Options()
                .setDeviceName(Config.get("deviceName"))
                .setAppPackage(Config.get("appPackage"))
                .setAppActivity(Config.get("appActivity"))
                .setNoReset(true)
                .setFullReset(false)
                .setAutoGrantPermissions(true)
                .setNewCommandTimeout(Duration.ofSeconds(300));

        options.setCapability("appium:waitForIdleTimeout", 0);

        options.setCapability("appium:autoLaunch", false);
        options.setCapability("appium:shouldTerminateApp", closeAppAtEnd);

        options.setCapability("appium:adbExecTimeout", Config.getInt("appLaunchTimeout") * 1000);

        options.setCapability("appium:ignoreHiddenApiPolicyError", true);

        String platformVersion = Config.get("platformVersion");
        if (!platformVersion.isEmpty()) {
            options.setPlatformVersion(platformVersion);
        }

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

        driver.setSetting("enableMultiWindows", true);

        driver.setSetting("enforceXPath1", true);
        DRIVER.set(driver);
        launchFromLauncher(driver);
    }

    private static void launchFromLauncher(AndroidDriver driver) {
        String pkg = Config.get("appPackage");
        String activity = Config.get("appActivity");
        String udid = Config.get("udid");

        try { driver.terminateApp(pkg); } catch (Exception ignored) {}

        driver.executeScript("mobile: pressKey", java.util.Map.of("keycode", 3));
        pause(1000);

        Adb.run(udid.isBlank() ? null : udid,
            "shell", "am", "start",
            "-n", pkg + "/" + activity,
            "-a", "android.intent.action.MAIN",
            "-c", "android.intent.category.LAUNCHER");

        pause(2000);
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static void quitDriver() {
        AndroidDriver driver = DRIVER.get();
        if (driver != null) {
            driver.quit();
            DRIVER.remove();
        }
    }
}
