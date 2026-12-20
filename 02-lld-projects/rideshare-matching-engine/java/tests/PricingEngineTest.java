import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class PricingEngineTest {

    @Test
    public void testEstimatePriceNormalCase() {
        PricingEngine engine = new PricingEngine(5.0, 2.0);
        Location origin = new Location(0.0, 0.0);
        Location destination = new Location(3.0, 4.0);
        
        // Distance is 5.0. Price = (5.0 + 5.0 * 2.0) * 1.0 = 15.0
        double price = engine.estimatePrice(origin, destination);
        Assertions.assertEquals(15.0, price, 0.001);
    }

    @Test
    public void testSurgeMultiplierZeroDrivers() {
        PricingEngine engine = new PricingEngine(5.0, 2.0);
        
        // No drivers, but active requests exist
        engine.updateSupplyDemand(0, 5);
        
        // Surge should be 2.0
        double multiplier = engine.calculateSurgeMultiplier();
        Assertions.assertEquals(2.0, multiplier, 0.001);
        
        // Price = (5.0 + 0.0 * 2.0) * 2.0 = 10.0
        double price = engine.estimatePrice(new Location(0, 0), new Location(0, 0));
        Assertions.assertEquals(10.0, price, 0.001);
    }

    @Test
    public void testSurgeMultiplierBoundaryConditions() {
        PricingEngine engine = new PricingEngine(5.0, 2.0);
        
        // Ratio 1.0 (1 request, 1 driver) -> 1.0 multiplier
        engine.updateSupplyDemand(1, 1);
        Assertions.assertEquals(1.0, engine.calculateSurgeMultiplier(), 0.001);
        
        // Ratio > 1.0 (2 requests, 1 driver) -> 1.5 multiplier
        engine.updateSupplyDemand(0, 1);
        Assertions.assertEquals(1.5, engine.calculateSurgeMultiplier(), 0.001);
        
        // Ratio > 2.0 (5 requests, 1 driver) -> 2.0 multiplier
        engine.updateSupplyDemand(0, 3);
        Assertions.assertEquals(2.0, engine.calculateSurgeMultiplier(), 0.001);
    }
}
