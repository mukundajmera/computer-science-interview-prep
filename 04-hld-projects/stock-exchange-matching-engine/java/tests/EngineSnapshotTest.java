package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.ArrayList;

public class EngineSnapshotTest {

    @Test
    public void testSnapshotCapturesStateCorrectly() {
        MatchingEngine engine = new MatchingEngine();
        engine.placeOrder("o1", "AAPL", true, 100, 10);
        
        EngineSnapshot snapshot = engine.snapshot();
        
        Assertions.assertEquals(1, snapshot.highWater);
        Assertions.assertTrue(snapshot.seenOrderIds.contains("o1"));
        Assertions.assertEquals(1, snapshot.books.size());
        Assertions.assertEquals(1, snapshot.books.get("AAPL").size());
        Assertions.assertEquals("o1", snapshot.books.get("AAPL").get(0).orderId);
    }

    @Test
    public void testSnapshotWithEmptyEngine() {
        MatchingEngine engine = new MatchingEngine();
        
        EngineSnapshot snapshot = engine.snapshot();
        
        Assertions.assertEquals(0, snapshot.highWater);
        Assertions.assertTrue(snapshot.seenOrderIds.isEmpty());
        Assertions.assertTrue(snapshot.books.isEmpty());
    }

    @Test
    public void testSnapshotImmutability() {
        MatchingEngine engine = new MatchingEngine();
        engine.placeOrder("o1", "AAPL", true, 100, 10);
        
        EngineSnapshot snapshot = engine.snapshot();
        
        // Verify that modifying the map passed to constructor or the set doesn't affect the snapshot
        // The class uses Collections.unmodifiableMap and unmodifiableSet
        Assertions.assertThrows(UnsupportedOperationException.class, () -> {
            snapshot.seenOrderIds.add("o2");
        });
        
        Assertions.assertThrows(UnsupportedOperationException.class, () -> {
            snapshot.books.put("GOOG", new ArrayList<>());
        });
    }
}
