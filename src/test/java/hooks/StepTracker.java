package hooks;

import io.cucumber.plugin.ConcurrentEventListener;
import io.cucumber.plugin.event.EventPublisher;
import io.cucumber.plugin.event.HookTestStep;
import io.cucumber.plugin.event.PickleStepTestStep;
import io.cucumber.plugin.event.Status;
import io.cucumber.plugin.event.TestCaseStarted;
import io.cucumber.plugin.event.TestStepFinished;

/**
 * Cucumber plugin (registered in TestRunner) that remembers which step failed and why,
 * so Hooks can print a readable failure summary. Cucumber's Scenario object does not expose the failed step.
 */
public class StepTracker implements ConcurrentEventListener {

    /** What failed in the current scenario; null fields while nothing has failed. */
    public static final class Failure {
        public String step;
        public Throwable error;
    }

    private static final ThreadLocal<Failure> CURRENT = ThreadLocal.withInitial(Failure::new);

    public static Failure current() {
        return CURRENT.get();
    }

    @Override
    public void setEventPublisher(EventPublisher publisher) {
        publisher.registerHandlerFor(TestCaseStarted.class, event -> CURRENT.set(new Failure()));
        publisher.registerHandlerFor(TestStepFinished.class, this::onStepFinished);
    }

    private void onStepFinished(TestStepFinished event) {
        Failure failure = CURRENT.get();
        if (event.getResult().getStatus() != Status.FAILED || failure.step != null) {
            return; // keep the first failure: later ones are usually consequences of it
        }
        if (event.getTestStep() instanceof PickleStepTestStep step) {
            failure.step = step.getStep().getKeyword() + step.getStep().getText() + "  (line " + step.getStep().getLine() + ")";
        } else if (event.getTestStep() instanceof HookTestStep hook) {
            failure.step = "Hook " + hook.getCodeLocation() + " (set-up / clean-up around the scenario)";
        }
        failure.error = event.getResult().getError();
    }
}
