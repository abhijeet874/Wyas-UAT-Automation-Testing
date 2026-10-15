package utils;

import io.appium.java_client.android.AndroidDriver;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Which app build and phone a run is testing, read once per run. The app version changes with every
 * release, so it is read from the phone (adb dumpsys) instead of being written anywhere by hand.
 */
public final class AppInfo {

    private static String summary;

    private AppInfo() {
    }

    /** e.g. "com.fastor7.one 1.0.6 (build 29) on HMD Vibe2 5G, Android 16, serial SZ52…". */
    public static synchronized String summary(AndroidDriver driver) {
        if (summary == null) {
            Object udid = driver.getCapabilities().getCapability("appium:deviceUDID");
            Object model = driver.getCapabilities().getCapability("appium:deviceModel");
            Object android = driver.getCapabilities().getCapability("appium:platformVersion");
            String packageInfo = adb(udid, "shell", "dumpsys", "package", Config.get("appPackage"));
            summary = Config.get("appPackage") + " " + find(packageInfo, "versionName=(\\S+)")
                    + " (build " + find(packageInfo, "versionCode=(\\d+)") + ")"
                    + " on " + model + ", Android " + android + ", serial " + udid;
        }
        return summary;
    }

    /** Version name only, e.g. "1.0.6" (after summary() has run). */
    public static String versionName() {
        return summary == null ? "unknown" : summary.split(" ")[1];
    }

    private static String find(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        return m.find() ? m.group(1) : "unknown";
    }

    private static String adb(Object udid, String... args) {
        return Adb.run(String.valueOf(udid), args);
    }
}
