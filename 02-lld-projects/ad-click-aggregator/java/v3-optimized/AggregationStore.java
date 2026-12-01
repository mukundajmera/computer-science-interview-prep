package v3_optimized;
import java.util.Map;

public interface AggregationStore {
    void increment(AggregationKey key, int count);
    int getCount(AggregationKey key);
    Map<AggregationKey, Integer> getAll();
}
