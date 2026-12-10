import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Tests for the v1-simple SagaStepRunner: success path, reverse-order
 * compensation of completed steps on failure, and that the failing step
 * itself is not compensated.
 */
public class SagaStepRunnerV1Test {

    private static final class Step implements SagaStepRunner.WorkflowStep {
        private final String name;
        private final boolean fails;
        private final List<String> log;

        Step(String name, boolean fails, List<String> log) {
            this.name = name;
            this.fails = fails;
            this.log = log;
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public void execute() {
            if (fails) {
                throw new IllegalStateException(name + " failed");
            }
            log.add("do:" + name);
        }

        @Override
        public void compensate() {
            log.add("undo:" + name);
        }
    }

    @Test
    public void testAllStepsSucceedWithoutCompensation() {
        List<String> log = new ArrayList<>();
        SagaStepRunner.ExecutionResult result = new SagaStepRunner().run(Arrays.asList(
                new Step("reserve", false, log), new Step("charge", false, log)));
        assertTrue(result.success);
        assertEquals("completed", result.message);
        assertTrue(result.compensatedSteps.isEmpty());
        assertEquals(Arrays.asList("do:reserve", "do:charge"), log);
    }

    @Test
    public void testFailureCompensatesCompletedStepsInReverseOrder() {
        List<String> log = new ArrayList<>();
        SagaStepRunner.ExecutionResult result = new SagaStepRunner().run(Arrays.asList(
                new Step("reserve", false, log), new Step("charge", false, log),
                new Step("ship", true, log)));
        assertFalse(result.success);
        assertEquals("ship failed", result.message);
        assertEquals(Arrays.asList("charge", "reserve"), result.compensatedSteps);
        assertEquals(Arrays.asList("do:reserve", "do:charge", "undo:charge", "undo:reserve"), log);
    }

    @Test
    public void testFirstStepFailureCompensatesNothing() {
        List<String> log = new ArrayList<>();
        SagaStepRunner.ExecutionResult result = new SagaStepRunner().run(Arrays.asList(
                new Step("reserve", true, log)));
        assertFalse(result.success);
        assertTrue(result.compensatedSteps.isEmpty());
        assertTrue(log.isEmpty());
    }
}
