import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for Flyweight Pattern implementations.
 */
public class FlyweightTest {
    
    @BeforeEach
    void resetFactories() {
        TreeTypeFactory.reset();
    }
    
    @Test
    @DisplayName("Tree type factory should reuse identical intrinsic state")
    void testTreeTypeFactoryReuse() {
        TreeType oakA = TreeTypeFactory.getTreeType("Oak", "Green", "rough-bark");
        TreeType oakB = TreeTypeFactory.getTreeType("Oak", "Green", "rough-bark");
        TreeType pine = TreeTypeFactory.getTreeType("Pine", "DarkGreen", "needles");
        
        assertSame(oakA, oakB);
        assertNotSame(oakA, pine);
        assertEquals(2, TreeTypeFactory.getTreeTypeCount());
    }
}
