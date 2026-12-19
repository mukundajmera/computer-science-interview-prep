package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class ConsoleAppenderTest {

    @Test
    public void testGetNameReturnsCorrectName() {
        ConsoleAppender appender = new ConsoleAppender("TestConsole");
        Assertions.assertEquals("TestConsole", appender.getName());
    }

    @Test
    public void testAppendWithEmptyMessage() {
        // Testing edge case: LogEvent with empty message
        ConsoleAppender appender = new ConsoleAppender("EdgeCaseAppender");
        LogEvent event = new LogEvent("TestLogger", LogLevel.INFO, "");
        
        // Verify that append does not throw exception for empty message
        Assertions.assertDoesNotThrow(() -> {
            appender.append(event);
        });
    }

    @Test
    public void testConstructorRejectsNullFormatter() {
        // Testing error case: ConsoleAppender constructor with null formatter
        // The class does not explicitly check for null, but we verify the behavior
        // of the object created with null.
        ConsoleAppender appender = new ConsoleAppender("NullFormatterAppender", null);
        LogEvent event = new LogEvent("TestLogger", LogLevel.ERROR, "Test Message");
        
        Assertions.assertThrows(NullPointerException.class, () -> {
            appender.append(event);
        });
    }
}
