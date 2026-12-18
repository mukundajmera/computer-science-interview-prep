import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class CartTest {

    @Test
    public void testAddItemAndCalculateTotal() {
        Cart cart = new Cart();
        MenuItem item1 = new MenuItem("1", "Burger", 10.0);
        MenuItem item2 = new MenuItem("2", "Fries", 5.0);
        
        cart.addItem(item1);
        cart.addItem(item2);
        
        List<MenuItem> items = cart.getItems();
        Assertions.assertEquals(2, items.size());
        Assertions.assertEquals(15.0, cart.getTotal(), 0.001);
    }

    @Test
    public void testEmptyCartTotalIsZero() {
        Cart cart = new Cart();
        
        Assertions.assertEquals(0, cart.getItems().size());
        Assertions.assertEquals(0.0, cart.getTotal(), 0.001);
        
        cart.clear();
        Assertions.assertEquals(0.0, cart.getTotal(), 0.001);
    }

    @Test
    public void testClearCartRemovesAllItems() {
        Cart cart = new Cart();
        cart.addItem(new MenuItem("1", "Pizza", 20.0));
        cart.addItem(new MenuItem("2", "Soda", 2.0));
        
        cart.clear();
        
        Assertions.assertEquals(0, cart.getItems().size());
        Assertions.assertEquals(0.0, cart.getTotal(), 0.001);
    }
}
