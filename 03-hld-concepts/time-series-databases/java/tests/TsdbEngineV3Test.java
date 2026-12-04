package tests;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import v3_blocks.TsdbEngine;

/**
 * Tests for the v3 TsdbEngine: blocked series storage with range queries,
 * cardinality limits, downsampling and retention.
 */
public class TsdbEngineV3Test {

    @Test
    public void testInsertAndRangeQuery() {
        TsdbEngine db = new TsdbEngine(1000);
        db.insert("cpu", 100, 1.0);
        db.insert("cpu", 200, 2.0);
        db.insert("cpu", 300, 3.0);
        List<TsdbEngine.Point> res = db.rangeQuery("cpu", 150, 350);
        assertEquals(2, res.size());
        assertEquals(200, res.get(0).ts);
        assertEquals(2.0, res.get(0).value);
        assertEquals(300, res.get(1).ts);
        // Edge: an unknown metric queries empty.
        assertTrue(db.rangeQuery("unknown", 0, 1000).isEmpty());
        // Pinned as current behavior: rangeQuery is inclusive on both ends.
        assertEquals(2, db.rangeQuery("cpu", 200, 300).size());
        assertEquals(1, db.rangeQuery("cpu", 100, 100).size());
    }

    @Test
    public void testRangeQueryOnAnUnknownMetricCreatesNoSeries() {
        TsdbEngine db = new TsdbEngine(2);
        db.insert("cpu", 100, 1.0);
        assertTrue(db.rangeQuery("unknown", 0, 1000).isEmpty());
        db.insert("mem", 100, 1.0); // still room if the query added nothing
        assertEquals(1, db.rangeQuery("mem", 0, 1000).size());
    }

    @Test
    public void testEqualTimestampWriteIsAccepted() {
        // Pinned as current behavior: only strictly older writes are
        // rejected, so a duplicate timestamp appends.
        TsdbEngine db = new TsdbEngine(1000);
        db.insert("cpu", 100, 1.0);
        db.insert("cpu", 100, 2.0);
        assertEquals(2, db.rangeQuery("cpu", 0, 1000).size());
        assertEquals(1.0, db.rangeQuery("cpu", 0, 1000).get(0).value);
        assertEquals(2.0, db.rangeQuery("cpu", 0, 1000).get(1).value);
    }

    @Test
    public void testOutOfOrderWriteThrows() {
        // Edge: a point older than the series tail is rejected.
        TsdbEngine db = new TsdbEngine(1000);
        db.insert("cpu", 100, 1.0);
        assertThrows(IllegalArgumentException.class, () -> db.insert("cpu", 50, 2.0));
    }

    @Test
    public void testCardinalityLimitRejectsNewSeries() {
        // Pinned as current behavior: java throws IllegalStateException while
        // python raises ValueError (message differs too).
        TsdbEngine db = new TsdbEngine(2);
        db.insert("cpu", 100, 1.0);
        db.insert("mem", 100, 1.0);
        assertThrows(IllegalStateException.class, () -> db.insert("disk", 100, 1.0));
        // Existing series still accept points at the limit.
        db.insert("cpu", 200, 2.0);
        assertEquals(2, db.rangeQuery("cpu", 0, 1000).size());
    }

    @Test
    public void testDownsampleAveragesBuckets() {
        TsdbEngine db = new TsdbEngine(1000);
        db.insert("cpu", 10, 1.0);
        db.insert("cpu", 15, 2.0);
        db.insert("cpu", 25, 3.0);
        db.insert("cpu", 35, 3.0);
        List<TsdbEngine.Point> res = db.downsample("cpu", 20);
        assertEquals(2, res.size());
        assertEquals(0, res.get(0).ts);
        assertEquals(1.5, res.get(0).value, 1e-9);
        assertEquals(20, res.get(1).ts);
        assertEquals(3.0, res.get(1).value, 1e-9);
    }

    @Test
    public void testRetentionDropsOldPointsAndEmptySeries() {
        TsdbEngine db = new TsdbEngine(1000);
        db.insert("cpu", 100, 1.0);
        db.insert("cpu", 200, 2.0);
        db.insert("old", 50, 1.0);
        db.applyRetention(150);
        assertEquals(1, db.rangeQuery("cpu", 0, 1000).size());
        assertEquals(200, db.rangeQuery("cpu", 0, 1000).get(0).ts);
        // A series with nothing left is removed entirely.
        assertTrue(db.rangeQuery("old", 0, 1000).isEmpty());
        // Pinned as current behavior: retention keeps ts >= cutoff (inclusive).
        db.insert("edge", 150, 1.0);
        db.applyRetention(150);
        assertEquals(1, db.rangeQuery("edge", 0, 1000).size());
    }

    @Test
    public void testRetentionRemovesAnEmptiedSeriesSoItsSlotFreesUp() {
        TsdbEngine db = new TsdbEngine(1);
        db.insert("old", 50, 1.0);
        db.applyRetention(150); // empties and removes "old"
        db.insert("new", 200, 2.0); // must not hit the cardinality limit
        assertEquals(1, db.rangeQuery("new", 0, 1000).size());
    }
}
