import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class SagaStepRunnerTest {

    private static class MockStep implements SagaStepRunner.WorkflowStep {
        private final String name;
        private final boolean shouldFail;
        private boolean executed = false;
        private boolean compensated = false;

        public MockStep(String name, boolean shouldFail) {
            this.name = name;
            this.shouldFail = shouldFail;
        }

        public String name() { return name; }
        public void execute() {
            if (shouldFail) throw new RuntimeException("Fail: " + name);
            executed = true;
        }
        public void compensate() { compensated = true; }
    }

    @Test
    public void testRunSuccessfulWorkflow() {
        SagaStepRunner runner = new SagaStepRunner();
        List<SagaStepRunner.WorkflowStep> steps = new ArrayList<>();
        steps.add(new MockStep("Step1", false));
        
        SagaStepRunner.ExecutionResult result = runner.run(steps);
        
        Assertions.assertTrue(result.success);
        Assertions.assertEquals("completed", result.message);
        Assertions.assertEquals(0, result.compensatedSteps.size());
    }

    @Test
    public void testRunEmptyWorkflow() {
        SagaStepRunner runner = new SagaStepRunner();
        List<SagaStepRunner.WorkflowStep> steps = new ArrayList<>();
        
        SagaStepRunner.ExecutionResult result = runner.run(steps);
        
        Assertions.assertTrue(result.success);
        Assertions.assertEquals("completed", result.message);
    }

    @Test
    public void testRunFailureTriggersCompensationInReverseOrder() {
        SagaStepRunner runner = new SagaStepRunner();
        MockStep step1 = new MockStep("Step1", false);
        MockStep step2 = new MockStep("Step2", true);
        List<SagaStepRunner.WorkflowStep> steps = new ArrayList<>();
        steps.add(step1);
        steps.add(step2);
        
        SagaStepRunner.ExecutionResult result = runner.run(steps);
        
        Assertions.assertFalse(result.success);
        Assertions.assertEquals("Fail: Step2", result.message);
        Assertions.assertEquals(1, result.compensatedSteps.size());
        Assertions.assertEquals("Step1", result.compensatedSteps.get(0));
    }
}
