package v3_optimized;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;

public class AsyncLogProcessorTest {

    @Test
    public void testSubmitAndProcessLogSuccessfully() throws InterruptedException {
        AsyncLogProcessor processor = new AsyncLogProcessor(10, 1);
        InMemoryAppender appender = new InMemoryAppender("TestAppender");
        List<Appender> appenders = new ArrayList<>();
        appenders.add(appender);
        
        LogEvent event = new LogEvent("TestLogger", LogLevel.INFO, "Test message");
        processor.submit(event, appenders);
        
        // Wait for processing (worker thread is asynchronous)
        int attempts = 0;
        while (appender.getLogs().isEmpty() && attempts < 50) {
            Thread.sleep(50);
            attempts++;
        }
        
        Assertions.assertEquals(1, appender.getLogs().size());
        Assertions.assertEquals("Test message", appender.getLogs().get(0).getMessage());
        
        processor.stop();
    }

    @Test
    public void testSubmitWithEmptyAppenderListDoesNotThrow() {
        AsyncLogProcessor processor = new AsyncLogProcessor(5);
        LogEvent event = new LogEvent("TestLogger", LogLevel.INFO, "Empty appender test");
        
        // Should not throw exception even if appender list is empty
        Assertions.assertDoesNotThrow(() -> {
            processor.submit(event, new ArrayList<>());
        });
        
        processor.stop();
    }

    @Test
    public void testStopProcessorMultipleTimes() {
        AsyncLogProcessor processor = new AsyncLogProcessor(5);
        
        // Verify that calling stop multiple times does not throw exceptions
        Assertions.assertDoesNotThrow(() -> {
            processor.stop();
            processor.stop();
        });
    }
}
