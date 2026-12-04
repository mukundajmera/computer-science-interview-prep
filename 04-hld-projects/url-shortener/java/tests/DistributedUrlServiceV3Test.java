import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tests for the v3-distributed MultiRegionUrlService, ConsistentHashRouter,
 * SimpleCircuitBreaker, ReplicationManager and CacheStats (DistributedUrlService.java)
 * with in-test fakes for the regional services and the distributed cache. Compile
 * against the v3-distributed folder. The existing multi-version UrlShortenerTest.java
 * is left as is.
 */
class DistributedUrlServiceV3Test {

    /** Test-only regional service backed by a map. */
    static class FakeRegion implements RegionalService {
        final String region;
        final Map<String, String> urls = new ConcurrentHashMap<>();
        final AtomicInteger getCalls = new AtomicInteger();
        final AtomicInteger replicateCalls = new AtomicInteger();
        boolean failReads = false;
        int created = 0;
        long clicks;

        FakeRegion(String region) {
            this.region = region;
        }

        @Override
        public CreateUrlResponse createUrl(CreateUrlRequest request, String baseUrl) {
            created++;
            String code = region + "-code" + created;
            urls.put(code, request.getLongUrl());
            return new CreateUrlResponse(code, baseUrl, request.getLongUrl(), Instant.now(), request.getExpiresAt());
        }

        @Override
        public Optional<String> getUrl(String shortCode) {
            getCalls.incrementAndGet();
            if (failReads) {
                throw new IllegalStateException("region down");
            }
            return Optional.ofNullable(urls.get(shortCode));
        }

        @Override
        public Optional<UrlStats> getStats(String shortCode) {
            String url = urls.get(shortCode);
            if (url == null) {
                return Optional.empty();
            }
            return Optional.of(new UrlStats(shortCode, url, clicks, Instant.now(), null));
        }

        @Override
        public boolean deleteUrl(String shortCode) {
            return urls.remove(shortCode) != null;
        }

        @Override
        public void replicate(String shortCode, String longUrl) {
            replicateCalls.incrementAndGet();
            urls.put(shortCode, longUrl);
        }

        @Override
        public String getRegion() {
            return region;
        }
    }

    /** Test-only distributed cache: one map serves as both the local and the global tier. */
    static class FakeCache implements DistributedCache {
        final Map<String, String> local = new HashMap<>();
        final Map<String, String> global = new HashMap<>();
        final List<String> invalidated = new ArrayList<>();
        final List<Integer> ttls = new ArrayList<>();

        @Override
        public Optional<String> getLocal(String shortCode) {
            return Optional.ofNullable(local.get(shortCode));
        }

        @Override
        public void invalidateGlobal(String shortCode) {
            invalidated.add(shortCode);
            local.remove(shortCode);
            global.remove(shortCode);
        }

        @Override
        public CacheStats getStats() {
            return new CacheStats(0, 0, 0);
        }

        @Override
        public Optional<String> get(String shortCode) {
            return Optional.ofNullable(global.get(shortCode));
        }

        @Override
        public void put(String shortCode, String longUrl, int ttlSeconds) {
            ttls.add(ttlSeconds);
            global.put(shortCode, longUrl);
        }

        @Override
        public void evict(String shortCode) {
            global.remove(shortCode);
        }

        @Override
        public boolean exists(String shortCode) {
            return global.containsKey(shortCode);
        }
    }

    private final List<MultiRegionUrlService> created = new ArrayList<>();

    private MultiRegionUrlService build(String current, Map<String, RegionalService> regions, DistributedCache cache) {
        MultiRegionUrlService svc = new MultiRegionUrlService(current, regions, cache, "http://short.ly");
        created.add(svc);
        return svc;
    }

    /** Stops the replication pool so the test JVM can exit; the field is private. */
    private void shutdownPools() throws Exception {
        for (MultiRegionUrlService svc : created) {
            Field f = MultiRegionUrlService.class.getDeclaredField("replicationManager");
            f.setAccessible(true);
            ((ReplicationManager) f.get(svc)).shutdown();
        }
    }

    private static Map<String, RegionalService> regions(FakeRegion... rs) {
        Map<String, RegionalService> m = new LinkedHashMap<>();
        for (FakeRegion r : rs) {
            m.put(r.region, r);
        }
        return m;
    }

