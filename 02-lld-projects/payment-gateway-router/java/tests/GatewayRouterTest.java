import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.ArrayList;
import java.util.List;

public class GatewayRouterTest {

    @Test
    public void testRoutePaymentSuccess() {
        List<PaymentGateway> gateways = new ArrayList<>();
        gateways.add(new StripeGatewayAdapter());
        
        RoutingStrategy strategy = new HealthBasedRoutingStrategy();
        IdempotencyStore store = new IdempotencyStore();
        GatewayRouter router = new GatewayRouter(gateways, strategy, store);
        
        PaymentRequest request = new PaymentRequest("req1", "key1", 10.0, "USD", "user1");
        PaymentResponse response = router.routePayment(request);
        
        Assertions.assertEquals(PaymentResponse.Status.SUCCESS, response.getStatus());
        Assertions.assertEquals("Stripe", response.getGatewayName());
    }

    @Test
    public void testRoutePaymentWithNoGatewaysReturnsFailed() {
        List<PaymentGateway> gateways = new ArrayList<>();
        RoutingStrategy strategy = new HealthBasedRoutingStrategy();
        IdempotencyStore store = new IdempotencyStore();
        GatewayRouter router = new GatewayRouter(gateways, strategy, store);
        
        PaymentRequest request = new PaymentRequest("req2", "key2", 10.0, "USD", "user1");
        PaymentResponse response = router.routePayment(request);
        
        Assertions.assertEquals(PaymentResponse.Status.FAILED, response.getStatus());
        Assertions.assertEquals("All gateways failed or unavailable", response.getMessage());
    }

    @Test
    public void testIdempotencyConflictReturnsConflictStatus() {
        List<PaymentGateway> gateways = new ArrayList<>();
        RoutingStrategy strategy = new HealthBasedRoutingStrategy();
        IdempotencyStore store = new IdempotencyStore();
        GatewayRouter router = new GatewayRouter(gateways, strategy, store);
        
        String key = "unique-key";
        store.lockOrCheckAtomic(key);
        
        PaymentRequest request = new PaymentRequest("req3", key, 10.0, "USD", "user1");
        PaymentResponse response = router.routePayment(request);
        
        Assertions.assertEquals(PaymentResponse.Status.CONFLICT, response.getStatus());
        Assertions.assertNotNull(response.getMessage());
    }
}
