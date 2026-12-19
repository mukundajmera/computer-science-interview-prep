package v3_optimized;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class LoggerFactoryTest {

    @AfterEach
    void tearDown() {
        LoggerFactory.reset();
    }

    @Test
    void testGetLoggerReturnsSameInstanceForSameName() {
        LoggerFactory factory = LoggerFactory.getInstance();
        Logger logger1 = factory.getLogger("com.test.logger");
        Logger logger2 = factory.getLogger("com.test.logger");

        Assertions.assertNotNull(logger1);
        Assertions.assertEquals(logger1, logger2, "Should return the same logger instance for the same name");
        Assertions.assertEquals("com.test.logger", logger1.getName());
    }

    @Test
    void testGetLoggerHandlesEdgeCaseNames() {
        LoggerFactory factory = LoggerFactory.getInstance();
        Logger root1 = factory.getLogger(null);
        Logger root2 = factory.getLogger("");
        Logger root3 = factory.getLogger("root");

        Assertions.assertEquals(root1, root2, "Null and empty names should return root logger");
        Assertions.assertEquals(root1, root3, "Explicit 'root' name should return root logger");
        Assertions.assertEquals("root", root1.getName());
    }

    @Test
    void testLoggerHierarchyCreation() {
        LoggerFactory factory = LoggerFactory.getInstance();
        Logger child = factory.getLogger("a.b.c");
        Logger parent = factory.getLogger("a.b");
        
        Assertions.assertNotNull(child);
        Assertions.assertNotNull(parent);
        Assertions.assertNotEquals(child, parent);
        
        // Verify hierarchy via effective level (child inherits from parent)
        parent.setLevel(LogLevel.WARN);
        Assertions.assertEquals(LogLevel.WARN, child.getEffectiveLevel(), "Child should inherit level from parent");
    }
}