    @Test
    void testCreateWritesLocallyCachesAndReplicatesToOtherRegions() throws Exception {
        FakeRegion us = new FakeRegion("us");
        FakeRegion eu = new FakeRegion("eu");
        FakeRegion ap = new FakeRegion("ap");
        FakeCache cache = new FakeCache();
        MultiRegionUrlService svc = build("us", regions(us, eu, ap), cache);

        CreateUrlResponse r = svc.createShortUrl(new CreateUrlRequest("https://example.com/a"));

        assertEquals("us-code1", r.getShortCode());
        assertEquals("http://short.ly/us-code1", r.getShortUrl());
        assertEquals("https://example.com/a", us.urls.get("us-code1"));
        assertEquals("https://example.com/a", cache.global.get("us-code1"));
        assertEquals(Arrays.asList(86400), cache.ttls);
        long deadline = System.currentTimeMillis() + 3000;
        while ((eu.replicateCalls.get() < 1 || ap.replicateCalls.get() < 1) && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        assertEquals(1, eu.replicateCalls.get());
        assertEquals(1, ap.replicateCalls.get());
        assertEquals(0, us.replicateCalls.get());
        shutdownPools();
    }

    @Test
    void testResolveOrderIsLocalCacheThenGlobalCacheThenDataRegion() {
        FakeRegion us = new FakeRegion("us");
        FakeRegion eu = new FakeRegion("eu");
        FakeCache cache = new FakeCache();
        MultiRegionUrlService svc = build("us", regions(us, eu), cache);
        String dataRegion = svc.getDataRegion("key1");
        FakeRegion owner = dataRegion.equals("us") ? us : eu;
        owner.urls.put("key1", "https://example.com/owner");

        // miss in both caches: the data region is read once and the global cache is filled
        assertEquals(Optional.of("https://example.com/owner"), svc.getOriginalUrl("key1"));
        assertEquals(1, owner.getCalls.get());
        assertEquals("https://example.com/owner", cache.global.get("key1"));
        assertEquals(Arrays.asList(86400), cache.ttls);

        // now served from the global cache without touching the region
        assertEquals(Optional.of("https://example.com/owner"), svc.getOriginalUrl("key1"));
        assertEquals(1, owner.getCalls.get());

        // the local tier wins over the global tier
        cache.local.put("key1", "https://example.com/local");
        assertEquals(Optional.of("https://example.com/local"), svc.getOriginalUrl("key1"));
    }

    @Test
    void testResolveFallsBackToOtherRegionsWhenDataRegionFails() {
        FakeRegion us = new FakeRegion("us");
        FakeRegion eu = new FakeRegion("eu");
        MultiRegionUrlService svc = build("us", regions(us, eu), new FakeCache());
        String dataRegion = svc.getDataRegion("key2");
        FakeRegion owner = dataRegion.equals("us") ? us : eu;
        FakeRegion other = dataRegion.equals("us") ? eu : us;
        owner.failReads = true;
        other.urls.put("key2", "https://example.com/replica");

        assertEquals(Optional.of("https://example.com/replica"), svc.getOriginalUrl("key2"));
        assertEquals(Optional.empty(), svc.getOriginalUrl("nowhere"));
    }

    @Test
    void testDeleteRemovesFromEveryRegionAndInvalidatesGlobally() {
        FakeRegion us = new FakeRegion("us");
        FakeRegion eu = new FakeRegion("eu");
        FakeCache cache = new FakeCache();
        MultiRegionUrlService svc = build("us", regions(us, eu), cache);
        us.urls.put("d1", "https://example.com/d");
        eu.urls.put("d1", "https://example.com/d");

        assertTrue(svc.deleteUrl("d1"));
        assertFalse(us.urls.containsKey("d1"));
        assertFalse(eu.urls.containsKey("d1"));
        assertEquals(Arrays.asList("d1"), cache.invalidated);

        // current behavior: the global cache is invalidated even when nothing was deleted
        assertFalse(svc.deleteUrl("d1"));
        assertEquals(Arrays.asList("d1", "d1"), cache.invalidated);
    }

    @Test
    void testStatsComeFromTheDataRegionAndRegionAccessorsWork() {
        FakeRegion us = new FakeRegion("us");
        FakeRegion eu = new FakeRegion("eu");
        MultiRegionUrlService svc = build("eu", regions(us, eu), new FakeCache());
        us.clicks = 7L;
        eu.clicks = 9L;
        // pick a key whose data region is "us", so it differs from the current region "eu"
        String key = null;
        for (int i = 0; i < 1000 && key == null; i++) {
            if (svc.getDataRegion("s" + i).equals("us")) {
                key = "s" + i;
            }
        }
        assertNotNull(key);
        us.urls.put(key, "https://example.com/s");
        eu.urls.put(key, "https://example.com/s");

        assertEquals("eu", svc.getCurrentRegion());
        // stats come from the data region (us), not from the current region (eu)
        assertEquals(7L, svc.getStats(key).get().getClickCount());
        assertEquals(Optional.empty(), svc.getStats("missing"));
    }

    @Test
    void testReplicateToRegionsSkipsCurrentRegionAndMissingUrls() {
        FakeRegion us = new FakeRegion("us");
        FakeRegion eu = new FakeRegion("eu");
        MultiRegionUrlService svc = build("us", regions(us, eu), new FakeCache());
        us.urls.put("r1", "https://example.com/r");

        svc.replicateToRegions("r1", Arrays.asList("us", "eu"));
        assertEquals(0, us.replicateCalls.get());
        assertEquals(1, eu.replicateCalls.get());
        assertEquals("https://example.com/r", eu.urls.get("r1"));

        svc.replicateToRegions("unknown", Arrays.asList("eu"));
        assertEquals(1, eu.replicateCalls.get());
    }

    @Test
    void testConsistentHashRouterIsStableAndRejectsEmptyRing() {
        Set<String> names = new HashSet<>(Arrays.asList("us", "eu", "ap"));
        ConsistentHashRouter router = new ConsistentHashRouter(names);
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 300; i++) {
            String key = "key-" + i;
            String region = router.getRegion(key);
            assertTrue(names.contains(region));
            assertEquals(region, router.getRegion(key));
            assertEquals(region, new ConsistentHashRouter(names).getRegion(key));
            seen.add(region);
        }
        // current behavior: String.hashCode placement is lumpy, so only require that several regions get keys
        assertTrue(seen.size() >= 2);
        assertEquals("solo", new ConsistentHashRouter(new HashSet<>(Arrays.asList("solo"))).getRegion("anything"));
        assertThrows(IllegalStateException.class, () -> new ConsistentHashRouter(new HashSet<String>()).getRegion("x"));
    }

