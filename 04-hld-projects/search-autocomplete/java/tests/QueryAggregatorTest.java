import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Map;

public class QueryAggregatorTest {

    @Test
    public void testAddQueryIncrementsFrequency() {
        QueryAggregator aggregator = new QueryAggregator();
        aggregator.addQuery("java");
        aggregator.addQuery("java");
        aggregator.addQuery("junit");

        Map<String, Long> frequencies = aggregator.getAggregatedFrequencies();
        
        Assertions.assertEquals(2L, frequencies.get("java"));
        Assertions.assertEquals(1L, frequencies.get("junit"));
        Assertions.assertEquals(2, frequencies.size());
    }

    @Test
    public void testAddQueryHandlesEmptyOrBlankInputGracefully() {
        QueryAggregator aggregator = new QueryAggregator();
        aggregator.addQuery("");
        aggregator.addQuery("   ");
        aggregator.addQuery(null);

        Map<String, Long> frequencies = aggregator.getAggregatedFrequencies();
        
        Assertions.assertEquals(0, frequencies.size());
    }

    @Test
    public void testAddQueryIsCaseInsensitive() {
        QueryAggregator aggregator = new QueryAggregator();
        aggregator.addQuery("Java");
        aggregator.addQuery("java");
        aggregator.addQuery("JAVA");

        Map<String, Long> frequencies = aggregator.getAggregatedFrequencies();
        
        Assertions.assertEquals(3L, frequencies.get("java"));
        Assertions.assertEquals(1, frequencies.size());
    }
}
