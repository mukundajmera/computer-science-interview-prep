package v3_optimized;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;

public class StandbyMatchingEngineTest {

    @Test
    public void testApplyStreamNormalCase() {
        StandbyMatchingEngine standby = new StandbyMatchingEngine();
        List<EventLog.Event> events = new ArrayList<>();
        events.add(EventLog.Event.place(1, "o1", "AAPL", true, 100, 10, true, null));
        
        standby.applyStream(events);
        
        Assertions.assertEquals(1, standby.getHighWater());
        Assertions.assertEquals(0, standby.getGapsDetected());
        Assertions.assertEquals(0, standby.getDuplicatesSkipped());
    }

    @Test
    public void testApplyStreamDetectsGap() {
        StandbyMatchingEngine standby = new StandbyMatchingEngine();
        List<EventLog.Event> events = new ArrayList<>();
        // Gap: sequence 2 is missing, jumping to 3
        events.add(EventLog.Event.place(3, "o1", "AAPL", true, 100, 10, true, null));
        
        standby.applyStream(events);
        
        Assertions.assertEquals(0, standby.getHighWater());
        Assertions.assertEquals(1, standby.getGapsDetected());
    }

    @Test
    public void testApplyStreamHandlesDuplicate() {
        StandbyMatchingEngine standby = new StandbyMatchingEngine();
        List<EventLog.Event> events = new ArrayList<>();
        events.add(EventLog.Event.place(1, "o1", "AAPL", true, 100, 10, true, null));
        events.add(EventLog.Event.place(1, "o1", "AAPL", true, 100, 10, true, null));
        
        standby.applyStream(events);
        
        Assertions.assertEquals(1, standby.getHighWater());
        Assertions.assertEquals(1, standby.getDuplicatesSkipped());
    }
}
