import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;
import java.util.ArrayList;
import java.util.Optional;
import java.time.Instant;

public class CachedAvailabilityServiceTest {

    private static class MockCache implements CachedAvailabilityService.AvailabilityCache {
        public Optional<List<String>> get(String key) { return Optional.empty(); }
        public void put(String key, List<String> itemIds, int ttlSeconds) {}
        public void invalidateCenter(String centerId) {}
    }

    private static class MockSource implements CachedAvailabilityService.AvailabilitySource {
        public List<String> queryCenter(String centerId, String keyword, int page, int pageSize) {
            return new ArrayList<>();
        }
        public List<String> resolveNearbyCenters(double lat, double lng, int limit) {
            return new ArrayList<>();
        }
    }

    @Test
    public void testSearchReturnsEmptyListWhenNoCentersFound() {
        CachedAvailabilityService service = new CachedAvailabilityService(new MockCache(), new MockSource());
        List<String> results = service.search(0.0, 0.0, "test", 1, 10);
        Assertions.assertNotNull(results);
        Assertions.assertEquals(0, results.size());
    }

    @Test
    public void testSearchHandlesZeroPageSizeBoundary() {
        CachedAvailabilityService service = new CachedAvailabilityService(new MockCache(), new MockSource());
        List<String> results = service.search(0.0, 0.0, "test", 1, 0);
        Assertions.assertEquals(0, results.size());
    }

    @Test
    public void testOnInventoryDeltaThrowsExceptionOnNullCache() {
        // The class does not initialize cache in the default constructor, 
        // so calling onInventoryDelta will trigger a NullPointerException.
        CachedAvailabilityService service = new CachedAvailabilityService();
        Assertions.assertThrows(NullPointerException.class, () -> {
            service.onInventoryDelta("center1", "item1", 0, Instant.now());
        });
    }
}
