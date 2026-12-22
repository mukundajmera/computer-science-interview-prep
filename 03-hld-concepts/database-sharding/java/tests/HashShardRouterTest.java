package v1_simple;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class HashShardRouterTest {

    @Test
    public void testPutAndGetRetrievesCorrectValue() {
        HashShardRouter router = new HashShardRouter(2);
        router.put("key1", "dataKey", "value1");
        
        String result = router.get("key1", "dataKey");
        
        Assertions.assertEquals("value1", result);
        Assertions.assertEquals(1, router.getTotalSize());
    }

    @Test
    public void testDeleteRemovesItemFromShard() {
        HashShardRouter router = new HashShardRouter(2);
        router.put("key1", "dataKey", "value1");
        
        boolean deleted = router.delete("key1", "dataKey");
        
        Assertions.assertTrue(deleted);
        Assertions.assertEquals(0, router.getTotalSize());
        Assertions.assertNull(router.get("key1", "dataKey"));
    }

    @Test
    public void testGetShardIdThrowsExceptionOnNullKey() {
        HashShardRouter router = new HashShardRouter(4);
        
        // The implementation calls shardKey.hashCode(), which throws NullPointerException if key is null
        Assertions.assertThrows(NullPointerException.class, () -> {
            router.getShardId(null);
        });
    }
}
