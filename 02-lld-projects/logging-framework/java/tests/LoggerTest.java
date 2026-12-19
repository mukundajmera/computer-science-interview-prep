package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class LoggerTest {

    @Test
    public void testLoggerEffectiveLevelInheritance() {
        // Test that a child logger inherits the level from its parent
        Logger root = new Logger("root", null, null);
        root.setLevel(LogLevel.WARN);
        
        Logger child = new Logger("child", root, null);
        
        Assertions.assertEquals(LogLevel.WARN, child.getEffectiveLevel(), "Child should inherit WARN level from root");
    }

    @Test
    public void testLoggerIsEnabledForBoundaryCondition() {
        // Test boundary condition where level is exactly equal to effective level
        Logger logger = new Logger("test", null, null);
        logger.setLevel(LogLevel.INFO);
        
        Assertions.assertTrue(logger.isEnabledFor(LogLevel.INFO), "Logger should be enabled for its own level");
        Assertions.assertFalse(logger.isEnabledFor(LogLevel.DEBUG), "Logger should not be enabled for lower severity level");
    }

    @Test
    public void testAddAppenderAndClear() {
        // Test adding an appender and verifying it exists in the list
        Logger logger = new Logger("test", null, null);
        InMemoryAppender appender = new InMemoryAppender("testAppender");
        
        logger.addAppender(appender);
        List<Appender> appenders = logger.getAppenders();
        
        Assertions.assertEquals(1, appenders.size(), "Logger should have exactly one appender");
        Assertions.assertEquals("testAppender", appenders.get(0).getName());
        
        appenders.clear();
        Assertions.assertEquals(0, logger.getAppenders().size(), "Appender list should be empty after clearing");
    }
}
