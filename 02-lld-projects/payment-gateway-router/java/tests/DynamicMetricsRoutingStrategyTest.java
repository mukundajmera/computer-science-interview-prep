import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class DynamicMetricsRoutingStrategyTest {

    @Test
    public void testRouteSelectsBestGatewayBasedOnMetrics() {
        DynamicMetricsRoutingStrategy strategy = new DynamicMetricsRoutingStrategy();
        
        AbstractPaymentGateway g1 = new StripeGatewayAdapter();
        AbstractPaymentGateway g2 = new RazorpayGatewayAdapter();
        
        // g1: 100% success, 50ms latency
        g1.recordMetrics(true, 50.0);
        // g2: 50% success, 20ms latency
        g2.recordMetrics(true, 20.0);
        g2.recordMetrics(false, 20.0);
        
        List<PaymentGateway> gateways = new ArrayList<>();
        gateways.add(g1);
        gateways.add(g2);
        
        PaymentRequest request = new PaymentRequest("1", "key", 100.0, "USD", "user");
        PaymentGateway selected = strategy.route(gateways, request);
        
        // Should prefer higher success rate (g1: 1.0 vs g2: 0.5)
        Assertions.assertEquals("Stripe", selected.getName());
    }

    @Test
    public void testRouteReturnsNullWhenNoGatewaysAvailable() {
        DynamicMetricsRoutingStrategy strategy = new DynamicMetricsRoutingStrategy();
        List<PaymentGateway> gateways = new ArrayList<>();
        
        PaymentRequest request = new PaymentRequest("1", "key", 100.0, "USD", "user");
        PaymentGateway selected = strategy.route(gateways, request);
        
        Assertions.assertNull(selected);
    }

    @Test
    public void testRouteHandlesCircuitBreakerRejection() {
        DynamicMetricsRoutingStrategy strategy = new DynamicMetricsRoutingStrategy();
        AbstractPaymentGateway g1 = new StripeGatewayAdapter();
        
        // Force circuit breaker open by recording failures
        for (int i = 0; i < 5; i++) {
            g1.recordMetrics(false, 10.0);
        }
        
        List<PaymentGateway> gateways = new ArrayList<>();
        gateways.add(g1);
        
        PaymentRequest request = new PaymentRequest("1", "key", 100.0, "USD", "user");
        PaymentGateway selected = strategy.route(gateways, request);
        
        Assertions.assertNull(selected);
    }
}
