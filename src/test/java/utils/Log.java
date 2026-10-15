package utils;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Prints what the test is doing right now, so a long wait (app launch, OTP mail, rate limit)
 * shows up in the console instead of looking like a hang.
 */
public final class Log {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private Log() {
    }

    public static void info(String message) {
        System.out.println("    » " + LocalTime.now().format(TIME) + "  " + message);
        System.out.flush();
    }
}
