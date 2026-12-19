package v2_extended;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class CacheStatisticsTest {

    @Test
    public void testBasicStatisticsTracking() {
        CacheStatistics stats = new CacheStatistics();
        
        stats.recordPut();
        stats.recordHit();
        stats.recordHit();
        stats.recordMiss();
        
        Assertions.assertEquals(1, stats.getPuts());
        Assertions.assertEquals(2, stats.getHits());
        Assertions.assertEquals(1, stats.getMisses());
        Assertions.assertEquals(3, stats.getTotalRequests());
        Assertions.assertEquals(2.0 / 3.0, stats.getHitRatio(), 0.001);
    }

    @Test
    public void testStatisticsResetAndEmptyState() {
        CacheStatistics stats = new CacheStatistics();
        
        // Initial state
        Assertions.assertEquals(0, stats.getHits());
        Assertions.assertEquals(0.0, stats.getHitRatio());
        
        // Populate and reset
        stats.recordHit();
        stats.recordEviction();
        stats.reset();
        
        Assertions.assertEquals(0, stats.getHits());
        Assertions.assertEquals(0, stats.getEvictions());
        Assertions.assertEquals(0, stats.getTotalRequests());
    }

    @Test
    public void testHitRatioCalculationWithZeroRequests() {
        CacheStatistics stats = new CacheStatistics();
        
        // Verify that division by zero is handled gracefully
        Assertions.assertEquals(0.0, stats.getHitRatio());
        Assertions.assertEquals(1.0, stats.getMissRatio());
        
        stats.recordMiss();
        // 0 hits / 1 total = 0.0
        Assertions.assertEquals(0.0, stats.getHitRatio());
        // 1.0 - 0.0 = 1.0
        Assertions.assertEquals(1.0, stats.getMissRatio());
    }
}
