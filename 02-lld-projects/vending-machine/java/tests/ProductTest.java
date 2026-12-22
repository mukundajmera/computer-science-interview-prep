import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class ProductTest {

    @Test
    public void testProductCreationAndGetters() {
        Product product = new Product("A1", "Soda", 1.50);
        Assertions.assertEquals("A1", product.getCode());
        Assertions.assertEquals("Soda", product.getName());
        Assertions.assertEquals(1.50, product.getPrice());
    }

    @Test
    public void testProductWithZeroPrice() {
        Product product = new Product("FREE", "Sample", 0.0);
        Assertions.assertEquals(0.0, product.getPrice());
    }

    @Test
    public void testNegativePriceThrowsException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Product("A1", "Soda", -0.50);
        });
    }

    @Test
    public void testEmptyCodeThrowsException() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Product("", "Soda", 1.00);
        });
    }
}
