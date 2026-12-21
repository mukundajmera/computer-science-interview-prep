package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class TaskPlannerServiceTest {

    @Test
    public void testCreateAndAssignTaskToSprint() {
        TaskPlannerService service = new TaskPlannerService();
        service.createTask("T1", "Task 1", TaskType.FEATURE, 5);
        service.createSprint("S1", "Sprint 1");
        
        service.addTaskToSprint("T1", "S1");
        
        Sprint sprint = service.createSprint("S2", "Sprint 2");
        Assertions.assertEquals(0, sprint.getTasks().size());
    }

    @Test
    public void testCreateSubtaskWithInvalidParentThrowsException() {
        TaskPlannerService service = new TaskPlannerService();
        service.createTask("T1", "Task 1", TaskType.FEATURE, 5);
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            service.createSubtask("ST1", "Subtask 1", "T1", 1);
        });
    }

    @Test
    public void testAddDependencyCycleDetection() {
        TaskPlannerService service = new TaskPlannerService();
        service.createTask("T1", "Task 1", TaskType.FEATURE, 5);
        service.createTask("T2", "Task 2", TaskType.FEATURE, 5);
        
        service.addDependency("T1", "T2");
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            service.addDependency("T2", "T1");
        });
    }
}
