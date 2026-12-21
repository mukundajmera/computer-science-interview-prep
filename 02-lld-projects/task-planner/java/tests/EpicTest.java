package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class EpicTest {

    @Test
    public void testAddValidChildrenToEpic() {
        Epic epic = new Epic("E1", "Main Epic", 10);
        Task story = new Story("S1", "Story 1", 5);
        Task feature = new Task("F1", "Feature 1", TaskType.FEATURE, 3) {};
        
        epic.addChild(story);
        epic.addChild(feature);
        
        List<Task> children = epic.getChildren();
        Assertions.assertEquals(2, children.size(), "Epic should contain 2 children");
        Assertions.assertEquals("S1", children.get(0).getId());
        Assertions.assertEquals("F1", children.get(1).getId());
    }

    @Test
    public void testEpicInitiallyHasNoChildren() {
        Epic epic = new Epic("E2", "Empty Epic", 0);
        List<Task> children = epic.getChildren();
        Assertions.assertNotNull(children, "Children list should be initialized");
        Assertions.assertEquals(0, children.size(), "New epic should have 0 children");
    }

    @Test
    public void testAddInvalidChildThrowsException() {
        Epic epic = new Epic("E3", "Epic", 5);
        // Subtask is not allowed to be added directly to an Epic
        Task subtask = new Subtask("ST1", "Subtask", new Story("S1", "Parent", 1), 1);
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            epic.addChild(subtask);
        }, "Adding a Subtask to an Epic should throw IllegalArgumentException");
    }
}
