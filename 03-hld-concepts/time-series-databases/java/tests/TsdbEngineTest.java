package v3_blocks;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;
import java.util.List;

public class TsdbEngineTest {

    @Test
    public void testInsertAndRangeQueryNormalCase() {
        TsdbEngine engine = new TsdbEngine(10);
        engine.insert("cpu", 100L, 1.0);
        engine.insert("cpu", 200L, 2.0);
        
        List<TsdbEngine.Point> results = engine.rangeQuery("cpu", 150L, 250L);
        
        Assertions.assertEquals(1, results.size());
        Assertions.assertEquals(200L, results.get(0).ts);
        Assertions.assertEquals(2.0, results.get(0).value, 0.001);
    }

    @Test
    public void testEmptyRangeQueryReturnsEmptyList() {
        TsdbEngine engine = new TsdbEngine(10);
        List<TsdbEngine.Point> results = engine.rangeQuery("nonexistent", 0L, 1000L);
        
        Assertions.assertNotNull(results);
        Assertions.assertEquals(0, results.size());
    }

    @Test
    public void testCardinalityLimitThrowsException() {
        TsdbEngine engine = new TsdbEngine(1);
        engine.insert("metric1", 100L, 1.0);
        
        Assertions.assertThrows(IllegalStateException.class, () -> {
            engine.insert("metric2", 100L, 1.0);
        });
    }

    @Test
    public void testOutOfOrderInsertionThrowsException() {
        TsdbEngine.SeriesBlock block = new TsdbEngine.SeriesBlock();
        block.add(200L, 1.0);
        
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            block.add(100L, 2.0);
        });
    }
}
