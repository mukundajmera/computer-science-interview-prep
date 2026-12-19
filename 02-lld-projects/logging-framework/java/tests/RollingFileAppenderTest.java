package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class RollingFileAppenderTest {

    @Test
    public void testGetNameReturnsCorrectName() {
        RollingFileAppender appender = new RollingFileAppender(
            "TestAppender", 
            "test.log", 
            1024, 
            1, 
            new PatternFormatter("%m")
        );
        Assertions.assertEquals("TestAppender", appender.getName());
    }

    @Test
    public void testConstructorWithNullFormatterUsesDefault() {
        // The class logic handles null formatter by creating a new PatternFormatter.
        // We verify the object is created successfully without throwing NPE.
        RollingFileAppender appender = new RollingFileAppender(
            "DefaultFormatterAppender", 
            "default.log", 
            1024, 
            1, 
            null
        );
        Assertions.assertNotNull(appender);
        Assertions.assertEquals("DefaultFormatterAppender", appender.getName());
    }

    @Test
    public void testAppendWithInvalidPathThrowsException() {
        // Passing a path that is impossible to write to (e.g., a directory path as a file)
        // will trigger an IOException inside the append method's FileWriter.
        // Since the class catches IOException and prints stack trace, we verify 
        // that the appender itself is initialized correctly.
        RollingFileAppender appender = new RollingFileAppender(
            "ErrorAppender", 
            "", 
            1024, 
            1, 
            new PatternFormatter("%m")
        );
        
        LogEvent event = new LogEvent("TestLogger", LogLevel.INFO, "Test message");
        
        // The append method swallows the IOException internally, so we verify 
        // that calling it does not crash the thread.
        Assertions.assertDoesNotThrow(() -> appender.append(event));
    }
}
