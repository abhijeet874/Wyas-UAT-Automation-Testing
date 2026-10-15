package utils;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Reads values from src/test/resources/config.properties, plus credentials.properties
 * (login details, kept out of git). A -D system property with the same key wins, e.g. mvn test -Dudid=XXXX
 */
public final class Config {

    private static final Properties PROPS = new Properties();

    static {
        load("config.properties", true);
        load("credentials.properties", false);
    }

    private Config() {
    }

    private static void load(String file, boolean required) {
        try (InputStream in = Config.class.getClassLoader().getResourceAsStream(file)) {
            if (in == null) {
                if (required) {
                    throw new IllegalStateException(file + " not found in src/test/resources");
                }
                return;
            }
            PROPS.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + file, e);
        }
    }

    /** Returns the value, or an empty string if it is not set. */
    public static String get(String key) {
        String value = System.getProperty(key, PROPS.getProperty(key, ""));
        return value.trim();
    }

    /** Like get(), but fails with a clear message when the value is missing. */
    public static String require(String key) {
        String value = get(key);
        if (value.isEmpty()) {
            throw new IllegalStateException("'" + key + "' is not set. Add it to src/test/resources/"
                    + (key.startsWith("login") ? "credentials.properties (see credentials.example.properties)"
                    : "config.properties"));
        }
        return value;
    }

    public static int getInt(String key) {
        return Integer.parseInt(get(key));
    }
}
