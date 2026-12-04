import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Tests for the v2 HealthCheckRegistry: heartbeat-based health monitoring
 * (register, heartbeat, timeout-driven health flips, deregister).
 * The health check is driven synchronously through the private checkHealth()
 * via reflection; the scheduler never starts. Instances age by moving their
 * public lastHeartbeat back, so no wall-clock waits are needed.
 */
public class HealthCheckRegistryV2Test {

    private HealthCheckRegistry registry;

    @BeforeEach
    public void setUp() {
        registry = new HealthCheckRegistry(1000, 3000);
    }

    private static void checkHealth(HealthCheckRegistry r) throws Exception {
        Method m = HealthCheckRegistry.class.getDeclaredMethod("checkHealth");
        m.setAccessible(true);
        m.invoke(r);
    }

    private static Set<String> ids(List<HealthCheckRegistry.ServiceInstance> instances) {
        return instances.stream().map(i -> i.id).collect(Collectors.toSet());
    }

    @Test
    public void testRegisteredInstancesStartHealthy() {
        registry.register("auth", "a1", "10.0.0.1", 9000);
        registry.register("auth", "a2", "10.0.0.2", 9000);
        registry.register("billing", "b1", "10.0.0.3", 9001);
        assertEquals(Set.of("a1", "a2"), ids(registry.discoverHealthy("auth")));
        assertEquals(Set.of("b1"), ids(registry.discoverHealthy("billing")));
        // Edge: an unknown service has no healthy instances.
        assertTrue(registry.discoverHealthy("unknown").isEmpty());
    }

    @Test
    public void testMissedHeartbeatMarksOnlyTheStaleInstanceUnhealthy() throws Exception {
        registry.register("auth", "a1", "10.0.0.1", 9000);
        registry.register("auth", "a2", "10.0.0.2", 9000);
        HealthCheckRegistry.ServiceInstance stale = registry.discoverHealthy("auth").stream()
                .filter(i -> i.id.equals("a1")).findFirst().get();
        stale.lastHeartbeat -= 4000; // past the 3000ms timeout
        checkHealth(registry);
        assertFalse(stale.healthy);
        // Only the stale instance is marked; a2 stays healthy.
        assertEquals(Set.of("a2"), ids(registry.discoverHealthy("auth")));
    }

    @Test
    public void testHeartbeatMarksTheInstanceHealthyAgain() throws Exception {
        registry.register("auth", "a1", "10.0.0.1", 9000);
        HealthCheckRegistry.ServiceInstance instance = registry.discoverHealthy("auth").get(0);
        instance.lastHeartbeat -= 4000;
        checkHealth(registry);
        assertTrue(registry.discoverHealthy("auth").isEmpty());
        registry.heartbeat("auth", "a1");
        assertEquals(Set.of("a1"), ids(registry.discoverHealthy("auth")));
        assertTrue(instance.healthy);
        // The heartbeat also refreshed lastHeartbeat: the next check keeps it healthy.
        checkHealth(registry);
        assertEquals(Set.of("a1"), ids(registry.discoverHealthy("auth")));
    }

    @Test
    public void testDeregisterRemovesOnlyThatInstance() {
        registry.register("auth", "a1", "10.0.0.1", 9000);
        registry.register("auth", "a2", "10.0.0.2", 9000);
        registry.deregister("auth", "a1");
        assertEquals(Set.of("a2"), ids(registry.discoverHealthy("auth")));
        // Edge: deregistering an unknown instance or service is harmless.
        registry.deregister("auth", "a1");
        registry.deregister("unknown", "x");
        assertEquals(Set.of("a2"), ids(registry.discoverHealthy("auth")));
    }
}
