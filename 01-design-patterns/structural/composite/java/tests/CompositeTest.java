import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for Composite Pattern implementations.
 */
public class CompositeTest {

    @Test
    @DisplayName("Directory size should include nested children")
    void testDirectorySizeIncludesNestedChildren() {
        Directory root = new Directory("root");
        Directory docs = new Directory("docs");
        docs.add(new File("readme.md", 4));
        docs.add(new File("guide.pdf", 16));
        root.add(docs);
        root.add(new File("config.yaml", 2));

        assertEquals(22, root.getSize());
    }
}
