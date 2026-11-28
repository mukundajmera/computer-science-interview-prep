import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class ProximityServiceV3Test {

    // ------------------------------------------------------------------
    // v1/v2 parity tests: same scenarios as ProximityServiceV2Test, run
    // against v3 (the v3 cache must never change observable results).
    // ------------------------------------------------------------------

    @Test
    public void testGeohashEncodeDecodeAccuracy() {
        double lat = 37.7749;
        double lon = -122.4194;
        String geohash = GeohashUtilV3.encode(lat, lon, 6);
        assertEquals(6, geohash.length());

        double[] coords = GeohashUtilV3.decode(geohash);
        assertTrue(Math.abs(coords[0] - lat) < 0.01);
        assertTrue(Math.abs(coords[1] - lon) < 0.01);
    }

    @Test
    public void testEightNeighborExpansion() {
        String geohash = GeohashUtilV3.encode(37.7749, -122.4194, 6);
        List<String> neighbors = GeohashUtilV3.getNeighbors(geohash);
        assertEquals(8, neighbors.size());
        assertFalse(neighbors.contains(geohash));
        for (String n : neighbors) {
            assertEquals(6, n.length());
        }
    }

    @Test
    public void testNearbySearchFiltersWithinRadius() {
        ProximityServiceV3 service = new ProximityServiceV3();
        service.addBusiness(new BusinessV3("1", 37.7749, -122.4194));
        service.addBusiness(new BusinessV3("2", 37.7839, -122.4194));
        service.addBusiness(new BusinessV3("3", 37.8649, -122.4194));

        List<BusinessV3> nearby2km = service.getNearbyBusinesses(37.7749, -122.4194, 2.0);
        assertEquals(2, nearby2km.size());

        List<BusinessV3> nearby20km = service.getNearbyBusinesses(37.7749, -122.4194, 20.0);
        assertEquals(3, nearby20km.size());
    }

    @Test
    public void testHaversineDistanceSorting() {
        ProximityServiceV3 service = new ProximityServiceV3();
        service.addBusiness(new BusinessV3("b1", 40.7138, -74.0060)); // Closest
        service.addBusiness(new BusinessV3("b2", 40.7158, -74.0060)); // Furthest
        service.addBusiness(new BusinessV3("b3", 40.7148, -74.0060)); // Middle

        List<BusinessV3> results = service.getNearbyBusinesses(40.7128, -74.0060, 5.0);
        assertEquals(3, results.size());
        assertEquals("b1", results.get(0).getId());
        assertEquals("b3", results.get(1).getId());
        assertEquals("b2", results.get(2).getId());
    }

    @Test
    public void testBusinessUpsertAndRemoval() {
        ProximityServiceV3 service = new ProximityServiceV3();
        service.addBusiness(new BusinessV3("1", 37.0, -122.0));

        List<BusinessV3> results = service.getNearbyBusinesses(37.0, -122.0, 1.0);
        assertEquals(1, results.size());

        service.addBusiness(new BusinessV3("1", 38.0, -122.0));
        results = service.getNearbyBusinesses(37.0, -122.0, 1.0);
        assertEquals(0, results.size());

        results = service.getNearbyBusinesses(38.0, -122.0, 1.0);
        assertEquals(1, results.size());

        service.removeBusiness("1");
        results = service.getNearbyBusinesses(38.0, -122.0, 1.0);
        assertEquals(0, results.size());
    }

    private ProximityServiceV3 denseService() {
        ProximityServiceV3 service = new ProximityServiceV3();
        // 6 businesses in a line heading north from the query point.
        for (int i = 1; i <= 6; i++) {
            service.addBusiness(new BusinessV3("b" + i, 37.7749 + i * 0.001, -122.4194));
        }
        return service;
    }

    private static List<String> ids(List<BusinessV3> businesses) {
        List<String> out = new ArrayList<>();
        for (BusinessV3 b : businesses) {
            out.add(b.getId());
        }
        return out;
    }

    @Test
    public void testPaginationPagesInDistanceOrder() {
        ProximityServiceV3 service = denseService();

        ProximityServiceV3.SearchPage page1 = service.searchNearby(
                37.7749, -122.4194, 2.0, null, null, null, 2, 1);
        assertEquals(6, page1.total);
        assertEquals(Arrays.asList("b1", "b2"), ids(page1.businesses), "page 1 is the true closest");

        ProximityServiceV3.SearchPage page2 = service.searchNearby(
                37.7749, -122.4194, 2.0, null, null, null, 2, 2);
        assertEquals(Arrays.asList("b3", "b4"), ids(page2.businesses));

        ProximityServiceV3.SearchPage page3 = service.searchNearby(
                37.7749, -122.4194, 2.0, null, null, null, 2, 3);
        assertEquals(Arrays.asList("b5", "b6"), ids(page3.businesses));
    }

    @Test
    public void testPaginationBeyondEndAndValidation() {
        ProximityServiceV3 service = denseService();

        ProximityServiceV3.SearchPage beyond = service.searchNearby(
                37.7749, -122.4194, 2.0, null, null, null, 2, 4);
        assertTrue(beyond.businesses.isEmpty());
        assertEquals(6, beyond.total, "total counts all matches, not the page");

        assertThrows(IllegalArgumentException.class,
                () -> service.searchNearby(37.7749, -122.4194, 2.0, null, null, null, 0, 1));
        assertThrows(IllegalArgumentException.class,
                () -> service.searchNearby(37.7749, -122.4194, 2.0, null, null, null, 2, 0));
    }

    @Test
    public void testFilterByCategory() {
        ProximityServiceV3 service = new ProximityServiceV3();
        service.addBusiness(new BusinessV3("r1", 37.7759, -122.4194, "restaurant", 0.0, true));
        service.addBusiness(new BusinessV3("c1", 37.7769, -122.4194, "cafe", 0.0, true));

        ProximityServiceV3.SearchPage result = service.searchNearby(
                37.7749, -122.4194, 2.0, "cafe", null, null, null, 1);
        assertEquals(Arrays.asList("c1"), ids(result.businesses));
        assertEquals(1, result.total);
    }

    @Test
    public void testFilterByMinRatingAndOpenNow() {
        ProximityServiceV3 service = new ProximityServiceV3();
        service.addBusiness(new BusinessV3("low", 37.7759, -122.4194, "", 3.5, true));
        service.addBusiness(new BusinessV3("high-closed", 37.7769, -122.4194, "", 4.8, false));
        service.addBusiness(new BusinessV3("high-open", 37.7779, -122.4194, "", 4.5, true));

        ProximityServiceV3.SearchPage result = service.searchNearby(
                37.7749, -122.4194, 2.0, null, 4.0, true, null, 1);
        assertEquals(Arrays.asList("high-open"), ids(result.businesses));

        ProximityServiceV3.SearchPage allRated = service.searchNearby(
                37.7749, -122.4194, 2.0, null, 4.0, null, null, 1);
        assertEquals(Arrays.asList("high-closed", "high-open"), ids(allRated.businesses));
    }

    @Test
    public void testShardedQueryTouchesOnlyRelevantShards() {
        ProximityServiceV3 service = new ProximityServiceV3();
        service.addBusiness(new BusinessV3("sf1", 37.7749, -122.4194));
        service.addBusiness(new BusinessV3("nyc1", 40.7128, -74.0060));

        assertEquals(2, service.shardCount(), "businesses land in different shards");

        service.getNearbyBusinesses(37.7749, -122.4194, 2.0);
        assertEquals(1, service.getLastQueryShardsTouched(), "SF query scans only the SF shard");
        assertEquals(1, service.getQueriesRun());
        assertEquals(2, service.shardCount(), "a search never creates shard maps");
    }

    @Test
    public void testShardedIndexFindsSameResultsAsFullScan() {
        ProximityServiceV3 service = new ProximityServiceV3();
        double[][] points = {
            {37.7749, -122.4194}, {37.7849, -122.4094},
            {37.7649, -122.4294}, {38.7749, -122.4194},
        };
        String[] ids = {"a", "b", "c", "d"};
        for (int i = 0; i < ids.length; i++) {
            service.addBusiness(new BusinessV3(ids[i], points[i][0], points[i][1]));
        }

        List<BusinessV3> found = service.getNearbyBusinesses(37.7749, -122.4194, 3.0);

        // Independent full scan without the shard structure.
        List<String> expected = new ArrayList<>();
        for (int i = 0; i < ids.length; i++) {
            double dist = GeohashUtilV3.haversineDistance(37.7749, -122.4194, points[i][0], points[i][1]);
            if (dist <= 3.0) {
                expected.add(ids[i]);
            }
        }
        expected.sort((x, y) -> Double.compare(
                GeohashUtilV3.haversineDistance(37.7749, -122.4194, points[indexOf(ids, x)][0], points[indexOf(ids, x)][1]),
                GeohashUtilV3.haversineDistance(37.7749, -122.4194, points[indexOf(ids, y)][0], points[indexOf(ids, y)][1])));

        assertEquals(expected, ids(found));
    }

    private static int indexOf(String[] ids, String id) {
        for (int i = 0; i < ids.length; i++) {
            if (ids[i].equals(id)) {
                return i;
            }
        }
        return -1;
    }

    @Test
    public void testRemovalCleansEmptyShard() {
        ProximityServiceV3 service = new ProximityServiceV3();
        service.addBusiness(new BusinessV3("only", 37.7749, -122.4194));
        assertEquals(1, service.shardCount());

        service.removeBusiness("only");
        assertEquals(0, service.shardCount(), "empty shards are reclaimed");
    }

    // ------------------------------------------------------------------
    // v3-only tests: one or more per improvement.
    // ------------------------------------------------------------------

    private static double[] cellBounds(double lat, double lon) {
        String geohash = GeohashUtilV3.encode(lat, lon, 6);
        double[] center = GeohashUtilV3.decode(geohash);
        double[] dims = GeohashUtilV3.getDimensions(6);
        return new double[]{center[0] - dims[0] / 2, center[0] + dims[0] / 2,
                            center[1] - dims[1] / 2, center[1] + dims[1] / 2};
    }

    /** rows*cols points spread evenly inside the precision-6 cell of
     * (lat, lon) - one dense geohash cell, deterministic placement. */
    private static List<double[]> gridPoints(double lat, double lon, int rows, int cols) {
        double[] bounds = cellBounds(lat, lon);
        String base = GeohashUtilV3.encode(lat, lon, 6);
        List<double[]> points = new ArrayList<>();
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                double plat = bounds[0] + (bounds[1] - bounds[0]) * (i + 0.5) / rows;
                double plon = bounds[2] + (bounds[3] - bounds[2]) * (j + 0.5) / cols;
                // Guard the premise: every point really is in the base cell.
                assertEquals(base, GeohashUtilV3.encode(plat, plon, 6));
                points.add(new double[]{plat, plon});
            }
        }
        return points;
    }

    // Improvement #1: adaptive cell splitting (FOLLOW-UPS.md #3).

    @Test
    public void testDenseCellSplitsAndStaysSearchable() {
        ProximityServiceV3 service = new ProximityServiceV3(4, 12, 1024, 30.0);
        List<double[]> points = gridPoints(37.7749, -122.4194, 5, 2);
        for (int i = 0; i < points.size(); i++) {
            service.addBusiness(new BusinessV3("g" + i, points.get(i)[0], points.get(i)[1]));
        }

        assertTrue(service.getSplits() >= 1, "a cell past maxCellSize splits deeper");
        for (int length : service.leafCellLengths()) {
            assertTrue(length > 6, "members of a dense area live below the base cell");
        }
        assertEquals(Collections.emptyList(), service.validateInvariants());

        double[] center = GeohashUtilV3.decode(GeohashUtilV3.encode(37.7749, -122.4194, 6));
        List<BusinessV3> found = service.getNearbyBusinesses(center[0], center[1], 1.5);
        List<String> foundIds = ids(found);
        Collections.sort(foundIds);
        List<String> expected = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            expected.add("g" + i);
        }
        Collections.sort(expected);
        assertEquals(expected, foundIds);
    }

    @Test
    public void testSplitBoundsCandidatesExaminedInDenseArea() {
        List<double[]> points = gridPoints(37.7749, -122.4194, 10, 10);
        ProximityServiceV3 splitService = new ProximityServiceV3(10, 12, 1024, 30.0);
        ProximityServiceV3 control = new ProximityServiceV3(100000, 12, 1024, 30.0);
        for (int i = 0; i < points.size(); i++) {
            splitService.addBusiness(new BusinessV3("g" + i, points.get(i)[0], points.get(i)[1]));
            control.addBusiness(new BusinessV3("g" + i, points.get(i)[0], points.get(i)[1]));
        }

        double[] query = points.get(44);  // interior grid point
        List<BusinessV3> splitFound = splitService.getNearbyBusinesses(query[0], query[1], 0.05);
        List<BusinessV3> controlFound = control.getNearbyBusinesses(query[0], query[1], 0.05);

        assertEquals(ids(controlFound), ids(splitFound));
        assertTrue(splitFound.size() >= 1);
        assertEquals(100, control.getLastQueryCandidatesExamined(),
                "unsplit: the whole dense cell is examined");
        assertTrue(splitService.getLastQueryCandidatesExamined() < 60,
                "split: only the overlapping subcells are examined, got "
                        + splitService.getLastQueryCandidatesExamined());
        assertEquals(Collections.emptyList(), splitService.validateInvariants());
    }

    @Test
    public void testDrainedCellMergesBack() {
        ProximityServiceV3 service = new ProximityServiceV3(4, 12, 1024, 30.0);
        List<double[]> points = gridPoints(37.7749, -122.4194, 5, 2);
        for (int i = 0; i < points.size(); i++) {
            service.addBusiness(new BusinessV3("g" + i, points.get(i)[0], points.get(i)[1]));
        }
        assertTrue(service.getSplits() >= 1);

        for (int i = 0; i < 8; i++) {
            service.removeBusiness("g" + i);
        }
        assertTrue(service.getMerges() >= 1, "a subtree drained to the threshold merges back");
        for (int length : service.leafCellLengths()) {
            assertEquals(6, length, "after the merge the base cell is the leaf again");
        }
        assertEquals(Collections.emptyList(), service.validateInvariants());

        List<BusinessV3> found = service.getNearbyBusinesses(points.get(8)[0], points.get(8)[1], 1.5);
        List<String> foundIds = ids(found);
        Collections.sort(foundIds);
        assertEquals(Arrays.asList("g8", "g9"), foundIds);
    }

    // Improvement #2: high-frequency updates with striped locking.

    @Test
    public void testUpdateLocationMovesBusiness() {
        ProximityServiceV3 service = new ProximityServiceV3();
        service.addBusiness(new BusinessV3("m1", 37.7749, -122.4194, "cafe", 4.5, false));
        assertFalse(service.getNearbyBusinesses(37.7749, -122.4194, 1.0).isEmpty());

        service.updateLocation("m1", 40.7128, -74.0060);  // NYC
        assertTrue(service.getNearbyBusinesses(37.7749, -122.4194, 1.0).isEmpty(),
                "gone from the old cell (cached entry invalidated)");
        List<BusinessV3> found = service.getNearbyBusinesses(40.7128, -74.0060, 1.0);
        assertEquals(Arrays.asList("m1"), ids(found));

        BusinessV3 moved = service.getBusiness("m1");
        assertEquals(40.7128, moved.getLat());
        assertEquals(-74.0060, moved.getLon());
        assertEquals("cafe", moved.getCategory());
        assertEquals(4.5, moved.getRating());
        assertFalse(moved.isOpenNow());
        assertEquals(1, service.shardCount(), "the emptied SF shard is reclaimed");
        assertEquals(Collections.emptyList(), service.validateInvariants());
    }

    @Test
    public void testUpdateLocationValidation() {
        ProximityServiceV3 service = new ProximityServiceV3();
        assertThrows(IllegalArgumentException.class,
                () -> service.updateLocation("ghost", 37.0, -122.0));
        assertThrows(IllegalArgumentException.class,
                () -> service.updateLocation("ghost", 91.0, -122.0));
        service.addBusiness(new BusinessV3("m2", 37.0, -122.0));
        assertThrows(IllegalArgumentException.class,
                () -> service.updateLocation("m2", 37.0, 181.0));
        assertEquals(Collections.emptyList(), service.validateInvariants());
    }

    @Test
    public void testConcurrentUpdatesAndSearchesKeepInvariants() throws InterruptedException {
        ProximityServiceV3 service = new ProximityServiceV3(8, 12, 64, 5.0);
        List<double[]> sf = gridPoints(37.7749, -122.4194, 4, 5);
        List<double[]> ny = gridPoints(40.7128, -74.0060, 4, 5);
        List<double[]> sfAlt = gridPoints(37.8, -122.35, 4, 5);
        for (int i = 0; i < 20; i++) {
            service.addBusiness(new BusinessV3("sf" + i, sf.get(i)[0], sf.get(i)[1]));
            service.addBusiness(new BusinessV3("ny" + i, ny.get(i)[0], ny.get(i)[1]));
        }

        ConcurrentLinkedQueue<Throwable> errors = new ConcurrentLinkedQueue<>();
        CountDownLatch ready = new CountDownLatch(8);
        CountDownLatch go = new CountDownLatch(1);

        Runnable mover = () -> {
            ready.countDown();
            try {
                go.await();
            } catch (InterruptedException e) {
                errors.add(e);
                return;
            }
            String threadName = Thread.currentThread().getName();
            try {
                for (int k = 0; k < 150; k++) {
                    double[] spot;
                    String id;
                    switch (threadName) {
                        case "m0": id = "sf" + (k % 20); spot = (k % 2 == 0) ? sfAlt.get(k % 20) : sf.get(k % 20); break;
                        case "m1": id = "sf" + ((k + 7) % 20); spot = (k % 2 == 0) ? sf.get((k + 7) % 20) : sfAlt.get((k + 7) % 20); break;
                        case "m2": id = "ny" + (k % 20); spot = (k % 2 == 0) ? sf.get(k % 20) : ny.get(k % 20); break;
                        default: id = "ny" + ((k + 3) % 20); spot = (k % 2 == 0) ? ny.get((k + 3) % 20) : sf.get((k + 3) % 20); break;
                    }
                    service.updateLocation(id, spot[0], spot[1]);
                }
            } catch (Throwable t) {
                errors.add(t);
            }
        };
        Runnable searcher = () -> {
            ready.countDown();
            try {
                go.await();
                for (int k = 0; k < 150; k++) {
                    if (k % 2 == 1) {
                        service.getNearbyBusinesses(37.7749, -122.4194, 2.0);
                    } else {
                        service.searchNearby(40.7128, -74.0060, 2.0, null, null, null, 5, 1);
                    }
                }
            } catch (Throwable t) {
                errors.add(t);
            }
        };

        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Thread t = new Thread(mover, "m" + i);
            threads.add(t);
        }
        for (int i = 0; i < 4; i++) {
            threads.add(new Thread(searcher, "s" + i));
        }
        for (Thread t : threads) {
            t.start();
        }
        ready.await();
        go.countDown();
        for (Thread t : threads) {
            t.join();
        }

        assertTrue(errors.isEmpty(), "worker threads raised: " + errors);
        assertEquals(Collections.emptyList(), service.validateInvariants(),
                "index and cache stay consistent under concurrent moves and searches");
        assertTrue(service.getQueriesRun() > 0);
    }

    @Test
    public void testCrossShardSplitsMergesNeverRace() throws InterruptedException {
        // Round-2 review fix (reproduced by the reviewer): split/merge
        // bookkeeping is shard-local, so writers in different
        // first-character shards can no longer corrupt each other's
        // population maps or split markers.
        ProximityServiceV3 service = new ProximityServiceV3(3, 12, 64, 5.0);
        double[][] regions = {  // six distant regions, six distinct shard keys
            {37.7749, -122.4194},  // SF
            {40.7128, -74.0060},   // NYC
            {51.5074, -0.1278},    // London
            {48.8566, 2.3522},     // Paris
            {35.6762, 139.6503},   // Tokyo
            {-33.8688, 151.2093},  // Sydney
        };
        List<List<double[]>> grids = new ArrayList<>();
        for (double[] region : regions) {
            grids.add(gridPoints(region[0], region[1], 3, 2));
        }

        ConcurrentLinkedQueue<Throwable> errors = new ConcurrentLinkedQueue<>();
        CountDownLatch ready = new CountDownLatch(regions.length);
        CountDownLatch go = new CountDownLatch(1);
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < regions.length; i++) {
            final int regionIdx = i;
            Thread t = new Thread(() -> {
                ready.countDown();
                try {
                    go.await();
                    List<double[]> grid = grids.get(regionIdx);
                    for (int round = 0; round < 40; round++) {
                        for (int j = 0; j < grid.size(); j++) {
                            service.addBusiness(new BusinessV3(
                                    "r" + regionIdx + "b" + j, grid.get(j)[0], grid.get(j)[1]));
                        }
                        service.getNearbyBusinesses(regions[regionIdx][0], regions[regionIdx][1], 2.0);
                        for (int j = 0; j < grid.size(); j++) {
                            service.removeBusiness("r" + regionIdx + "b" + j);
                        }
                    }
                } catch (Throwable t2) {
                    errors.add(t2);
                }
            }, "w" + i);
            threads.add(t);
        }
        for (Thread t : threads) {
            t.start();
        }
        ready.await();
        go.countDown();
        for (Thread t : threads) {
            t.join();
        }

        assertTrue(errors.isEmpty(), "cross-shard writers raised: " + errors);
        assertEquals(Collections.emptyList(), service.validateInvariants());
    }

    // Improvement #3: bounded result cache with cell-precise invalidation.

    @Test
    public void testCacheHitReplaysRankedSnapshot() {
        ProximityServiceV3 service = new ProximityServiceV3();
        service.addBusiness(new BusinessV3("a", 37.7749, -122.4194));
        service.addBusiness(new BusinessV3("b", 37.7849, -122.4194));

        List<BusinessV3> first = service.getNearbyBusinesses(37.7749, -122.4194, 5.0);
        assertEquals(1, service.getCacheMisses());
        assertEquals(0, service.getCacheHits());
        List<BusinessV3> second = service.getNearbyBusinesses(37.7749, -122.4194, 5.0);
        assertEquals(1, service.getCacheHits());
        assertEquals(ids(first), ids(second), "hit replays the ranked list");
        assertEquals(1, service.cacheSize());

        service.getNearbyBusinesses(37.7749, -122.4194, 6.0);  // different key
        assertEquals(2, service.getCacheMisses());
        assertEquals(2, service.cacheSize());
    }

    @Test
    public void testCacheInvalidatedByNewBusinessInCoveredCell() {
        ProximityServiceV3 service = new ProximityServiceV3();
        service.addBusiness(new BusinessV3("old", 37.7749, -122.4194));
        assertEquals(Arrays.asList("old"), ids(service.getNearbyBusinesses(37.7749, -122.4194, 2.0)));

        service.addBusiness(new BusinessV3("new", 37.7759, -122.4194));
        assertTrue(service.getCacheInvalidations() >= 1);
        assertEquals(Arrays.asList("old", "new"),
                ids(service.getNearbyBusinesses(37.7749, -122.4194, 2.0)),
                "a business added after a cached query is visible in the next one");
    }

    @Test
    public void testCacheInvalidatedByMovesInBothDirections() {
        ProximityServiceV3 service = new ProximityServiceV3();
        service.addBusiness(new BusinessV3("here", 37.7749, -122.4194));
        service.addBusiness(new BusinessV3("far", 40.7128, -74.0060));
        assertEquals(Arrays.asList("here"), ids(service.getNearbyBusinesses(37.7749, -122.4194, 2.0)));

        service.updateLocation("far", 37.7759, -122.4194);  // moves into coverage
        assertEquals(Arrays.asList("here", "far"), ids(service.getNearbyBusinesses(37.7749, -122.4194, 2.0)));

        service.updateLocation("here", 40.7128, -74.0060);  // moves out of coverage
        assertEquals(Arrays.asList("far"), ids(service.getNearbyBusinesses(37.7749, -122.4194, 2.0)));
        assertTrue(service.getCacheInvalidations() >= 2);
        assertEquals(Collections.emptyList(), service.validateInvariants());
    }

    @Test
    public void testCacheBoundedUnderQuerySpray() {
        ProximityServiceV3 service = new ProximityServiceV3(500, 12, 50, 30.0);
        service.addBusiness(new BusinessV3("a", 37.7749, -122.4194));
        for (int i = 0; i < 300; i++) {
            service.getNearbyBusinesses(37.7749, -122.4194, 0.5 + i * 0.01);
        }

        assertEquals(50, service.cacheSize(), "LRU cap holds under a 300-query spray");
        assertEquals(250, service.getCacheEvictions());
        assertTrue(service.cacheReverseReferenceCount() <= 9 * 50,
                "the reverse index is bounded with the cache");
        assertEquals(Collections.emptyList(), service.validateInvariants(),
                "reverse index mirrors the LRU");
    }

    @Test
    public void testCacheTtlExpiry() throws InterruptedException {
        ProximityServiceV3 service = new ProximityServiceV3(500, 12, 1024, 0.02);
        service.addBusiness(new BusinessV3("a", 37.7749, -122.4194));

        service.getNearbyBusinesses(37.7749, -122.4194, 2.0);
        service.getNearbyBusinesses(37.7749, -122.4194, 2.0);
        assertEquals(1, service.getCacheMisses());
        assertEquals(1, service.getCacheHits());

        Thread.sleep(60);
        service.getNearbyBusinesses(37.7749, -122.4194, 2.0);
        assertEquals(2, service.getCacheMisses(), "expired entry counts as a miss");
        assertEquals(1, service.getCacheEvictions(), "expiry eviction is counted");
        assertEquals(1, service.cacheSize());
    }

    @Test
    public void testCacheDisabledMatchesCacheEnabled() {
        ProximityServiceV3 enabled = new ProximityServiceV3();
        ProximityServiceV3 disabled = new ProximityServiceV3(500, 12, 0, 30.0);
        List<double[]> points = gridPoints(37.7749, -122.4194, 4, 5);
        for (int i = 0; i < points.size(); i++) {
            enabled.addBusiness(new BusinessV3("g" + i, points.get(i)[0], points.get(i)[1], "", i % 5, true));
            disabled.addBusiness(new BusinessV3("g" + i, points.get(i)[0], points.get(i)[1], "", i % 5, true));
        }

        Runnable probe = () -> {
            ProximityServiceV3.SearchPage on = enabled.searchNearby(37.7749, -122.4194, 2.0, null, null, null, null, 1);
            ProximityServiceV3.SearchPage off = disabled.searchNearby(37.7749, -122.4194, 2.0, null, null, null, null, 1);
            assertEquals(ids(on.businesses), ids(off.businesses));
            assertEquals(on.total, off.total);

            on = enabled.searchNearby(37.7749, -122.4194, 0.1, null, null, null, null, 1);
            off = disabled.searchNearby(37.7749, -122.4194, 0.1, null, null, null, null, 1);
            assertEquals(ids(on.businesses), ids(off.businesses));

            on = enabled.searchNearby(37.7749, -122.4194, 2.0, null, 3.0, null, null, 1);
            off = disabled.searchNearby(37.7749, -122.4194, 2.0, null, 3.0, null, null, 1);
            assertEquals(ids(on.businesses), ids(off.businesses));
        };

        probe.run();
        enabled.updateLocation("g3", 37.8, -122.4);
        disabled.updateLocation("g3", 37.8, -122.4);
        probe.run();  // the cache must never show the pre-move state
        enabled.removeBusiness("g4");
        disabled.removeBusiness("g4");
        probe.run();
        assertEquals(0, disabled.getCacheHits());
        assertEquals(0, disabled.cacheSize());
    }
}
