package v1_basic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class LogEventTest {

    @Test
    public void testLogEventInitialization() {
        String loggerName = "testLogger";
        LogLevel level = LogLevel.INFO;
        String message = "Test message";

        LogEvent event = new LogEvent(loggerName, level, message);

        Assertions.assertEquals(loggerName, event.getLoggerName());
        Assertions.assertEquals(level, event.getLevel());
        Assertions.assertEquals(message, event.getMessage());
        Assertions.assertTrue(event.getTimestamp() > 0);
        Assertions.assertNotNull(event.getThreadName());
    }

    @Test
    public void testLogEventWithEmptyMessage() {
        LogEvent event = new LogEvent("logger", LogLevel.DEBUG, "");

        Assertions.assertEquals("", event.getMessage());
        Assertions.assertEquals(LogLevel.DEBUG, event.getLevel());
    }

    @Test
    public void testLogEventToStringFormat() {
        LogEvent event = new LogEvent("test", LogLevel.ERROR, "msg");
        String str = event.toString();

        // Verify that the toString contains the essential components
        Assertions.assertTrue(str.contains("ERROR"));
        Assertions.assertTrue(str.contains("test"));
        Assertions.assertTrue(str.contains("msg"));
    }
}
