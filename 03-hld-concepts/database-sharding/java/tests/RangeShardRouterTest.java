package v2_realistic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.HashMap;
import java.util.Map;

public class RangeShardRouterTest {

    @Test
    public void testRouteToShardNormalCase() {
        RangeShardRouter router = new RangeShardRouter();
        router.addShard("s1", 0, 100);
        
        RangeShardRouter.ShardConfig config = router.routeToShard(50);
        
        Assertions.assertEquals("s1", config.shardId);
        Assertions.assertEquals(0, config.startRange);
        Assertions.assertEquals(100, config.endRange);
    }

    @Test
    public void testRouteToShardBoundaryAndEmpty() {
        RangeShardRouter router = new RangeShardRouter();
        router.addShard("s1", 0, 100);
        
        // Boundary: start of range
        Assertions.assertEquals("s1", router.routeToShard(0).shardId);
        
        // Error case: key outside of any range
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            router.routeToShard(101);
        });
    }

    @Test
    public void testPutToUnhealthyShardThrowsException() {
        RangeShardRouter router = new RangeShardRouter();
        router.addShard("s1", 0, 100);
        router.markShardUnhealthy("s1");
        
        Map<String, Object> data = new HashMap<>();
        data.put("key", "value");
        
        Assertions.assertThrows(RuntimeException.class, () -> {
            router.put(50, data);
        });
    }
}
