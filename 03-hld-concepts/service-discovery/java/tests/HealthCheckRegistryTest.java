import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class HealthCheckRegistryTest {

    @Test
    public void testRegisterAndDiscoverHealthy() {
        HealthCheckRegistry registry = new HealthCheckRegistry(1000, 5000);
        registry.register("auth-service", "inst-1", "localhost", 8080);
        
        List<HealthCheckRegistry.ServiceInstance> healthy = registry.discoverHealthy("auth-service");
        
        Assertions.assertEquals(1, healthy.size());
        Assertions.assertEquals("inst-1", healthy.get(0).id);
        Assertions.assertTrue(healthy.get(0).healthy);
    }

    @Test
    public void testDiscoverHealthyReturnsEmptyForUnknownService() {
        HealthCheckRegistry registry = new HealthCheckRegistry(1000, 5000);
        
        List<HealthCheckRegistry.ServiceInstance> healthy = registry.discoverHealthy("non-existent");
        
        Assertions.assertNotNull(healthy);
        Assertions.assertEquals(0, healthy.size());
    }

    @Test
    public void testDeregisterRemovesInstance() {
        HealthCheckRegistry registry = new HealthCheckRegistry(1000, 5000);
        registry.register("data-service", "d1", "localhost", 9090);
        registry.deregister("data-service", "d1");
        
        List<HealthCheckRegistry.ServiceInstance> healthy = registry.discoverHealthy("data-service");
        
        Assertions.assertEquals(0, healthy.size());
    }
}
