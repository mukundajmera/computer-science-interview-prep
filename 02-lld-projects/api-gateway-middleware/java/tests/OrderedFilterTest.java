import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class OrderedFilterTest {

    @Test
    public void testNormalConstruction() {
        Filter dummyFilter = (context, chain) -> {};
        OrderedFilter filter = new OrderedFilter("auth", 10, dummyFilter);
        
        Assertions.assertEquals("auth", filter.getName());
        Assertions.assertEquals(10, filter.getOrder());
        Assertions.assertEquals(dummyFilter, filter.getFilter());
    }

    @Test
    public void testEdgeCaseBlankName() {
        Filter dummyFilter = (context, chain) -> {};
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new OrderedFilter("   ", 5, dummyFilter);
        });
    }

    @Test
    public void testErrorOnNullFilter() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            new OrderedFilter("test", 1, null);
        });
    }
}
