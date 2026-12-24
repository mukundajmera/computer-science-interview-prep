import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;
import java.util.ArrayList;

public class InMemoryQuickCommerceTest {

    @Test
    public void testCenterResolverDistanceOrdering() {
        InMemoryQuickCommerce.CenterResolver resolver = new InMemoryQuickCommerce.CenterResolver();
        resolver.addCenter("far", 50.0, 50.0);
        resolver.addCenter("near", 1.0, 1.0);
        
        List<String> result = resolver.resolve(0.0, 0.0, 2);
        
        Assertions.assertEquals(2, result.size());
        Assertions.assertEquals("near", result.get(0));
        Assertions.assertEquals("far", result.get(1));
    }

    @Test
    public void testInventoryQueryEmptyResults() {
        InMemoryQuickCommerce.CenterResolver resolver = new InMemoryQuickCommerce.CenterResolver();
        InMemoryQuickCommerce.Inventory inventory = new InMemoryQuickCommerce.Inventory(resolver);
        
        List<AvailabilityService.AvailabilityItem> items = inventory.query("nonexistent", "apple", 1, 10);
        
        Assertions.assertEquals(0, items.size());
    }

    @Test
    public void testReserveInsufficientInventoryRejection() {
        InMemoryQuickCommerce.CenterResolver resolver = new InMemoryQuickCommerce.CenterResolver();
        InMemoryQuickCommerce.Inventory inventory = new InMemoryQuickCommerce.Inventory(resolver);
        resolver.addCenter("store1", 0.0, 0.0);
        inventory.setStock("store1", "item1", 5);
        
        List<AvailabilityService.OrderLine> lines = new ArrayList<>();
        lines.add(new AvailabilityService.OrderLine("item1", 10));
        
        boolean success = inventory.reserve("store1", lines);
        
        Assertions.assertEquals(false, success);
        Assertions.assertEquals(5, inventory.available("store1", "item1"));
    }
}
