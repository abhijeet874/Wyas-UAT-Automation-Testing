package utils;

import org.openqa.selenium.json.Json;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A throw-away inbox on mail.tm (free temporary email, https://docs.mail.tm), used to sign up
 * and read the 6-digit OTP the app sends.
 * <p>
 * mail.tm rules learned the hard way:
 * - it rejects readable usernames ("dilipautomationtest"), so the name is 16 random letters/digits;
 * - it allows about one new inbox per minute, so a 429 reply is retried for up to 2 minutes.
 */
public class TempMail {

    private static final String API = "https://api.mail.tm";
    private static final Json JSON = new Json();
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern SIX_DIGITS = Pattern.compile("\\b(\\d{6})\\b");

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
    private final String address;
    private final String token;

    private TempMail(String address, String token) {
        this.address = address;
        this.token = token;
    }

    /** Creates a new empty inbox, e.g. k3m9q2pzx7a1w5e9@maxxspace.com. */
    public static TempMail createInbox() {
        TempMail client = new TempMail(null, null);
        String domain = (String) client.firstMember(client.call("GET", "/domains", null, null)).get("domain");
        String address = randomName() + "@" + domain;
        Log.info("Creating temporary inbox " + address + " on mail.tm");
        String password = randomName() + "Aa1!";
        String body = JSON.toJson(Map.of("address", address, "password", password));
        client.call("POST", "/accounts", body, null);
        String token = (String) client.call("POST", "/token", body, null).get("token");
        Log.info("Inbox ready");
        return new TempMail(address, token);
    }

    public String address() {
        return address;
    }

    /**
     * Waits for a mail whose subject contains the given text and returns the first 6-digit number in it.
     * Fails after the timeout.
     */
    public String waitForOtp(String subjectContains, int timeoutSeconds) {
        Log.info("Waiting for the OTP mail at " + address + " (up to " + timeoutSeconds + " s)");
        long start = System.currentTimeMillis();
        long end = start + timeoutSeconds * 1000L;
        long nextNote = start + 15_000;
        while (System.currentTimeMillis() < end) {
            for (Map<String, Object> message : members(call("GET", "/messages", null, token))) {
                String subject = String.valueOf(message.get("subject"));
                if (subject.contains(subjectContains)) {
                    Map<String, Object> full = call("GET", "/messages/" + message.get("id"), null, token);
                    Matcher otp = SIX_DIGITS.matcher(String.valueOf(full.get("text")));
                    if (otp.find()) {
                        Log.info("OTP mail arrived after " + (System.currentTimeMillis() - start) / 1000 + " s: " + otp.group(1));
                        return otp.group(1);
                    }
                }
            }
            if (System.currentTimeMillis() > nextNote) {
                Log.info("Still waiting for the OTP mail (" + (System.currentTimeMillis() - start) / 1000 + " s)");
                nextNote += 15_000;
            }
            pause(3);
        }
        throw new IllegalStateException("No mail with subject containing '" + subjectContains + "' reached "
                + address + " within " + timeoutSeconds + " s");
    }

    /** A received mail: sender, subject, plain text and HTML (mail.tm gives the HTML as a list of parts). */
    public record Mail(String from, String subject, String text, String html) { }

    /** Waits for a mail whose subject contains the given text (any case) and returns it. Fails after the timeout. */
    public Mail waitForMail(String subjectContains, int timeoutSeconds) {
        Log.info("Waiting for a mail '" + subjectContains + "' at " + address + " (up to " + timeoutSeconds + " s)");
        long start = System.currentTimeMillis();
        long end = start + timeoutSeconds * 1000L;
        long nextNote = start + 15_000;
        while (System.currentTimeMillis() < end) {
            for (Map<String, Object> message : members(call("GET", "/messages", null, token))) {
                String subject = String.valueOf(message.get("subject"));
                if (subject.toLowerCase().contains(subjectContains.toLowerCase())) {
                    Map<String, Object> full = call("GET", "/messages/" + message.get("id"), null, token);
                    Object from = full.get("from");
                    String sender = from instanceof Map<?, ?> f ? String.valueOf(f.get("address")) : String.valueOf(from);
                    Log.info("Mail arrived after " + (System.currentTimeMillis() - start) / 1000 + " s: '" + subject
                            + "' from " + sender);
                    Object html = full.get("html");
                    String htmlText = html instanceof java.util.List<?> parts
                            ? String.join("\n", parts.stream().map(String::valueOf).toList()) : String.valueOf(html);
                    return new Mail(sender, subject, String.valueOf(full.get("text")), htmlText);
                }
            }
            if (System.currentTimeMillis() > nextNote) {
                Log.info("Still waiting for the mail (" + (System.currentTimeMillis() - start) / 1000 + " s)");
                nextNote += 15_000;
            }
            pause(3);
        }
        throw new IllegalStateException("No mail with subject containing '" + subjectContains + "' reached "
                + address + " within " + timeoutSeconds + " s");
    }

    // ---- HTTP helpers ----

    private Map<String, Object> call(String method, String path, String body, String bearer) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(API + path))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));
        if (bearer != null) {
            request.header("Authorization", "Bearer " + bearer);
        }
        for (int attempt = 0; attempt < 9; attempt++) {
            try {
                HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 429) { // rate limit: about one new inbox per minute
                    Log.info("mail.tm is rate-limiting (429), retrying in 15 s");
                    pause(15);
                    continue;
                }
                if (response.statusCode() >= 300) {
                    throw new IllegalStateException("mail.tm " + method + " " + path + " -> "
                            + response.statusCode() + ": " + response.body());
                }
                return response.body().isEmpty() ? Map.of() : JSON.toType(response.body(), Json.MAP_TYPE);
            } catch (IOException e) {
                Log.info("mail.tm not reachable (" + e.getMessage() + "), retrying in 5 s");
                pause(5);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalStateException("mail.tm " + method + " " + path + " kept failing (rate limit or network)");
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> members(Map<String, Object> collection) {
        return (List<Map<String, Object>>) collection.get("hydra:member");
    }

    private Map<String, Object> firstMember(Map<String, Object> collection) {
        return members(collection).get(0);
    }

    private static String randomName() {
        String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder name = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            name.append(chars.charAt(RANDOM.nextInt(chars.length())));
        }
        return name.toString();
    }

    private static void pause(int seconds) {
        try {
            Thread.sleep(seconds * 1000L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
