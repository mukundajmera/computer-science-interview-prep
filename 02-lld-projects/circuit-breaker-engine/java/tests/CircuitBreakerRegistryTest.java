import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class CircuitBreakerRegistryTest {

    @Test
    public void testRegistryCreatesAndRetrievesBreakers() {
        CircuitBreakerConfig config = new CircuitBreakerConfig(3, 1000L);
        CircuitBreakerRegistry registry = new CircuitBreakerRegistry(config, System::currentTimeMillis);

        CircuitBreaker cb1 = registry.get("service-a");
        CircuitBreaker cb2 = registry.get("service-a");
        CircuitBreaker cb3 = registry.get("service-b");

        Assertions.assertNotNull(cb1);
        Assertions.assertSame(cb1, cb2, "Registry should return the same instance for the same name");
        Assertions.assertNotSame(cb1, cb3, "Registry should return different instances for different names");
        Assertions.assertEquals(2, registry.names().size());
    }

    @Test
    public void testRegistryRejectsInvalidNames() {
        CircuitBreakerConfig config = new CircuitBreakerConfig(3, 1000L);
        CircuitBreakerRegistry registry = new CircuitBreakerRegistry(config, System::currentTimeMillis);

        Assertions.assertThrows(IllegalArgumentException.class, () -> registry.get(null));
        Assertions.assertThrows(IllegalArgumentException.class, () -> registry.get("   "));
    }

    @Test
    public void testRegistryClearRemovesAllBreakers() {
        CircuitBreakerConfig config = new CircuitBreakerConfig(3, 1000L);
        CircuitBreakerRegistry registry = new CircuitBreakerRegistry(config, System::currentTimeMillis);

        registry.get("a");
        registry.get("b");
        Assertions.assertEquals(2, registry.names().size());

        registry.clear();
        Assertions.assertEquals(0, registry.names().size());
        Assertions.assertFalse(registry.contains("a"));
    }
}
