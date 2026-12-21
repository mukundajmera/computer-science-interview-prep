package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class SprintTest {

    @Test
    public void testSprintVelocityCalculation() {
        Sprint sprint = new Sprint("S1", "Test Sprint");
        Task t1 = new Task("T1", "Task 1", TaskType.FEATURE, 5) {};
        Task t2 = new Task("T2", "Task 2", TaskType.FEATURE, 3) {};
        
        t1.setStatus(TaskStatus.DONE);
        sprint.addTask(t1);
        sprint.addTask(t2);
        
        Assertions.assertEquals(5, sprint.getVelocity(), "Velocity should only count DONE tasks.");
    }

    @Test
    public void testEmptySprintHasZeroVelocity() {
        Sprint sprint = new Sprint("S2", "Empty Sprint");
        Assertions.assertEquals(0, sprint.getVelocity(), "Empty sprint should have zero velocity.");
        Assertions.assertEquals(0, sprint.getTasks().size(), "Sprint should have no tasks.");
    }

    @Test
    public void testCannotAddTaskToCompletedSprint() {
        Sprint sprint = new Sprint("S3", "Completed Sprint");
        Task t1 = new Task("T1", "Task 1", TaskType.FEATURE, 5) {};
        
        sprint.setStatus(SprintStatus.COMPLETED);
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            sprint.addTask(t1);
        }, "Should throw exception when adding task to a completed sprint.");
    }
}
