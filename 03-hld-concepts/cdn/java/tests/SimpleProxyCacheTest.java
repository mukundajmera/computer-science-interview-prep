import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class SimpleProxyCacheTest {

    @Test
    public void testCacheHitIncrementsStats() {
        SimpleProxyCache.OriginServer mockOrigin = url -> "data";
        SimpleProxyCache cache = new SimpleProxyCache(mockOrigin, 10000);

        cache.fetch("/test"); // Miss
        cache.fetch("/test"); // Hit

        Assertions.assertEquals(1, cache.getStats().contains("Hits: 1") ? 1 : 0);
        Assertions.assertEquals(1, cache.getStats().contains("Misses: 1") ? 1 : 0);
        Assertions.assertEquals(50.0, cache.getHitRate());
    }

    @Test
    public void testPurgeRemovesEntry() {
        SimpleProxyCache.OriginServer mockOrigin = url -> "data";
        SimpleProxyCache cache = new SimpleProxyCache(mockOrigin, 10000);

        cache.fetch("/test");
        cache.purge("/test");
        cache.fetch("/test");

        // After purge, it should be a miss again, resulting in 2 misses total
        Assertions.assertTrue(cache.getStats().contains("Misses: 2"));
    }

    @Test
    public void testNullOriginHandling() {
        // The class does not explicitly check for null origin in constructor,
        // but calling fetch on a null origin should throw a NullPointerException.
        SimpleProxyCache cache = new SimpleProxyCache(null, 10000);

        Assertions.assertThrows(NullPointerException.class, () -> {
            cache.fetch("/test");
        });
    }
}
