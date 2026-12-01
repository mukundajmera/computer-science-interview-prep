import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests for the mlops concept demos (mirrors test_mlops_demos.py). */
public class MlopsDemosTest {

    @Test
    public void pointInTimeJoinPreventsLeakage() {
        FeatureStoreDemo.FeatureStore store = new FeatureStoreDemo.FeatureStore();
        store.ingest("user-1", "clicks_7d", 5, 10);
        store.ingest("user-1", "clicks_7d", 12, 20);
        // An event at t=15 must see the t=10 value, never the t=20 one;
        // an event before any ingest sees nothing.
        List<Object> joined = store.pointInTimeJoin(
                new String[]{"user-1", "user-1", "user-1"},
                new String[]{"clicks_7d", "clicks_7d", "clicks_7d"},
                new long[]{15, 25, 5});
        assertEquals(Arrays.asList(5, 12, null), joined);
        // The online store serves only explicitly materialized values.
        assertNull(store.getOnline("user-1", "clicks_7d"));
        assertTrue(store.materialize("user-1", "clicks_7d", 15));
        assertEquals(5, store.getOnline("user-1", "clicks_7d"));
        assertFalse(store.materialize("user-1", "missing", 15));
    }

    @Test
    public void kvCacheMathAndPagedAllocation() {
        // model-inference-serving.md: 2 x 80 x 64 x 128 x 2 = 2.6 MB per token.
        assertEquals(2_621_440L, ModelServingDemo.kvCacheBytesPerToken(80, 64, 128, 2));
        // PagedAttention: 33 tokens need 3 blocks of 16, wasting < 1 block.
        int blocks = ModelServingDemo.pagedBlocksNeeded(33, 16);
        assertEquals(3, blocks);
        assertTrue(blocks * 16 - 33 < 16);
        assertEquals(0, ModelServingDemo.pagedBlocksNeeded(0, 16));
    }

    @Test
    public void continuousBatchingCutsIdleSlots() {
        int[] requests = {4, 1, 1, 1};
        long[] staticResult = ModelServingDemo.simulateStaticBatching(requests, 2);
        long[] contResult = ModelServingDemo.simulateContinuousBatching(requests, 2);
        assertEquals(staticResult[0], contResult[0]);
        assertTrue(contResult[1] < staticResult[1]);
        assertEquals(7L, staticResult[0]);
        assertEquals(3L, staticResult[1]);
        assertEquals(7L, contResult[0]);
        assertEquals(1L, contResult[1]);
    }
}
