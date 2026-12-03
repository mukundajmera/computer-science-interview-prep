import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.HashMap;
import java.util.Map;

class CachingProxyV3Test {

    static class CountingService implements DataService {
        final Map<String, String> data = new HashMap<>();
        int fetches = 0;

        CountingService() {
            data.put("k", "v");
        }

        public String fetchData(String key) {
            fetches++;
            return data.get(key);
        }

        public void updateData(String key, String value) {
            data.put(key, value);
        }
    }

    private String capture(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer));
        try {
            action.run();
        } finally {
            System.setOut(original);
        }
        return buffer.toString().replace("\r", "");
    }

    private CountingService service;
    private CachingDataServiceProxy proxy;

    @BeforeEach
    void setUp() {
        service = new CountingService();
        proxy = new CachingDataServiceProxy(service, 60);
    }

    @Test
    @DisplayName("Second fetch is served from cache")
    void testSecondFetchHits() {
        capture(() -> {
            assertEquals("v", proxy.fetchData("k"));
            assertEquals("v", proxy.fetchData("k"));
        });
        assertEquals(1, service.fetches);
        assertEquals(50.0, proxy.getHitRate(), 0.001);
    }

    @Test
    @DisplayName("Update writes through and invalidates the entry")
    void testUpdateInvalidates() {
        capture(() -> {
            proxy.fetchData("k");
            proxy.updateData("k", "new");
            assertEquals("new", proxy.fetchData("k"));
        });
        assertEquals("new", service.data.get("k"));
        assertEquals(2, service.fetches);
    }

    @Test
    @DisplayName("Missing key is not cached")
    void testMissingKey() {
        capture(() -> {
            assertNull(proxy.fetchData("nope"));
            assertNull(proxy.fetchData("nope"));
        });
        assertEquals(2, service.fetches);
        assertEquals(0.0, proxy.getHitRate(), 0.001);
    }

    @Test
    @DisplayName("Expired entry is fetched again")
    void testExpiry() throws Exception {
        CachingDataServiceProxy shortLived = new CachingDataServiceProxy(service, 0);
        capture(() -> shortLived.fetchData("k"));
        Thread.sleep(5);
        capture(() -> shortLived.fetchData("k"));
        assertEquals(2, service.fetches);
    }

    @Test
    @DisplayName("clearCache forces a refetch")
    void testClearCache() {
        capture(() -> {
            proxy.fetchData("k");
            proxy.clearCache();
            proxy.fetchData("k");
        });
        assertEquals(2, service.fetches);
    }

    @Test
    @DisplayName("Hit rate is zero before any fetch and stats are formatted")
    void testStats() {
        assertEquals(0.0, proxy.getHitRate(), 0.001);
        capture(() -> {
            proxy.fetchData("k");
            proxy.fetchData("k");
        });
        String stats = proxy.getStats();
        assertTrue(stats.startsWith("Hits: 1, Misses: 1, Rate: 50"));
    }

    @Test
    @DisplayName("Writes that bypass the proxy stay hidden until expiry")
    void testStaleRead() {
        // Pinned as current behavior.
        capture(() -> proxy.fetchData("k"));
        service.updateData("k", "changed");
        assertEquals("v", capture2("k"));
    }

    private String capture2(String key) {
        String[] result = new String[1];
        capture(() -> result[0] = proxy.fetchData(key));
        return result[0];
    }
}
