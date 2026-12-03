package builder.v1;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

public class BuilderTest {

    @Test
    @DisplayName("Pizza.Builder constructs immutable Pizza with specified options")
    void testPizzaBuilderConstructsImmutablePizza() {
        Pizza pizza = new Pizza.Builder("large")
                .crust("thin")
                .sauce("bbq")
                .addTopping("mushrooms")
                .addTopping("onions")
                .extraCheese()
                .glutenFree()
                .build();

        assertEquals("large", pizza.getSize());
        assertEquals("thin", pizza.getCrust());
        assertEquals("bbq", pizza.getSauce());
        assertTrue(pizza.getToppings().contains("mushrooms"));
        assertTrue(pizza.getToppings().contains("onions"));
        assertTrue(pizza.hasExtraCheese());
        assertTrue(pizza.isGlutenFree());
    }

    @Test
    @DisplayName("Pizza.Builder enforces required size parameter")
    void testPizzaBuilderRequiresSize() {
        assertThrows(IllegalStateException.class, () -> new Pizza.Builder(null).build());
        assertThrows(IllegalStateException.class, () -> new Pizza.Builder("").build());
    }

    @Test
    @DisplayName("Computer.Builder enforces minimum RAM requirement")
    void testComputerBuilderEnforcesRamRequirement() {
        Computer computer = new Computer.Builder("Intel i7", 16)
                .storage(512)
                .gpu("RTX 4080")
                .noBluetooth()
                .noWifi()
                .build();

        assertNotNull(computer);
        assertThrows(IllegalStateException.class, () -> new Computer.Builder("Intel i3", 2).build());
    }
}
