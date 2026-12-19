package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class CompositeAppenderTest {

    @Test
    public void testCompositeAppenderDelegatesToAllAppenders() {
        InMemoryAppender appender1 = new InMemoryAppender("A1");
        InMemoryAppender appender2 = new InMemoryAppender("A2");
        
        List<Appender> list = new ArrayList<>();
        list.add(appender1);
        list.add(appender2);
        
        CompositeAppender composite = new CompositeAppender("Composite", list);
        LogEvent event = new LogEvent("TestLogger", LogLevel.INFO, "Test Message");
        
        composite.append(event);
        
        Assertions.assertEquals(1, appender1.getLogs().size());
        Assertions.assertEquals(1, appender2.getLogs().size());
        Assertions.assertEquals("Test Message", appender1.getLogs().get(0).getMessage());
        Assertions.assertEquals("Test Message", appender2.getLogs().get(0).getMessage());
    }

    @Test
    public void testCompositeAppenderWithEmptyListDoesNothing() {
        CompositeAppender composite = new CompositeAppender("EmptyComposite", new ArrayList<>());
        LogEvent event = new LogEvent("TestLogger", LogLevel.INFO, "No Op");
        
        // Should not throw exception
        composite.append(event);
        Assertions.assertEquals("EmptyComposite", composite.getName());
    }

    @Test
    public void testAddAppenderDynamically() {
        CompositeAppender composite = new CompositeAppender("DynamicComposite");
        InMemoryAppender appender = new InMemoryAppender("A1");
        
        composite.addAppender(appender);
        LogEvent event = new LogEvent("TestLogger", LogLevel.DEBUG, "Dynamic Message");
        
        composite.append(event);
        
        Assertions.assertEquals(1, appender.getLogs().size());
        Assertions.assertEquals("Dynamic Message", appender.getLogs().get(0).getMessage());
    }
}
