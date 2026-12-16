package v1_basic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class PatternFormatterTest {

    @Test
    public void testFormatWithStandardPattern() {
        PatternFormatter formatter = new PatternFormatter("[%l] %c - %m");
        LogEvent event = new LogEvent("TestLogger", LogLevel.INFO, "Hello World");
        
        String formatted = formatter.format(event);
        
        Assertions.assertTrue(formatted.contains("[INFO]"));
        Assertions.assertTrue(formatted.contains("TestLogger"));
        Assertions.assertTrue(formatted.contains("Hello World"));
    }

    @Test
    public void testFormatWithEmptyPattern() {
        PatternFormatter formatter = new PatternFormatter("");
        LogEvent event = new LogEvent("Logger", LogLevel.DEBUG, "Msg");
        
        String formatted = formatter.format(event);
        
        Assertions.assertEquals("", formatted);
    }

    @Test
    public void testFormatWithNullMessageHandling() {
        // The current implementation of PatternFormatter uses String.replace
        // If message is null, it might throw NullPointerException or replace with "null"
        // This test verifies the behavior when message is null.
        PatternFormatter formatter = new PatternFormatter("%m");
        LogEvent event = new LogEvent("Logger", LogLevel.ERROR, null);
        
        // Based on PatternFormatter.java: result = result.replace("%m", event.getMessage());
        // String.replace(CharSequence, CharSequence) throws NPE if replacement is null.
        Assertions.assertThrows(NullPointerException.class, () -> {
            formatter.format(event);
        });
    }
}
