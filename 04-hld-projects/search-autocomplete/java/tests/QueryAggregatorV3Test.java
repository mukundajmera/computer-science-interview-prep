import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class QueryAggregatorV3Test {

    @Test
    public void testAddQueryIncrementsTotals() {
        QueryAggregatorV3 aggregator = new QueryAggregatorV3(60, 5, 100);
        aggregator.addQuery("apple", 1000L);
        aggregator.addQuery("apple", 1000L);
        
        Assertions.assertEquals(2L, aggregator.getTotals().estimate("apple"));
        Assertions.assertEquals(1, aggregator.getTotals().size());
    }

    @Test
    public void testEmptyOrNullInputHandling() {
        QueryAggregatorV3 aggregator = new QueryAggregatorV3(60, 5, 100);
        
        aggregator.addQuery("", 1000L);
        aggregator.addQuery("   ", 1000L);
        aggregator.addQuery(null, 1000L);
        
        Assertions.assertEquals(0, aggregator.getTotals().size());
        Assertions.assertEquals(0L, aggregator.getWriteVersion());
    }

    @Test
    public void testCapacityConstraintRejectsInvalidCapacity() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new QueryAggregatorV3(60, 5, 0);
        });
    }
}
