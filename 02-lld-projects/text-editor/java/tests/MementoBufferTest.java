import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class MementoBufferTest {

    @Test
    public void testSaveAndRestoreState() {
        MementoBuffer buffer = new MementoBuffer();
        buffer.insert(1, "Line 1");
        buffer.insert(2, "Line 2");

        EditorMemento memento = buffer.save();
        
        buffer.insert(3, "Line 3");
        Assertions.assertEquals(3, buffer.getAll().size());

        buffer.restore(memento);
        List<String> restored = buffer.getAll();
        Assertions.assertEquals(2, restored.size());
        Assertions.assertEquals("Line 1", restored.get(0));
        Assertions.assertEquals("Line 2", restored.get(1));
    }

    @Test
    public void testRestoreEmptyBuffer() {
        MementoBuffer buffer = new MementoBuffer();
        EditorMemento emptyMemento = buffer.save();
        
        buffer.insert(1, "Content");
        buffer.restore(emptyMemento);
        
        Assertions.assertEquals(0, buffer.getAll().size());
    }

    @Test
    public void testRestoreWithNullThrowsException() {
        MementoBuffer buffer = new MementoBuffer();
        Assertions.assertThrows(NullPointerException.class, () -> {
            buffer.restore(null);
        });
    }
}
