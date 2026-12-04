import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Tests for the v3 DynamicServiceRegistry: TTL-based deregistration, renewal,
 * expiration events and sticky discovery. Expiry is driven synchronously
 * through the private cleanup() via reflection; the scheduler never starts.
 * Instances age by moving their public expirationTime, so no wall-clock
 * waits are needed.
 */
public class DynamicServiceRegistryV3Test {

    private DynamicServiceRegistry registry;

    @BeforeEach
    public void setUp() {
        registry = new DynamicServiceRegistry(5000);
    }

    private static void cleanup(DynamicServiceRegistry r) throws Exception {
        Method m = DynamicServiceRegistry.class.getDeclaredMethod("cleanup");
        m.setAccessible(true);
        m.invoke(r);
    }

    private static Set<String> ids(List<DynamicServiceRegistry.ServiceInstance> instances) {
        return instances.stream().map(i -> i.id).collect(Collectors.toSet());
    }

    @Test
    public void testRegisterAssignsAnIdAndDiscoversTheInstance() {
        String id = registry.register("api", "10.0.0.1", 8080, Map.of("region", "us-east"));
        assertEquals(8, id.length());
        List<DynamicServiceRegistry.ServiceInstance> found = registry.discover("api");
        assertEquals(Set.of(id), ids(found));
        assertEquals("10.0.0.1", found.get(0).host);
        assertEquals(8080, found.get(0).port);
        assertEquals(Map.of("region", "us-east"), found.get(0).metadata);
        // Edge: an unknown service discovers nothing.
        assertTrue(registry.discover("unknown").isEmpty());
        // Pinned as current behavior: null metadata throws (python defaults
        // to an empty map instead).
        assertThrows(NullPointerException.class,
                () -> registry.register("api", "10.0.0.9", 8080, null));
    }

    @Test
    public void testRenewExtendsTheInstanceBeyondItsTtl() {
        String id = registry.register("api", "10.0.0.1", 8080, Map.of());
        DynamicServiceRegistry.ServiceInstance instance = registry.discover("api").get(0);
        instance.expirationTime = System.currentTimeMillis() - 1; // expired
        registry.renew("api", id);
        assertTrue(instance.expirationTime > System.currentTimeMillis());
        assertEquals(Set.of(id), ids(registry.discover("api")));
    }

    @Test
    public void testCleanupExpiresOnlyTheStaleInstanceAndNotifies() throws Exception {
        List<String> events = new ArrayList<>();
        registry.addListener((type, instance) -> events.add(type + ":" + instance.id));
        String expired = registry.register("api", "10.0.0.1", 8080, Map.of());
        String live = registry.register("api", "10.0.0.2", 8080, Map.of());
        for (DynamicServiceRegistry.ServiceInstance i : registry.discover("api")) {
            if (i.id.equals(expired)) {
                i.expirationTime = System.currentTimeMillis() - 1; // expired
            }
        }
        cleanup(registry);
        // The live instance survives; only the expired one fires EXPIRED.
        assertEquals(Set.of(live), ids(registry.discover("api")));
        assertEquals(List.of("REGISTERED:" + expired, "REGISTERED:" + live,
                "EXPIRED:" + expired), events);
    }

    @Test
    public void testInstancePastItsExpirationTimeIsUnhealthy() {
        // Pinned as current behavior: isHealthy is strictly before the
        // expiration time, so an already-past expiration is unhealthy.
        String id = registry.register("api", "10.0.0.1", 8080, Map.of());
        DynamicServiceRegistry.ServiceInstance instance = registry.discover("api").get(0);
        instance.expirationTime = System.currentTimeMillis() - 1;
        assertFalse(instance.isHealthy());
        assertTrue(registry.discover("api").isEmpty());
    }

    @Test
    public void testDeregisterRemovesAndNotifiesOnce() {
        List<String> events = new ArrayList<>();
        registry.addListener((type, instance) -> events.add(type + ":" + instance.id));
        String id = registry.register("api", "10.0.0.1", 8080, Map.of());
        registry.deregister("api", id);
        assertTrue(registry.discover("api").isEmpty());
        // Edge: deregistering again fires no second event.
        registry.deregister("api", id);
        assertEquals(List.of("REGISTERED:" + id, "DEREGISTERED:" + id), events);
    }

    @Test
    public void testDiscoverOneIsStickyForASession() {
        String first = registry.register("api", "10.0.0.1", 8080, Map.of());
        String second = registry.register("api", "10.0.0.2", 8080, Map.of());
        Set<String> seen = new java.util.HashSet<>();
        for (int i = 0; i < 5; i++) {
            seen.add(registry.discoverOne("api", "session-1").id);
        }
        assertEquals(1, seen.size()); // sticky: same session, one instance
        assertTrue(Set.of(first, second).containsAll(seen));
        // The session id drives the pick: "session-1" (even hashCode) and
        // "session-2" (odd hashCode) land on different instances of two.
        String bySession1 = registry.discoverOne("api", "session-1").id;
        String bySession2 = registry.discoverOne("api", "session-2").id;
        assertNotEquals(bySession1, bySession2);
        // Edge: a negative hashCode ("sess-0") still resolves via Math.abs.
        assertNotNull(registry.discoverOne("api", "sess-0"));
        // Edge: no instances means no discovery result.
        assertNull(registry.discoverOne("unknown", "session-1"));
    }
}
