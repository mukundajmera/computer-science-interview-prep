import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CacheKeyTest {

    @Test
    public void testCacheKeyEqualityForSameInputs() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Accept-Language", "en");
        List<String> vary = Collections.singletonList("Accept-Language");

        CacheKey key1 = CacheKey.of("GET", "/api/test", vary, headers);
        CacheKey key2 = CacheKey.of("GET", "/api/test", vary, headers);

        Assertions.assertEquals(key1, key2);
        Assertions.assertEquals(key1.hashCode(), key2.hashCode());
    }

    @Test
    public void testCacheKeyHandlesAbsentHeaders() {
        Map<String, String> headers = new HashMap<>();
        List<String> vary = Collections.singletonList("X-Missing");

        CacheKey key = CacheKey.of("GET", "/api/test", vary, headers);

        Assertions.assertEquals(1, key.getVaryValues().size());
        Assertions.assertEquals(CacheKey.ABSENT, key.getVaryValues().get(0));
    }

    @Test
    public void testCacheKeyCaseInsensitiveHeaderLookup() {
        Map<String, String> headers = new HashMap<>();
        headers.put("accept-language", "fr");
        List<String> vary = Collections.singletonList("Accept-Language");

        CacheKey key = CacheKey.of("GET", "/api/test", vary, headers);

        Assertions.assertEquals("fr", key.getVaryValues().get(0));
    }
}
