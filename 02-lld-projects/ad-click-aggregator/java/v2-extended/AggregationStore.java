package v2_extended;
import java.util.Map;

public interface AggregationStore {
    void increment(AggregationKey key, int count);
    int getCount(AggregationKey key);
    Map<AggregationKey, Integer> getAll();
}
