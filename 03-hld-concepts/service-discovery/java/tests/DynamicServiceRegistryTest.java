import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;
import java.util.Map;

public class DynamicServiceRegistryTest {

    @Test
    public void testRegisterAndDiscoverService() {
        DynamicServiceRegistry registry = new DynamicServiceRegistry(10000);
        String serviceName = "test-service";
        String host = "localhost";
        int port = 8080;
        Map<String, String> metadata = Map.of("env", "prod");

        String id = registry.register(serviceName, host, port, metadata);
        List<DynamicServiceRegistry.ServiceInstance> instances = registry.discover(serviceName);

        Assertions.assertEquals(1, instances.size());
        Assertions.assertEquals(id, instances.get(0).id);
        Assertions.assertEquals(host, instances.get(0).host);
    }

    @Test
    public void testDiscoverEmptyServiceReturnsEmptyList() {
        DynamicServiceRegistry registry = new DynamicServiceRegistry(10000);
        
        List<DynamicServiceRegistry.ServiceInstance> instances = registry.discover("non-existent");
        
        Assertions.assertNotNull(instances);
        Assertions.assertEquals(0, instances.size());
    }

    @Test
    public void testDiscoverOneWithNoInstancesReturnsNull() {
        DynamicServiceRegistry registry = new DynamicServiceRegistry(10000);
        
        DynamicServiceRegistry.ServiceInstance instance = registry.discoverOne("missing", "session-123");
        
        Assertions.assertNull(instance);
    }
}
