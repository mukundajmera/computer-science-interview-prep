import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class HealthBasedRoutingStrategyTest {

    @Test
    public void testRouteSelectsGatewayWithHigherSuccessRate() {
        HealthBasedRoutingStrategy strategy = new HealthBasedRoutingStrategy();
        
        AbstractPaymentGateway g1 = new StripeGatewayAdapter();
        AbstractPaymentGateway g2 = new RazorpayGatewayAdapter();
        
        // g1 has 100% success, g2 has 50% success
        g1.recordMetrics(true, 10.0);
        g2.recordMetrics(true, 10.0);
        g2.recordMetrics(false, 10.0);
        
        List<PaymentGateway> gateways = Arrays.asList(g1, g2);
        PaymentRequest request = new PaymentRequest("1", "k1", 100.0, "USD", "u1");
        
        PaymentGateway selected = strategy.route(gateways, request);
        
        Assertions.assertNotNull(selected);
        Assertions.assertEquals("Stripe", selected.getName());
    }

    @Test
    public void testRouteReturnsNullWhenNoGatewaysProvided() {
        HealthBasedRoutingStrategy strategy = new HealthBasedRoutingStrategy();
        List<PaymentGateway> gateways = new ArrayList<>();
        PaymentRequest request = new PaymentRequest("1", "k1", 100.0, "USD", "u1");
        
        PaymentGateway selected = strategy.route(gateways, request);
        
        Assertions.assertNull(selected);
    }

    @Test
    public void testRouteRejectsGatewaysWithOpenCircuitBreaker() {
        HealthBasedRoutingStrategy strategy = new HealthBasedRoutingStrategy();
        
        AbstractPaymentGateway g1 = new StripeGatewayAdapter();
        // Force circuit breaker open by recording failures
        for (int i = 0; i < 5; i++) {
            g1.recordMetrics(false, 10.0);
        }
        
        List<PaymentGateway> gateways = Arrays.asList(g1);
        PaymentRequest request = new PaymentRequest("1", "k1", 100.0, "USD", "u1");
        
        PaymentGateway selected = strategy.route(gateways, request);
        
        Assertions.assertNull(selected, "Should return null when all gateways have open circuit breakers");
    }
}
