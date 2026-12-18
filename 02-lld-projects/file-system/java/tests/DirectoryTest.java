import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class DirectoryTest {

    @Test
    public void testAddAndRemoveEntry() {
        Directory root = new Directory("root");
        File file = new File("test.txt");
        
        boolean added = root.addEntry(file);
        Assertions.assertTrue(added, "File should be added successfully");
        Assertions.assertEquals(1, root.getChildCount());
        Assertions.assertTrue(root.hasEntry("test.txt"));
        
        boolean removed = root.removeEntry("test.txt");
        Assertions.assertTrue(removed, "File should be removed successfully");
        Assertions.assertEquals(0, root.getChildCount());
    }

    @Test
    public void testEmptyDirectoryBehavior() {
        Directory dir = new Directory("emptyDir");
        
        Assertions.assertTrue(dir.isEmpty(), "New directory should be empty");
        Assertions.assertEquals(0, dir.getChildCount());
        Assertions.assertEquals(0, dir.listEntries().size());
        Assertions.assertEquals(0, dir.getSize(), "Empty directory size should be 0");
    }

    @Test
    public void testAddNullEntryThrowsException() {
        Directory dir = new Directory("dir");
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            dir.addEntry(null);
        }, "Adding null entry should throw IllegalArgumentException");
    }
}
