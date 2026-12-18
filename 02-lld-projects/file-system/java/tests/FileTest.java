import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class FileTest {

    @Test
    public void testFileCreationAndRead() {
        File file = new File("test.txt", "Hello World");
        Assertions.assertEquals("test.txt", file.getName());
        Assertions.assertEquals("Hello World", file.read());
        Assertions.assertEquals(11, file.getSize());
    }

    @Test
    public void testEmptyFileContent() {
        File file = new File("empty.txt");
        Assertions.assertEquals("", file.read());
        Assertions.assertEquals(0, file.getSize());
        
        file.write("");
        Assertions.assertEquals(0, file.getSize());
    }

    @Test
    public void testInvalidNameThrowsException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new File("");
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new File("invalid/name.txt");
        });
    }
}
