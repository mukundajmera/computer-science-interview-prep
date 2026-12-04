import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the v3-production DurableWorkflowOrchestrator: idempotent start
 * and checkpoint resume.
 */
public class DurableWorkflowOrchestratorV3Test {

    @Test
    public void testStartIsIdempotent() {
        DurableWorkflowOrchestrator orch = new DurableWorkflowOrchestrator();
        String first = orch.start("idem-1", "wf-A");
        String second = orch.start("idem-1", "wf-B");
        assertEquals("wf-A", first);
        assertEquals("wf-A", second);
        // Pinned as current behavior: the first workflow id keeps winning on
        // later duplicates (putIfAbsent), so a third retry still returns wf-A.
        assertEquals("wf-A", orch.start("idem-1", "wf-C"));
    }

    @Test
    public void testDistinctKeysStartDistinctWorkflows() {
        DurableWorkflowOrchestrator orch = new DurableWorkflowOrchestrator();
        assertEquals("wf-A", orch.start("idem-1", "wf-A"));
        assertEquals("wf-B", orch.start("idem-2", "wf-B"));
        // A freshly started workflow resumes at checkpoint 0 (the explicit
        // init in start() is behaviorally equivalent to the resume default;
        // see findings F498).
        final long[] seen = {-1L};
        orch.resume("wf-B", (wfId, checkpoint) -> seen[0] = checkpoint);
        assertEquals(0L, seen[0]);
    }

    @Test
    public void testDuplicateStartKeepsTheStoredCheckpoint() {
        // Pinned as current behavior: a duplicate start() returns the first
        // workflow id without touching its stored checkpoint.
        DurableWorkflowOrchestrator orch = new DurableWorkflowOrchestrator();
        orch.start("idem-1", "wf-A");
        orch.checkpoint("wf-A", 5L);
        assertEquals("wf-A", orch.start("idem-1", "wf-B"));
        final long[] seen = {-1L};
        orch.resume("wf-A", (wfId, checkpoint) -> seen[0] = checkpoint);
        assertEquals(5L, seen[0]);
    }

    @Test
    public void testResumePassesStoredCheckpoint() {
        DurableWorkflowOrchestrator orch = new DurableWorkflowOrchestrator();
        orch.start("idem-1", "wf-A");
        orch.checkpoint("wf-A", 5L);
        final String[] seenWf = {null};
        final long[] seenCp = {-1L};
        orch.resume("wf-A", (wfId, checkpoint) -> { seenWf[0] = wfId; seenCp[0] = checkpoint; });
        assertEquals("wf-A", seenWf[0]);
        assertEquals(5L, seenCp[0]);
    }

    @Test
    public void testResumeUnknownWorkflowDefaultsToZero() {
        // Pinned as current behavior: resume() on an unknown workflow id
        // invokes the handler with checkpoint 0 (getOrDefault).
        DurableWorkflowOrchestrator orch = new DurableWorkflowOrchestrator();
        final long[] seen = {-1L};
        orch.resume("missing", (wfId, checkpoint) -> seen[0] = checkpoint);
        assertEquals(0L, seen[0]);
    }
}
