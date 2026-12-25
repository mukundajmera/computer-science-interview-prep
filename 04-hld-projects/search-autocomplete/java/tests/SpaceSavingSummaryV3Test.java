import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class SpaceSavingSummaryV3Test {

    @Test
    public void testNormalCaseTracking() {
        SpaceSavingSummaryV3 summary = new SpaceSavingSummaryV3(2);
        summary.add("apple");
        summary.add("apple");
        summary.add("banana");
        
        Assertions.assertEquals(2, summary.estimate("apple"));
        Assertions.assertEquals(1, summary.estimate("banana"));
        Assertions.assertEquals(2, summary.size());
    }

    @Test
    public void testEdgeCaseCapacityOne() {
        SpaceSavingSummaryV3 summary = new SpaceSavingSummaryV3(1);
        summary.add("a");
        summary.add("b");
        
        // With capacity 1, adding "b" evicts "a".
        // "b" inherits the count of "a" (which was 1).
        Assertions.assertEquals(0, summary.estimate("a"));
        Assertions.assertEquals(2, summary.estimate("b"));
        Assertions.assertEquals(1, summary.getEvictions());
    }

    @Test
    public void testInvalidCapacityRejection() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new SpaceSavingSummaryV3(0);
        });
    }
}
