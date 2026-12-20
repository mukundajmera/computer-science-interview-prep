import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.time.Instant;

public class PriceObservationTest {

    @Test
    public void testPriceObservationCreationAndGetters() {
        String productId = "prod-123";
        Instant now = Instant.now();
        double price = 99.99;
        String retailer = "Amazon";

        PriceObservation obs = new PriceObservation(productId, now, price, retailer);

        Assertions.assertEquals(productId, obs.getProductId());
        Assertions.assertEquals(now, obs.getTimestamp());
        Assertions.assertEquals(price, obs.getPrice());
        Assertions.assertEquals(retailer, obs.getRetailer());
    }

    @Test
    public void testPriceObservationWithZeroPriceBoundary() {
        PriceObservation obs = new PriceObservation("p1", Instant.EPOCH, 0.0, "FreeStore");
        
        Assertions.assertEquals(0.0, obs.getPrice());
        Assertions.assertEquals(Instant.EPOCH, obs.getTimestamp());
    }

    @Test
    public void testEqualsContractForPriceObservation() {
        Instant now = Instant.now();
        PriceObservation obs1 = new PriceObservation("p1", now, 10.0, "R1");
        PriceObservation obs2 = new PriceObservation("p1", now, 10.0, "R1");
        PriceObservation obs3 = new PriceObservation("p1", now, 20.0, "R1");

        Assertions.assertEquals(obs1, obs2, "Objects with same fields should be equal");
        Assertions.assertNotEquals(obs1, obs3, "Objects with different prices should not be equal");
        Assertions.assertNotEquals(null, obs1, "Object should not be equal to null");
    }
}
