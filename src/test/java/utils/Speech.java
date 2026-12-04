package utils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

public final class Speech {

    private Speech() {
    }

    /**
     * Speaks the sentence through the PC speakers (Windows speech synthesis); the phone's microphone hears it.
     * A silent lead-in lets the speaker output start up first, otherwise the first syllables are cut off.
     */
    public static void say(String sentence) {
        if (!System.getProperty("os.name", "").toLowerCase().contains("win")) {
            throw new IllegalStateException("Speaking to the phone needs Windows speech synthesis (System.Speech)");
        }
        Log.info("Speaking to the phone: " + sentence);
        String escaped = sentence.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("'", "''");
        String script = "Add-Type -AssemblyName System.Speech; "
                + "$s = New-Object System.Speech.Synthesis.SpeechSynthesizer; "
                + "$s.Volume = 100; $s.Rate = -1; "
                + "$s.SpeakSsml('<speak version=\"1.0\" xml:lang=\"en-US\" "
                + "xmlns=\"http://www.w3.org/2001/10/synthesis\"><break time=\"1000ms\"/>" + escaped + "</speak>')";
        String encoded = Base64.getEncoder().encodeToString(script.getBytes(StandardCharsets.UTF_16LE));
        try {
            Process process = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive",
                    "-EncodedCommand", encoded).redirectErrorStream(true).start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            if (!process.waitFor(60, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IllegalStateException("The PC took more than 60 s to speak: " + sentence);
            }
            if (process.exitValue() != 0) {
                throw new IllegalStateException("The PC could not speak (exit " + process.exitValue() + "): " + output);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not start PowerShell to speak: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while the PC was speaking", e);
        }
    }
}
