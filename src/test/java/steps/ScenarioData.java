package steps;

import java.util.ArrayList;
import java.util.List;

/**
 * What one scenario created, shared between step classes (e.g. ImportFileSteps imports a file that
 * SummarySteps then summarises) and used by the clean-up hook. Reset before every scenario.
 */
public final class ScenarioData {

    private static final ThreadLocal<ScenarioData> CURRENT = ThreadLocal.withInitial(ScenarioData::new);

    /** Name the imported file got in the app (file name without extension). */
    public String importedName;
    /** Card label of the imported recording on Home. */
    public String importedLabel;
    /**
     * End of the imported card's label, e.g. ", 29 sec, 6:32 PM": length + import time. It stays the same when the
     * AI renames the recording after a summary, so clean-up can still find the card.
     */
    public String importedLabelEnd;
    /** Pending Generation count read before the import. */
    public int pendingGenerationBefore = -1;
    /** Starts of card labels to delete at the end (file names, and AI titles after a summary). */
    public final List<String> recordingsToDelete = new ArrayList<>();
    /** True once the scenario itself removed its recording's file from the device (clean-up then deletes from the cloud only). */
    public boolean deviceFileGone;
    /** Test audio files copied to the phone (removed at the end). */
    public final List<String> filesOnPhone = new ArrayList<>();

    private ScenarioData() {
    }

    public static ScenarioData get() {
        return CURRENT.get();
    }

    public static void reset() {
        CURRENT.set(new ScenarioData());
    }
}
