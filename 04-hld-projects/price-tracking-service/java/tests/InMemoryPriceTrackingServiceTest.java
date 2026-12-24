import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;
import java.util.Optional;

public class InMemoryPriceTrackingServiceTest {

    @Test
    public void testRecordPriceTriggersNotificationWhenBelowTarget() {
        InMemoryPriceTrackingService service = new InMemoryPriceTrackingService();
        String productId = "prod-1";
        service.addWatch("user-1", productId, 100);

        List<Notification> notifications = service.recordPrice(productId, 90);

        Assertions.assertEquals(1, notifications.size());
        Assertions.assertEquals(90, notifications.get(0).priceCents);
        Assertions.assertEquals(100, notifications.get(0).targetPriceCents);
    }

    @Test
    public void testRecordPriceThrowsExceptionForNegativePrice() {
        InMemoryPriceTrackingService service = new InMemoryPriceTrackingService();
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            service.recordPrice("prod-1", -1);
        });
    }

    @Test
    public void testLatestPriceReturnsEmptyWhenNoHistoryExists() {
        InMemoryPriceTrackingService service = new InMemoryPriceTrackingService();
        
        Optional<PricePoint> latest = service.latestPrice("non-existent");
        
        Assertions.assertFalse(latest.isPresent());
        
        service.recordPrice("prod-1", 50);
        Optional<PricePoint> latestAfterRecord = service.latestPrice("prod-1");
        
        Assertions.assertTrue(latestAfterRecord.isPresent());
        Assertions.assertEquals(50, latestAfterRecord.get().priceCents);
    }
}
