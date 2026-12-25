package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class EventLogTest {

    @Test
    public void testAppendAndRetrieveEvents() {
        EventLog log = new EventLog();
        EventLog.Event event = EventLog.Event.place(1, "order1", "AAPL", true, 100, 10, true, null);
        
        log.append(event);
        List<EventLog.Event> events = log.events();
        
        Assertions.assertEquals(1, events.size());
        Assertions.assertEquals("order1", events.get(0).orderId);
        Assertions.assertEquals(1, events.get(0).sequence);
    }

    @Test
    public void testEmptyLogReturnsEmptyList() {
        EventLog log = new EventLog();
        List<EventLog.Event> events = log.events();
        
        Assertions.assertEquals(0, events.size());
    }

    @Test
    public void testCancelEventStructure() {
        EventLog log = new EventLog();
        // Testing the cancel factory method specifically
        EventLog.Event cancelEvent = EventLog.Event.cancel(2, "AAPL", "order1", true, "success");
        
        log.append(cancelEvent);
        EventLog.Event retrieved = log.events().get(0);
        
        Assertions.assertEquals("cancel", retrieved.op);
        Assertions.assertEquals(2, retrieved.sequence);
        Assertions.assertEquals(true, retrieved.accepted);
        Assertions.assertEquals("success", retrieved.reason);
    }
}