    @Test
    void testCircuitBreakerOpensAtThresholdAndSuccessResets() {
        SimpleCircuitBreaker breaker = new SimpleCircuitBreaker(3, 60000);
        assertFalse(breaker.isOpen());
        breaker.recordFailure();
        breaker.recordFailure();
        assertFalse(breaker.isOpen());
        breaker.recordFailure();
        assertTrue(breaker.isOpen());
        breaker.recordSuccess();
        assertFalse(breaker.isOpen());

        breaker.recordFailure();
        breaker.recordFailure();
        breaker.recordSuccess();
        breaker.recordFailure();
        assertFalse(breaker.isOpen());
    }

    @Test
    void testCircuitBreakerExecuteUsesFallbackOnFailureAndWhileOpen() {
        SimpleCircuitBreaker breaker = new SimpleCircuitBreaker(2, 60000);
        AtomicInteger operationCalls = new AtomicInteger();

        assertEquals("ok", breaker.execute(() -> {
            operationCalls.incrementAndGet();
            return "ok";
        }, () -> "fallback"));

        for (int i = 0; i < 2; i++) {
            assertEquals("fallback", breaker.<String>execute(() -> {
                operationCalls.incrementAndGet();
                throw new IllegalStateException("fail");
            }, () -> "fallback"));
        }
        assertTrue(breaker.isOpen());
        int before = operationCalls.get();
        assertEquals("fallback", breaker.execute(() -> {
            operationCalls.incrementAndGet();
            return "ok";
        }, () -> "fallback"));
        assertEquals(before, operationCalls.get());
    }

    @Test
    void testSuccessfulExecuteResetsTheFailureCount() {
        SimpleCircuitBreaker breaker = new SimpleCircuitBreaker(2, 60000);
        breaker.<String>execute(() -> {
            throw new IllegalStateException("fail");
        }, () -> "fallback");
        assertEquals("ok", breaker.execute(() -> "ok", () -> "fallback"));
        breaker.<String>execute(() -> {
            throw new IllegalStateException("fail");
        }, () -> "fallback");

        // one failure, a success, one failure: the threshold of 2 was never reached
        assertFalse(breaker.isOpen());
    }

