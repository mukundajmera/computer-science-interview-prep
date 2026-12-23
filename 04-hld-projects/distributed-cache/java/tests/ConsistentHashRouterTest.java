package dcache.v1;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.List;

public class ConsistentHashRouterTest {

    @Test
    public void testRouteNormalCase() {
        ConsistentHashRouter router = new ConsistentHashRouter(10);
        router.addNode("node-1");
        router.addNode("node-2");
        
        String node = router.route("my-key");
        Assertions.assertNotNull(node);
        Assertions.assertTrue(node.equals("node-1") || node.equals("node-2"));
        
        List<String> replicas = router.routeWithReplicas("my-key", 2);
        Assertions.assertEquals(2, replicas.size());
        Assertions.assertNotEquals(replicas.get(0), replicas.get(1));
    }

    @Test
    public void testEmptyRingReturnsNull() {
        ConsistentHashRouter router = new ConsistentHashRouter(10);
        
        Assertions.assertNull(router.route("any-key"));
        Assertions.assertEquals(0, router.routeWithReplicas("any-key", 1).size());
        Assertions.assertEquals(0, router.ringSize());
    }

    @Test
    public void testInvalidVnodesThrowsException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new ConsistentHashRouter(0);
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new ConsistentHashRouter(-5);
        });
    }
}
