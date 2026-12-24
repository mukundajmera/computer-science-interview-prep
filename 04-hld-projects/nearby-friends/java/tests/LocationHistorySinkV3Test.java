import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class LocationHistorySinkV3Test {

    @Test
    public void testRecordAndFlushNormalCase() {
        LocationHistorySinkV3 sink = new LocationHistorySinkV3(10);
        LocationUpdateV2 update = new LocationUpdateV2("user1", 10.0, 20.0, 1000L);
        
        sink.record(update);
        Assertions.assertEquals(1, sink.getRecorded());
        Assertions.assertEquals(1, sink.pendingCount());
        
        java.util.List<LocationUpdateV2> batch = sink.flush(5);
        Assertions.assertEquals(1, batch.size());
        Assertions.assertEquals(1, sink.getFlushed());
        Assertions.assertEquals(0, sink.pendingCount());
    }

    @Test
    public void testBackPressureDropsOldestRecord() {
        // Max pending is 2
        LocationHistorySinkV3 sink = new LocationHistorySinkV3(2);
        
        sink.record(new LocationUpdateV2("u1", 1.0, 1.0, 100L));
        sink.record(new LocationUpdateV2("u2", 2.0, 2.0, 200L));
        sink.record(new LocationUpdateV2("u3", 3.0, 3.0, 300L));
        
        Assertions.assertEquals(3, sink.getRecorded());
        Assertions.assertEquals(1, sink.getDroppedRecords());
        Assertions.assertEquals(2, sink.pendingCount());
        
        java.util.List<LocationUpdateV2> batch = sink.flush(2);
        // Should contain u2 and u3, as u1 was dropped
        Assertions.assertEquals(2, batch.size());
        Assertions.assertEquals("u2", batch.get(0).getUserId());
        Assertions.assertEquals("u3", batch.get(1).getUserId());
    }

    @Test
    public void testConstructorRejectsInvalidMaxPending() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new LocationHistorySinkV3(0);
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new LocationHistorySinkV3(-5);
        });
    }
}