    @Test
    void testServiceStopsCallingTheDataRegionAfterFiveFailures() {
        FakeRegion us = new FakeRegion("us");
        FakeRegion eu = new FakeRegion("eu");
        MultiRegionUrlService svc = build("us", regions(us, eu), new FakeCache());
        String dataRegion = svc.getDataRegion("brk");
        FakeRegion owner = dataRegion.equals("us") ? us : eu;
        FakeRegion other = dataRegion.equals("us") ? eu : us;
        owner.failReads = true;
        other.urls.put("brk", "https://example.com/replica");

        for (int i = 0; i < 8; i++) {
            assertEquals(Optional.of("https://example.com/replica"), svc.getOriginalUrl("brk"));
        }

        // the service-level breaker opens at 5 consecutive failures: calls 6 to 8 skip the data region
        assertEquals(5, owner.getCalls.get());
    }

    @Test
    void testCircuitBreakerClosesAgainAfterResetTime() throws Exception {
        SimpleCircuitBreaker breaker = new SimpleCircuitBreaker(1, 150);
        breaker.recordFailure();
        assertTrue(breaker.isOpen());
        Thread.sleep(500);
        assertFalse(breaker.isOpen());
    }

    @Test
    void testReplicationManagerSkipsUnknownRegionsAndSurvivesFailures() throws Exception {
        FakeRegion eu = new FakeRegion("eu") {
            @Override
            public void replicate(String shortCode, String longUrl) {
                replicateCalls.incrementAndGet();
                throw new IllegalStateException("replica down");
            }
        };
        FakeRegion ap = new FakeRegion("ap");
        ReplicationManager manager = new ReplicationManager(regions(eu, ap));
        manager.replicateAsync("c1", "https://example.com/c", Arrays.asList("eu", "ghost", "ap"));
        long deadline = System.currentTimeMillis() + 3000;
        while ((eu.replicateCalls.get() < 1 || ap.replicateCalls.get() < 1) && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        manager.shutdown();

        assertEquals(1, eu.replicateCalls.get());
        assertEquals("https://example.com/c", ap.urls.get("c1"));
    }

    @Test
    void testCacheStatsHitRatio() {
        CacheStats s = new CacheStats(3, 1, 2);
        assertEquals(3L, s.getHits());
        assertEquals(1L, s.getMisses());
        assertEquals(2L, s.getEvictions());
        assertEquals(0.75, s.getHitRatio(), 0.0001);
        double idle = new CacheStats(0, 0, 5).getHitRatio();
        assertFalse(Double.isNaN(idle));
        assertTrue(idle == 0.0);
        assertTrue(new CacheStats(1, 0, 0).getHitRatio() == 1.0);
        assertTrue(new CacheStats(0, 1, 0).getHitRatio() == 0.0);
        assertEquals(0.25, new CacheStats(1, 3, 0).getHitRatio(), 0.0001);
        assertEquals(1.0, new CacheStats(4, 0, 0).getHitRatio(), 0.0);
    }

    @Test
    void testExecutionResultFactories() {
        ExecutionResult ok = ExecutionResult.success("cp-1");
        assertTrue(ok.isSuccess());
        assertEquals("cp-1", ok.getCheckpointId());
        assertNull(ok.getErrorMessage());
        assertFalse(ok.isRetryable());

        ExecutionResult retry = ExecutionResult.failure("cp-2", "timeout", true);
        assertFalse(retry.isSuccess());
        assertEquals("cp-2", retry.getCheckpointId());
        assertEquals("timeout", retry.getErrorMessage());
        assertTrue(retry.isRetryable());

        ExecutionResult fatal = ExecutionResult.failure("cp-3", "bad input", false);
        assertFalse(fatal.isSuccess());
        assertFalse(fatal.isRetryable());
        assertEquals("bad input", fatal.getErrorMessage());
    }

    /** Cheap shape pins for the v3 interfaces: plain interfaces with exactly these operations. */
    @Test
    void testV3InterfacesKeepTheirOperationsAndStayPlain() {
        Object[][] expected = {
            {DistributedUrlService.class, "getCurrentRegion,getDataRegion,replicateToRegions"},
            {CircuitBreaker.class, "execute,isOpen,recordFailure,recordSuccess"},
            {DistributedCache.class, "getLocal,getStats,invalidateGlobal"},
            {RegionalService.class, "createUrl,deleteUrl,getRegion,getStats,getUrl,replicate"}
        };
        for (Object[] row : expected) {
            Class<?> type = (Class<?>) row[0];
            TreeSet<String> names = new TreeSet<>();
            for (Method m : type.getDeclaredMethods()) {
                names.add(m.getName());
                assertFalse(m.isDefault());
            }
            assertTrue(type.isInterface());
            assertEquals(0, type.getDeclaredFields().length);
            assertEquals(new TreeSet<>(Arrays.asList(((String) row[1]).split(","))), names);
        }
    }
}
