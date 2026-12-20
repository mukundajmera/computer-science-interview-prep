import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class GatewayRouterStrategyTest {

    @Test
    public void testChargeSuccessReturnsValidResponse() throws Exception {
        GatewayRouterStrategy strategy = new GatewayRouterStrategy();
        GatewayRouterStrategy.GatewayResponse response = strategy.charge(100, "tok_123");
        
        Assertions.assertEquals("SUCCESS", response.status);
        Assertions.assertEquals("ref_tok_123", response.referenceId);
        Assertions.assertEquals("GatewayRouterStrategy", strategy.getId());
    }

    @Test
    public void testChargeDeclinedForSpecificAmount() throws Exception {
        GatewayRouterStrategy strategy = new GatewayRouterStrategy();
        // 2000 is the hardcoded amount for DECLINED in the source
        GatewayRouterStrategy.GatewayResponse response = strategy.charge(2000, "tok_123");
        
        Assertions.assertEquals("DECLINED", response.status);
        Assertions.assertEquals(null, response.referenceId);
    }

    @Test
    public void testChargeThrowsExceptionForTimeoutAmount() {
        GatewayRouterStrategy strategy = new GatewayRouterStrategy();
        // 3000 is the hardcoded amount for Exception in the source
        Exception exception = Assertions.assertThrows(Exception.class, () -> {
            strategy.charge(3000, "tok_123");
        });
        
        Assertions.assertEquals("Ambiguous gateway timeout", exception.getMessage());
    }
}
