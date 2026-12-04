import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the v2-realistic WorkflowStateMachine: lifecycle transitions,
 * overwrite semantics on re-create, and the unknown-id lookup. Renamed from
 * the single-version WorkflowOrchestratorTest (Rule 5b); the original
 * create -> running assertions are kept in testCreateThenRunning.
 */
public class WorkflowStateMachineV2Test {

    @Test
    public void testCreateThenRunning() {
        WorkflowStateMachine machine = new WorkflowStateMachine();
        machine.create("wf-1");
        assertEquals(WorkflowStateMachine.WorkflowState.CREATED, machine.get("wf-1"));
        machine.markRunning("wf-1");
        assertEquals(WorkflowStateMachine.WorkflowState.RUNNING, machine.get("wf-1"));
    }

    @Test
    public void testFullLifecycleToSucceeded() {
        WorkflowStateMachine machine = new WorkflowStateMachine();
        machine.create("wf-2");
        machine.markRunning("wf-2");
        machine.markSucceeded("wf-2");
        assertEquals(WorkflowStateMachine.WorkflowState.SUCCEEDED, machine.get("wf-2"));
    }

    @Test
    public void testCompensatingThenFailed() {
        WorkflowStateMachine machine = new WorkflowStateMachine();
        machine.create("wf-3");
        machine.markRunning("wf-3");
        machine.markCompensating("wf-3");
        assertEquals(WorkflowStateMachine.WorkflowState.COMPENSATING, machine.get("wf-3"));
        machine.markFailed("wf-3");
        assertEquals(WorkflowStateMachine.WorkflowState.FAILED, machine.get("wf-3"));
    }

    @Test
    public void testRecreateOverwritesState() {
        // Pinned as current behavior: re-creating an existing workflow id
        // silently resets its state to CREATED (plain map put, no guard).
        WorkflowStateMachine machine = new WorkflowStateMachine();
        machine.create("wf-4");
        machine.markRunning("wf-4");
        machine.create("wf-4");
        assertEquals(WorkflowStateMachine.WorkflowState.CREATED, machine.get("wf-4"));
    }

    @Test
    public void testUnknownWorkflowGetReturnsNull() {
        // Pinned as current behavior: get() on an unknown id returns null
        // (python raises KeyError instead).
        WorkflowStateMachine machine = new WorkflowStateMachine();
        assertNull(machine.get("missing"));
    }
}
