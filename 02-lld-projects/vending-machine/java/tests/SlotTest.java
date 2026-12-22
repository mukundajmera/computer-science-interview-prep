import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class SlotTest {

    @Test
    public void testNormalDispenseAndRestock() {
        Product p = new Product("P1", "Soda", 1.00);
        Slot slot = new Slot("A1", p, 5, 10);
        
        Assertions.assertEquals(5, slot.getQuantity());
        Assertions.assertEquals(p, slot.dispenseOne());
        Assertions.assertEquals(4, slot.getQuantity());
        
        int added = slot.restock(2);
        Assertions.assertEquals(2, added);
        Assertions.assertEquals(6, slot.getQuantity());
    }

    @Test
    public void testEmptySlotBehavior() {
        Product p = new Product("P1", "Soda", 1.00);
        Slot slot = new Slot("A1", p, 0, 10);
        
        Assertions.assertTrue(slot.isEmpty());
        Assertions.assertNull(slot.dispenseOne(), "Dispensing from empty slot should return null");
        Assertions.assertEquals(0, slot.getQuantity());
    }

    @Test
    public void testInvalidConstructorArguments() {
        Product p = new Product("P1", "Soda", 1.00);
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Slot("", p, 5, 10);
        }, "Empty code should throw exception");
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new Slot("A1", p, 15, 10);
        }, "Quantity exceeding capacity should throw exception");
    }
}
