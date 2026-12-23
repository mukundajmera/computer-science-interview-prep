import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class SaltedRouterTest {

    @Test
    public void testNormalRoutingAndHotTransition() {
        // 8 partitions, threshold 2, 4 salts
        SaltedRouter router = new SaltedRouter(8, 2, 4);
        
        // First 2 writes go to base partition
        int p1 = router.route("key1");
        int p2 = router.route("key1");
        Assertions.assertEquals(p1, p2, "First two writes should go to the same partition");
        Assertions.assertFalse(router.isHot("key1"));
        
        // 3rd write makes it hot
        int p3 = router.route("key1");
        Assertions.assertTrue(router.isHot("key1"));
        
        List<Integer> readParts = router.readPartitions("key1");
        Assertions.assertTrue(readParts.contains(p1));
        Assertions.assertTrue(readParts.size() > 1, "Hot key should span multiple partitions");
    }

    @Test
    public void testEdgeCaseConstructorValidation() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new SaltedRouter(0, 1, 2);
        }, "Should reject non-positive partitions");
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new SaltedRouter(8, 3, 1);
        }, "Should reject salt count less than 2");
    }

    @Test
    public void testReadPartitionsForColdKey() {
        SaltedRouter router = new SaltedRouter(10, 5, 3);
        String key = "coldKey";
        router.route(key);
        
        List<Integer> partitions = router.readPartitions(key);
        Assertions.assertEquals(1, partitions.size(), "Cold key should only have one partition");
        Assertions.assertFalse(router.isHot(key));
    }
}
