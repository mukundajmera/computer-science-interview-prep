import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for Decorator Pattern implementations
 */
public class DecoratorTest {
    
    // ============ V1 Coffee Shop Tests ============
    
    @Test
    @DisplayName("Espresso should have base cost")
    void testEspressoBaseCost() {
        Beverage espresso = new Espresso();
        assertEquals(1.99, espresso.cost(), 0.01);
        assertEquals("Espresso", espresso.getDescription());
    }
    
    @Test
    @DisplayName("Single decorator should add cost and description")
    void testSingleDecorator() {
        Beverage beverage = new Espresso();
        beverage = new Milk(beverage);
        
        assertEquals(2.29, beverage.cost(), 0.01);  // 1.99 + 0.30
        assertTrue(beverage.getDescription().contains("Milk"));
    }
    
    @Test
    @DisplayName("Multiple decorators should stack correctly")
    void testStackedDecorators() {
        Beverage beverage = new DarkRoast();  // 1.49
        beverage = new Mocha(beverage);        // +0.50
        beverage = new Mocha(beverage);        // +0.50
        beverage = new Whip(beverage);         // +0.40
        
        assertEquals(2.89, beverage.cost(), 0.01);
        assertTrue(beverage.getDescription().contains("Dark Roast"));
        // Should have Mocha twice
        String desc = beverage.getDescription();
        assertEquals(2, desc.split("Mocha").length - 1);
    }
    
    @Test
    @DisplayName("Order of decorators should not affect total cost")
    void testDecoratorOrder() {
        // Order 1: Milk then Mocha
        Beverage order1 = new Espresso();
        order1 = new Milk(order1);
        order1 = new Mocha(order1);
        
        // Order 2: Mocha then Milk
        Beverage order2 = new Espresso();
        order2 = new Mocha(order2);
        order2 = new Milk(order2);
        
        assertEquals(order1.cost(), order2.cost(), 0.01);
    }
}
