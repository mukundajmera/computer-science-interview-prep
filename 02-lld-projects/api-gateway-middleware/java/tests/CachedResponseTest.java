import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.HashMap;
import java.util.Map;

public class CachedResponseTest {

    @Test
    public void testNormalSnapshotAndCopy() {
        ResponseContext response = new ResponseContext(200, new HashMap<>(), "Hello World");
        response.setHeader("Content-Type", "text/plain");
        
        long now = 1000L;
        CachedResponse cached = CachedResponse.from(response, now);
        
        Assertions.assertEquals(200, cached.getStatusCode());
        Assertions.assertEquals("Hello World", cached.getBody());
        Assertions.assertEquals("text/plain", cached.getHeaders().get("Content-Type"));
        Assertions.assertEquals(now, cached.getStoredAtMillis());
        
        ResponseContext target = new ResponseContext();
        cached.copyInto(target);
        
        Assertions.assertEquals(200, target.getStatusCode());
        Assertions.assertEquals("Hello World", target.getBody());
        Assertions.assertEquals("text/plain", target.getHeader("Content-Type"));
    }

    @Test
    public void testEmptyInputHandling() {
        // Test constructor with nulls
        CachedResponse cached = new CachedResponse(404, null, null, 0L);
        
        Assertions.assertEquals(404, cached.getStatusCode());
        Assertions.assertEquals("", cached.getBody());
        Assertions.assertNotNull(cached.getHeaders());
        Assertions.assertEquals(0, cached.getHeaders().size());
    }

    @Test
    public void testHeadersAreDefensiveCopies() {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Test", "Value");
        
        CachedResponse cached = new CachedResponse(200, headers, "Body", 100L);
        
        // Modify original map
        headers.put("X-Test", "Changed");
        
        // Cached copy should remain unchanged
        Assertions.assertEquals("Value", cached.getHeaders().get("X-Test"));
        
        // Accessor should also return a copy
        Map<String, String> accessed = cached.getHeaders();
        accessed.put("X-Test", "Hacked");
        Assertions.assertEquals("Value", cached.getHeaders().get("X-Test"));
    }
}
