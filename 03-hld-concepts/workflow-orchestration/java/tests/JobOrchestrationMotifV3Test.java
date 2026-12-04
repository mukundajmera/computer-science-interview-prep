import java.util.Arrays;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the v3-production JobOrchestrationMotif: step accumulation in
 * insertion order.
 */
public class JobOrchestrationMotifV3Test {

    @Test
    public void testStepsAccumulateInOrder() {
        JobOrchestrationMotif job = new JobOrchestrationMotif();
        job.addStep("extract");
        job.addStep("transform");
        job.addStep("load");
        assertEquals(Arrays.asList("extract", "transform", "load"), job.getSteps());
    }

    @Test
    public void testNewJobHasNoSteps() {
        JobOrchestrationMotif job = new JobOrchestrationMotif();
        assertTrue(job.getSteps().isEmpty());
    }

    @Test
    public void testDuplicateStepIsKept() {
        // Pinned as current behavior: addStep does no dedup, so a repeated
        // step name appears twice.
        JobOrchestrationMotif job = new JobOrchestrationMotif();
        job.addStep("retryable-step");
        job.addStep("retryable-step");
        assertEquals(2, job.getSteps().size());
    }
}
