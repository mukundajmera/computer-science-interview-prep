package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class InMemoryAppenderTest {

    @Test
    void testAppendAndRetrieveLogs() {
        InMemoryAppender appender = new InMemoryAppender("testAppender");
        LogEvent event = new LogEvent("testLogger", LogLevel.INFO, "test message");
        
        appender.append(event);
        
        List<LogEvent> logs = appender.getLogs();
        Assertions.assertEquals(1, logs.size(), "Log list should contain exactly one event");
        Assertions.assertEquals("test message", logs.get(0).getMessage(), "Log message should match");
        Assertions.assertEquals(LogLevel.INFO, logs.get(0).getLevel(), "Log level should match");
    }

    @Test
    void testClearLogs() {
        InMemoryAppender appender = new InMemoryAppender("testAppender");
        appender.append(new LogEvent("logger", LogLevel.DEBUG, "msg1"));
        appender.append(new LogEvent("logger", LogLevel.DEBUG, "msg2"));
        
        Assertions.assertEquals(2, appender.getLogs().size(), "Should have 2 logs before clearing");
        
        appender.clear();
        
        Assertions.assertEquals(0, appender.getLogs().size(), "Log list should be empty after clear");
    }

    @Test
    void testAppendNullEvent() {
        // This tests the behavior when a null event is appended.
        // The class does not explicitly reject nulls, so it should be added to the list.
        InMemoryAppender appender = new InMemoryAppender("testAppender");
        
        appender.append(null);
        
        List<LogEvent> logs = appender.getLogs();
        Assertions.assertEquals(1, logs.size(), "List should contain the null element");
        Assertions.assertNull(logs.get(0), "The element in the list should be null");
    }
}
