package utils;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Runs adb commands against the phone under test (file push/remove, package info). */
public final class Adb {

    private Adb() {
    }

    /** adb from ANDROID_HOME, the default macOS SDK folder, or the PATH; on Windows the file is adb.exe. */
    public static String path() {
        for (String home : new String[]{System.getenv("ANDROID_HOME"), System.getenv("ANDROID_SDK_ROOT"),
                System.getProperty("user.home") + "/Library/Android/sdk"}) {
            if (home == null) {
                continue;
            }
            for (String name : new String[]{"adb", "adb.exe"}) {
                File adb = new File(home, "platform-tools/" + name);
                if (adb.canExecute()) {
                    return adb.getPath();
                }
            }
        }
        return "adb";
    }

    /** Runs "adb -s <udid> <args…>" and returns its output (empty on error). */
    public static String run(String udid, String... args) {
        try {
            boolean pick = udid != null && !udid.isBlank(); // no udid: adb uses the only phone plugged in
            String[] command = new String[args.length + (pick ? 3 : 1)];
            command[0] = path();
            if (pick) {
                command[1] = "-s";
                command[2] = udid;
            }
            System.arraycopy(args, 0, command, pick ? 3 : 1, args.length);
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            StringBuilder out = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null && out.length() < 200_000) {
                    out.append(line).append('\n');
                }
            }
            process.waitFor();
            return out.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
