import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.jupiter.api.Assertions.*;

/** Tests the REAL v1 core in java/v1-basic (no local fakes). */
public class PriceTrackingPlatformServiceTest {

    private InMemoryPriceTrackingService newService() {
        AtomicLong clock = new AtomicLong(1_000_000L);
        return new InMemoryPriceTrackingService(clock::incrementAndGet);
    }

    @Test
    public void testBoundaryCreateGetMutate() {
        InMemoryPriceTrackingService svc = newService();
        String ruleId = svc.create("user1", "product-9");
        assertTrue(svc.getById(ruleId).isPresent());
        svc.mutate(ruleId, "15000", "m1");
        assertEquals(15000L, svc.getRule(ruleId).get().targetPriceCents);
        // idempotent replay is a no-op
        svc.mutate(ruleId, "999", "m1");
        assertEquals(15000L, svc.getRule(ruleId).get().targetPriceCents);
    }

    @Test
    public void testAlertFiresAtOrBelowTarget() {
        InMemoryPriceTrackingService svc = newService();
        WatchRule rule = svc.addWatch("user1", "product-1", 10_000);

        assertTrue(svc.recordPrice("product-1", 12_000).isEmpty());  // above target
        List<Notification> fired = svc.recordPrice("product-1", 9_999);  // crosses
        assertEquals(1, fired.size());
        assertEquals(rule.ruleId, fired.get(0).ruleId);
        assertEquals(9_999, fired.get(0).priceCents);
        assertEquals(10_000, fired.get(0).targetPriceCents);
    }

    @Test
    public void testDedupeWhilePriceStaysBelowTarget() {
        InMemoryPriceTrackingService svc = newService();
        svc.addWatch("user1", "product-1", 10_000);

        assertEquals(1, svc.recordPrice("product-1", 10_000).size());  // fires at target
        assertTrue(svc.recordPrice("product-1", 9_500).isEmpty());     // still below: no spam
        assertTrue(svc.recordPrice("product-1", 8_000).isEmpty());
        assertEquals(1, svc.notifications().size());
    }

    @Test
    public void testRearmAfterRecovery() {
        InMemoryPriceTrackingService svc = newService();
        svc.addWatch("user1", "product-1", 10_000);

        assertEquals(1, svc.recordPrice("product-1", 9_000).size());   // fires
        assertTrue(svc.recordPrice("product-1", 11_000).isEmpty());    // recovers: re-arm
        assertEquals(1, svc.recordPrice("product-1", 9_500).size());   // drops again: fires
        assertEquals(2, svc.notifications().size());
    }

    @Test
    public void testDisabledRulesNeverFire() {
        InMemoryPriceTrackingService svc = newService();
        svc.addWatch("user1", "product-1", 0);  // target 0 = disabled
        assertTrue(svc.recordPrice("product-1", 0).isEmpty());
        assertTrue(svc.recordPrice("product-1", 1).isEmpty());
        assertTrue(svc.notifications().isEmpty());
    }

    @Test
    public void testMultipleRulesOnOneProductEvaluateIndependently() {
        InMemoryPriceTrackingService svc = newService();
        svc.addWatch("user1", "product-1", 10_000);
        svc.addWatch("user2", "product-1", 8_000);

        assertEquals(1, svc.recordPrice("product-1", 9_000).size());  // only the 10k rule
        assertEquals(1, svc.recordPrice("product-1", 7_000).size());  // only the 8k rule
        assertEquals(2, svc.notifications().size());
    }

    @Test
    public void testPriceHistoryAndLatest() {
        InMemoryPriceTrackingService svc = newService();
        assertFalse(svc.latestPrice("product-1").isPresent());
        svc.recordPrice("product-1", 5_000);
        svc.recordPrice("product-1", 4_800);
        svc.recordPrice("product-1", 4_900);

        assertEquals(4_900, svc.latestPrice("product-1").get().priceCents);
        List<PricePoint> history = svc.priceHistory("product-1", 2);
        assertEquals(2, history.size());
        assertEquals(4_800, history.get(0).priceCents);  // oldest first within the window
        assertEquals(4_900, history.get(1).priceCents);
    }

    @Test
    public void testRejectNegativeValues() {
        InMemoryPriceTrackingService svc = newService();
        assertThrows(IllegalArgumentException.class, () -> svc.addWatch("u", "p", -1));
        assertThrows(IllegalArgumentException.class, () -> svc.recordPrice("p", -1));
    }
}
