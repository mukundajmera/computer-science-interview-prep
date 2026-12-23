import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class WorkflowStateMachineTest {

    @Test
    public void testWorkflowLifecycleTransition() {
        WorkflowStateMachine machine = new WorkflowStateMachine();
        String id = "wf-123";
        
        machine.create(id);
        Assertions.assertEquals(WorkflowStateMachine.WorkflowState.CREATED, machine.get(id));
        
        machine.markRunning(id);
        Assertions.assertEquals(WorkflowStateMachine.WorkflowState.RUNNING, machine.get(id));
        
        machine.markSucceeded(id);
        Assertions.assertEquals(WorkflowStateMachine.WorkflowState.SUCCEEDED, machine.get(id));
    }

    @Test
    public void testGetStateForNonExistentWorkflowReturnsNull() {
        WorkflowStateMachine machine = new WorkflowStateMachine();
        
        WorkflowStateMachine.WorkflowState state = machine.get("non-existent");
        
        Assertions.assertNull(state, "State should be null for a workflow ID that was never created");
    }

    @Test
    public void testMarkCompensatingOnEmptyId() {
        WorkflowStateMachine machine = new WorkflowStateMachine();
        String emptyId = "";
        
        machine.markCompensating(emptyId);
        
        Assertions.assertEquals(WorkflowStateMachine.WorkflowState.COMPENSATING, machine.get(emptyId));
    }
}
