import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.time.Instant;

public class ProductPriceSummaryTest {

    @Test
    public void testProductPriceSummaryGettersReturnCorrectValues() {
        String productId = "prod-123";
        double min = 10.0;
        double max = 20.0;
        double current = 15.0;
        Instant now = Instant.now();

        ProductPriceSummary summary = new ProductPriceSummary(productId, min, max, current, now);

        Assertions.assertEquals(productId, summary.getProductId());
        Assertions.assertEquals(min, summary.getMinPrice());
        Assertions.assertEquals(max, summary.getMaxPrice());
        Assertions.assertEquals(current, summary.getCurrentPrice());
        Assertions.assertEquals(now, summary.getLastUpdated());
    }

    @Test
    public void testProductPriceSummaryEqualityWithSameValues() {
        Instant now = Instant.parse("2023-10-01T10:00:00Z");
        ProductPriceSummary s1 = new ProductPriceSummary("p1", 10.0, 20.0, 15.0, now);
        ProductPriceSummary s2 = new ProductPriceSummary("p1", 10.0, 20.0, 15.0, now);

        Assertions.assertEquals(s1, s2);
        Assertions.assertEquals(s1.hashCode(), s2.hashCode());
    }

    @Test
    public void testProductPriceSummaryHandlesZeroPriceBoundary() {
        Instant now = Instant.now();
        ProductPriceSummary summary = new ProductPriceSummary("p1", 0.0, 0.0, 0.0, now);

        Assertions.assertEquals(0.0, summary.getMinPrice());
        Assertions.assertEquals(0.0, summary.getMaxPrice());
        Assertions.assertEquals(0.0, summary.getCurrentPrice());
    }
}
