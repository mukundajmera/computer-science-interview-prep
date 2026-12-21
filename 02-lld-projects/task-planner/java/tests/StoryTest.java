package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class StoryTest {

    @Test
    public void testStoryCreationAndSubtaskAddition() {
        Story story = new Story("S1", "Test Story", 5);
        Subtask subtask = new Subtask("ST1", "Subtask 1", story, 2);
        
        story.addSubtask(subtask);
        
        List<Subtask> subtasks = story.getSubtasks();
        Assertions.assertEquals(1, subtasks.size());
        Assertions.assertEquals("ST1", subtasks.get(0).getId());
        Assertions.assertEquals(story, subtasks.get(0).getParent());
    }

    @Test
    public void testStoryWithNoSubtasksCanBeMarkedDone() {
        Story story = new Story("S2", "Empty Story", 3);
        
        story.setStatus(TaskStatus.DONE);
        
        Assertions.assertEquals(TaskStatus.DONE, story.getStatus());
    }

    @Test
    public void testCannotMarkStoryDoneWithPendingSubtasks() {
        Story story = new Story("S3", "Complex Story", 8);
        Subtask subtask = new Subtask("ST2", "Pending Subtask", story, 3);
        story.addSubtask(subtask);
        
        // Subtask is OPEN by default, so setting story to DONE should throw exception
        Assertions.assertThrows(IllegalStateException.class, () -> {
            story.setStatus(TaskStatus.DONE);
        });
    }
}
