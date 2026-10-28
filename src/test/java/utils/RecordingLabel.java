package utils;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads Home recording card labels. Two formats are supported:
 * - app 1.0.8 (2026-10-22): "<name>, <source> · <time>, <length>", e.g. "oneverse_x, Note · 2:53 PM, 29 sec"
 *   (a narrow no-break space U+202F before AM/PM and a hair space U+200A before "sec");
 * - app 1.0.6: "<name>, <length>, <time>", e.g. "16 Oct 26  5:01 PM, 41 sec, 5:01 PM".
 * In a folder the label starts with the folder name ("<folder>, <name>, …").
 */
public final class RecordingLabel {

    private static final String SPACE = "[\\s\\u00A0\\u202F\\u200A]*";
    // length: "29 sec", "1 min 5 sec", "02:57 min"
    private static final Pattern END_NEW = Pattern.compile("(, [^,]*·[^,]*, [0-9:]+" + SPACE + "(?:sec|min|s|m)(?:" + SPACE
            + "\\d+" + SPACE + "(?:sec|s))?)$");
    private static final Pattern END_OLD = Pattern.compile("(, [0-9:]+ (?:sec|min), [^,]+)$");
    private static final Pattern TIME = Pattern.compile("(\\d{1,2}:\\d{2})" + SPACE + "([AaPp][Mm])");
    private static final Pattern SECONDS = Pattern.compile(", (?:(\\d+)" + SPACE + "min" + SPACE + ")?(\\d+)" + SPACE + "(?:sec|s)\\b");

    private static final Pattern MINUTES_ONLY = Pattern.compile(", (\\d+)" + SPACE + "min" + SPACE + "$");

    private RecordingLabel() {
    }

    /**
     * The end of the label after the name, e.g. ", Note · 2:53 PM, 29 sec". It survives the AI rename after a
     * summary, so it identifies a test's own card. Null when the label has neither format.
     */
    public static String end(String label) {
        for (Pattern p : new Pattern[]{END_NEW, END_OLD}) {
            Matcher m = p.matcher(label);
            if (m.find()) {
                return m.group(1);
            }
        }
        return null;
    }

    /** The time the card shows (the last "h:mm AM/PM" in the label), or null. */
    public static LocalTime time(String label) {
        Matcher m = TIME.matcher(label);
        String last = null;
        while (m.find()) {
            last = m.group(1) + " " + m.group(2).toUpperCase(Locale.ENGLISH);
        }
        return last == null ? null : LocalTime.parse(last, DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH));
    }

    /** Length in seconds for "…, 29 sec" / "…, 1 min 5 sec" labels, or -1 (unknown). */
    public static int seconds(String label) {
        Matcher m = SECONDS.matcher(label);
        if (!m.find()) {
            Matcher whole = MINUTES_ONLY.matcher(label);
            return whole.find() ? Integer.parseInt(whole.group(1)) * 60 : -1;
        }
        int minutes = m.group(1) == null ? 0 : Integer.parseInt(m.group(1));
        return minutes * 60 + Integer.parseInt(m.group(2));
    }

    /** True for a recording card label (either format). */
    public static boolean isRecordingCard(String label) {
        return label != null && end(label) != null;
    }
}
