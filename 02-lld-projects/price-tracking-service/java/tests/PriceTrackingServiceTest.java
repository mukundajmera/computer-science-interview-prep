import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * Tests for the v1-basic track of price-tracking-service (Java).
 *
 * v1 is the plain PriceTrackingService in the default package: recordPrice,
 * getPriceSummary, getPriceHistory and getLowestPriceRetailer. The v2/v3
 * classes that used to live in this file moved to
 * PriceTrackingServiceV2Test.java and PriceTrackingServiceV3Test.java.
 *
 * Note: the old mixed file did not compile at all - it repeated three method
 * names, imported a v1_basic package that does not exist (v1 is the default
 * package), referenced package-private v2 classes from outside their package
 * and referenced v3 service classes that Java v3 does not have.
 */
public class PriceTrackingServiceTest {

    private PriceTrackingService service;

    @Before
    public void setUp() {
        service = new PriceTrackingService();
    }

    @Test
    public void testPriceRecordingAndBasicSummary() {
        Instant now = Instant.now();
        service.recordPrice(new PriceObservation("p1", now.minusSeconds(3600), 100.0, "RetailerA"));
        service.recordPrice(new PriceObservation("p1", now, 90.0, "RetailerA"));

        Optional<ProductPriceSummary> summaryOpt = service.getPriceSummary("p1");
        Assert.assertTrue(summaryOpt.isPresent());
        ProductPriceSummary summary = summaryOpt.get();

        Assert.assertEquals("p1", summary.getProductId());
        Assert.assertEquals(90.0, summary.getMinPrice(), 0.001);
        Assert.assertEquals(100.0, summary.getMaxPrice(), 0.001);
        Assert.assertEquals(90.0, summary.getCurrentPrice(), 0.001);
        Assert.assertEquals(now, summary.getLastUpdated());
    }

    @Test
    public void testGetPriceHistory() {
        Instant now = Instant.now();
        Instant t1 = now.minus(2, ChronoUnit.DAYS);
        Instant t2 = now.minus(1, ChronoUnit.DAYS);
        Instant t3 = now;

        service.recordPrice(new PriceObservation("p2", t1, 20.0, "RetailerB"));
        service.recordPrice(new PriceObservation("p2", t2, 18.0, "RetailerB"));
        service.recordPrice(new PriceObservation("p2", t3, 19.0, "RetailerC"));

        // Query between t1 and t2
        List<PriceObservation> history = service.getPriceHistory("p2", t1, t2);
        Assert.assertEquals(2, history.size());
        Assert.assertEquals(t1, history.get(0).getTimestamp());
        Assert.assertEquals(t2, history.get(1).getTimestamp());

        // Query exact match for t3
        List<PriceObservation> historyT3 = service.getPriceHistory("p2", t3, t3);
        Assert.assertEquals(1, historyT3.size());
        Assert.assertEquals("RetailerC", historyT3.get(0).getRetailer());
    }

    @Test
    public void testSummaryMetricsWithMultipleRetailers() {
        Instant now = Instant.now();
        service.recordPrice(new PriceObservation("p3", now.minusSeconds(100), 50.0, "RetailerA"));
        service.recordPrice(new PriceObservation("p3", now.minusSeconds(50), 45.0, "RetailerA"));

        service.recordPrice(new PriceObservation("p3", now.minusSeconds(80), 55.0, "RetailerB"));
        service.recordPrice(new PriceObservation("p3", now, 48.0, "RetailerB"));

        Optional<ProductPriceSummary> summaryOpt = service.getPriceSummary("p3");
        Assert.assertTrue(summaryOpt.isPresent());
        ProductPriceSummary summary = summaryOpt.get();

        Assert.assertEquals(45.0, summary.getMinPrice(), 0.001);
        Assert.assertEquals(55.0, summary.getMaxPrice(), 0.001);
        Assert.assertEquals(48.0, summary.getCurrentPrice(), 0.001); // RetailerB has the most recent update
        Assert.assertEquals(now, summary.getLastUpdated());
    }

    @Test
    public void testMultiRetailerLowestPrice() {
        Instant now = Instant.now();

        // Retailer A has an older lower price, but its current price is higher
        service.recordPrice(new PriceObservation("p4", now.minusSeconds(1000), 10.0, "RetailerA"));
        service.recordPrice(new PriceObservation("p4", now, 30.0, "RetailerA"));

        // Retailer B has a lower current price
        service.recordPrice(new PriceObservation("p4", now.minusSeconds(500), 35.0, "RetailerB"));
        service.recordPrice(new PriceObservation("p4", now.minusSeconds(10), 20.0, "RetailerB"));

        Optional<String> lowestRetailerOpt = service.getLowestPriceRetailer("p4");
        Assert.assertTrue(lowestRetailerOpt.isPresent());
        Assert.assertEquals("RetailerB", lowestRetailerOpt.get());
    }

    @Test
    public void testEmptyHistoryEdgeCases() {
        Assert.assertFalse(service.getPriceSummary("unknown_product").isPresent());
        Assert.assertFalse(service.getLowestPriceRetailer("unknown_product").isPresent());
        Assert.assertTrue(service.getPriceHistory("unknown_product", Instant.MIN, Instant.MAX).isEmpty());
    }
}
