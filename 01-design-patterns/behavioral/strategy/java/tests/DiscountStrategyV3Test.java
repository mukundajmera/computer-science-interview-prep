/**
 * Strategy Pattern - v3 composable discount tests (JUnit 5).
 */

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class DiscountStrategyV3Test {

    private static final double EPS = 0.0001;

    @Test
    @DisplayName("Simple strategies compute the expected prices")
    void testSimpleStrategies() {
        assertEquals(100.0, new NoDiscount().apply(100), EPS);
        assertEquals(80.0, new PercentageDiscount(20).apply(100), EPS);
        assertEquals(85.0, new FixedDiscount(15).apply(100), EPS);
        assertEquals(0.0, new FixedDiscount(15).apply(10), EPS);
    }

    @Test
    @DisplayName("Threshold discount applies only at or above the limit")
    void testThreshold() {
        DiscountStrategy strategy = new ThresholdDiscount(50, new PercentageDiscount(10));
        assertEquals(40.0, strategy.apply(40), EPS);
        assertEquals(45.0, strategy.apply(50), EPS);
        assertEquals(90.0, strategy.apply(100), EPS);
    }

    @Test
    @DisplayName("Composite applies discounts in insertion order")
    void testCompositeOrder() {
        CompositeDiscount pctFirst = new CompositeDiscount()
            .add(new PercentageDiscount(10)).add(new FixedDiscount(5));
        CompositeDiscount fixedFirst = new CompositeDiscount()
            .add(new FixedDiscount(5)).add(new PercentageDiscount(10));
        // 100 -> 90 -> 85 versus 100 -> 95 -> 85.5
        assertEquals(85.0, pctFirst.apply(100), EPS);
        assertEquals(85.5, fixedFirst.apply(100), EPS);
        assertEquals("Combined: 10% off + $5.00 off", pctFirst.getDescription());
    }

    @Test
    @DisplayName("Best selector picks the lowest price; empty selector is identity")
    void testBestSelector() {
        BestDiscountSelector best = new BestDiscountSelector()
            .add(new PercentageDiscount(15)).add(new FixedDiscount(20));
        assertEquals(80.0, best.apply(100), EPS);
        assertEquals(30.0, best.apply(50), EPS);
        assertEquals(77.0, new BestDiscountSelector().apply(77.0), EPS);
    }

    @Test
    @DisplayName("PricingEngine starts with no discount and swaps strategies")
    void testEngine() {
        PricingEngine engine = new PricingEngine();
        assertEquals(100.0, engine.calculatePrice(100), EPS);
        engine.setDiscountStrategy(new PercentageDiscount(50));
        assertEquals(50.0, engine.calculatePrice(100), EPS);
    }
}
