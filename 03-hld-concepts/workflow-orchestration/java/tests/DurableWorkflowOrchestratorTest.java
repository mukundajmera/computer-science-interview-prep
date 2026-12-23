import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class DurableWorkflowOrchestratorTest {

    @Test
    public void testStartAndResumeWorkflowSuccessfully() {
        DurableWorkflowOrchestrator orchestrator = new DurableWorkflowOrchestrator();
        String workflowId = "wf-123";
        
        String result = orchestrator.start("key-1", workflowId);
        orchestrator.checkpoint(workflowId, 50L);
        
        orchestrator.resume(workflowId, (id, checkpoint) -> {
            Assertions.assertEquals("wf-123", id);
            Assertions.assertEquals(50L, checkpoint);
        });
        
        Assertions.assertEquals("wf-123", result);
    }

    @Test
    public void testIdempotentStartReturnsExistingWorkflowId() {
        DurableWorkflowOrchestrator orchestrator = new DurableWorkflowOrchestrator();
        String key = "unique-key";
        
        orchestrator.start(key, "first-id");
        String result = orchestrator.start(key, "second-id");
        
        Assertions.assertEquals("first-id", result, "Should return the original workflow ID for the same idempotency key");
    }

    @Test
    public void testResumeWithNoCheckpointDefaultsToZero() {
        DurableWorkflowOrchestrator orchestrator = new DurableWorkflowOrchestrator();
        String workflowId = "new-wf";
        
        // Start without calling checkpoint
        orchestrator.start("key-2", workflowId);
        
        orchestrator.resume(workflowId, (id, checkpoint) -> {
            Assertions.assertEquals(0L, checkpoint, "New workflows should default to checkpoint 0");
        });
    }
}
