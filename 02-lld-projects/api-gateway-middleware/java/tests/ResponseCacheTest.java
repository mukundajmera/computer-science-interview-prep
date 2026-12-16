import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicLong;

public class ResponseCacheTest {

    @Test
    public void testCacheHitAndMiss() {
        ResponseCache cache = new ResponseCache(10, 1000L);
        CacheKey key = CacheKey.of("GET", "/test", Collections.emptyList(), Collections.emptyMap());
        ResponseContext response = new ResponseContext();
        response.setBody("data");

        Assertions.assertNull(cache.get(key));
        Assertions.assertEquals(1, cache.getMisses());

        cache.put(key, response);
        CachedResponse cached = cache.get(key);
        Assertions.assertNotNull(cached);
        Assertions.assertEquals("data", cached.getBody());
        Assertions.assertEquals(1, cache.getHits());
    }

    @Test
    public void testTtlExpiration() {
        AtomicLong clock = new AtomicLong(1000L);
        ResponseCache cache = new ResponseCache(10, 500L, clock::get);
        CacheKey key = CacheKey.of("GET", "/test", Collections.emptyList(), Collections.emptyMap());
        ResponseContext response = new ResponseContext();
        
        cache.put(key, response);
        
        // Advance time past TTL
        clock.set(1600L);
        
        Assertions.assertNull(cache.get(key));
        Assertions.assertEquals(1, cache.getExpirations());
    }

    @Test
    public void testInvalidInputThrowsException() {
        ResponseCache cache = new ResponseCache(10, 1000L);
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            cache.get(null);
        });
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new ResponseCache(0, 1000L);
        });
    }
}
