package v3_optimized;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class EventDeduplicatorTest {

    @Test
    public void testDeduplicationNormalCase() {
        EventDeduplicator deduplicator = new EventDeduplicator(100);
        String eventId = "event-123";
        
        // First time should not be a duplicate
        boolean firstCheck = deduplicator.isDuplicate(eventId);
        Assertions.assertFalse(firstCheck, "First occurrence should not be a duplicate");
        
        // Second time should be a duplicate
        boolean secondCheck = deduplicator.isDuplicate(eventId);
        Assertions.assertTrue(secondCheck, "Second occurrence should be detected as a duplicate");
    }

    @Test
    public void testDeduplicationWithEmptyOrNullInput() {
        EventDeduplicator deduplicator = new EventDeduplicator(100);
        
        // Testing empty string
        Assertions.assertFalse(deduplicator.isDuplicate(""));
        Assertions.assertTrue(deduplicator.isDuplicate(""));
        
        // Testing null input (should throw NullPointerException as per implementation)
        Assertions.assertThrows(NullPointerException.class, () -> {
            deduplicator.isDuplicate(null);
        });
    }

    @Test
    public void testDeduplicationCollisionHandling() {
        // Force a collision by using a small size and specific strings
        // Since hash is (hashCode & 0x7fffffff) % size, we use size 1
        EventDeduplicator deduplicator = new EventDeduplicator(1);
        
        String id1 = "A";
        String id2 = "B";
        
        // Both will hash to 0
        Assertions.assertFalse(deduplicator.isDuplicate(id1));
        Assertions.assertFalse(deduplicator.isDuplicate(id2), "Different IDs with same hash should not be duplicates");
        
        // Verify they are now both in the bitset/store
        Assertions.assertTrue(deduplicator.isDuplicate(id1));
        Assertions.assertTrue(deduplicator.isDuplicate(id2));
    }
}
