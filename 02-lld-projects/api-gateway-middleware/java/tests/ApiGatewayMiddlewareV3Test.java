import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Behaviour of the v3 response-cache filter: hits short-circuit the backend,
 * entries expire on the injected clock, the size cap evicts the least recently
 * used entry, and the Vary-style headers separate otherwise identical requests.
 */
class ApiGatewayMiddlewareV3Test {

    private static final long TTL_MS = 5_000L;

    /** Mutable clock so every test advances time instead of sleeping. */
    private static final class FakeClock {
        private final AtomicLong now = new AtomicLong(1_000L);

        long get() {
            return now.get();
        }

        void advance(long millis) {
            now.addAndGet(millis);
        }
    }

    private static final class Fixture {
        final FakeClock clock = new FakeClock();
        final ResponseCache cache;
        final AtomicInteger backendCalls = new AtomicInteger();
        final AtomicInteger downstreamFilterCalls = new AtomicInteger();
        final ApiGateway gateway = new ApiGateway();

        Fixture(int maxEntries) {
            this(maxEntries, Collections.<String>emptyList());
        }

        Fixture(int maxEntries, List<String> varyHeaders) {
            cache = new ResponseCache(maxEntries, TTL_MS, clock::get);
            CachingFilter cachingFilter = new CachingFilter(cache, varyHeaders,
                    Collections.singleton("GET"), "X-Cache");
            List<OrderedFilter> routeFilters = Arrays.asList(
                    new OrderedFilter("cache", 90, cachingFilter),
                    new OrderedFilter("downstream", 95, (context, chain) -> {
                        downstreamFilterCalls.incrementAndGet();
                        chain.doFilter(context);
                    }));
            gateway.addRoute("/api/orders", routeFilters, context -> {
                int call = backendCalls.incrementAndGet();
                context.getResponse().setStatusCode(200);
                context.getResponse().setBody("{\"call\":" + call + "}");
            });
        }

        ResponseContext get(String path, String... headerPairs) throws Exception {
            Map<String, String> headers = new HashMap<>();
            for (int i = 0; i + 1 < headerPairs.length; i += 2) {
                headers.put(headerPairs[i], headerPairs[i + 1]);
            }
            return gateway.handle(new RequestContext("GET", path, headers));
        }

        ResponseContext request(String method, String path) throws Exception {
            return gateway.handle(new RequestContext(method, path, new HashMap<>()));
        }
    }

    @Test
    void testRepeatRequestIsServedFromTheCacheWithoutTheBackend() throws Exception {
        Fixture fixture = new Fixture(10);

        ResponseContext first = fixture.get("/api/orders/1");
        ResponseContext second = fixture.get("/api/orders/1");

        assertEquals(1, fixture.backendCalls.get(), "backend must run once");
        assertEquals("MISS", first.getHeader("X-Cache"));
        assertEquals("HIT", second.getHeader("X-Cache"));
        assertEquals(first.getBody(), second.getBody(), "hit must replay the stored body");
        assertEquals(1L, fixture.cache.getHits());
        assertEquals(1L, fixture.cache.getMisses());
    }

    @Test
    void testCacheHitSkipsTheFiltersBehindIt() throws Exception {
        Fixture fixture = new Fixture(10);

        fixture.get("/api/orders/1");
        assertEquals(1, fixture.downstreamFilterCalls.get(), "downstream filter runs on the miss");

        fixture.get("/api/orders/1");
        assertEquals(1, fixture.downstreamFilterCalls.get(), "a hit must not reach downstream filters");
    }

    @Test
    void testEntryExpiresAfterTheTtlOnTheInjectedClock() throws Exception {
        Fixture fixture = new Fixture(10);

        fixture.get("/api/orders/1");
        fixture.clock.advance(TTL_MS - 1);
        assertEquals("HIT", fixture.get("/api/orders/1").getHeader("X-Cache"),
                "one millisecond before the TTL the entry is still fresh");

        fixture.clock.advance(1);
        ResponseContext afterExpiry = fixture.get("/api/orders/1");

        assertEquals("MISS", afterExpiry.getHeader("X-Cache"), "at the TTL the entry is stale");
        assertEquals(2, fixture.backendCalls.get());
        assertEquals(1L, fixture.cache.getExpirations());
        assertEquals(1, fixture.cache.size(), "the stale entry is replaced by the fresh one");
    }

    @Test
    void testLeastRecentlyUsedEntryIsEvictedAtTheCap() throws Exception {
        Fixture fixture = new Fixture(2);

        fixture.get("/api/orders/a");
        fixture.get("/api/orders/b");
        fixture.get("/api/orders/a");
        fixture.get("/api/orders/c");

        assertEquals(2, fixture.cache.size(), "the cap holds");
        assertEquals(1L, fixture.cache.getEvictions());
        assertEquals("HIT", fixture.get("/api/orders/a").getHeader("X-Cache"),
                "the entry read again must survive");
        assertEquals("MISS", fixture.get("/api/orders/b").getHeader("X-Cache"),
                "the least recently used entry must be the one evicted");
    }

    @Test
    void testVaryHeaderSeparatesEntries() throws Exception {
        Fixture fixture = new Fixture(10, Collections.singletonList("Accept-Language"));

        ResponseContext english = fixture.get("/api/orders/1", "Accept-Language", "en");
        ResponseContext french = fixture.get("/api/orders/1", "Accept-Language", "fr");

        assertEquals("MISS", english.getHeader("X-Cache"));
        assertEquals("MISS", french.getHeader("X-Cache"), "a different vary value is a different key");
        assertEquals(2, fixture.backendCalls.get());
        assertEquals(2, fixture.cache.size());
        assertEquals("HIT", fixture.get("/api/orders/1", "Accept-Language", "en").getHeader("X-Cache"));
    }

    @Test
    void testNonCacheableMethodIsNeverStored() throws Exception {
        Fixture fixture = new Fixture(10);

        fixture.request("POST", "/api/orders/1");
        fixture.request("POST", "/api/orders/1");

        assertEquals(2, fixture.backendCalls.get(), "POST must reach the backend every time");
        assertEquals(0, fixture.cache.size(), "POST must not be stored");
        assertEquals(0L, fixture.cache.getHits());
        assertEquals(0L, fixture.cache.getMisses());
    }

    @Test
    void testNonOkResponseIsNotStored() throws Exception {
        Fixture fixture = new Fixture(10);
        AtomicInteger failingCalls = new AtomicInteger();
        List<OrderedFilter> routeFilters = Collections.singletonList(
                new OrderedFilter("cache", 90, new CachingFilter(fixture.cache)));
        fixture.gateway.addRoute("/api/failing", routeFilters, context -> {
            failingCalls.incrementAndGet();
            context.getResponse().setStatusCode(503);
            context.getResponse().setBody("{\"error\":\"down\"}");
        });

        fixture.get("/api/failing");
        fixture.get("/api/failing");

        assertEquals(2, failingCalls.get(), "a 503 must not be cached");
        assertEquals(0, fixture.cache.size());
    }

    @Test
    void testExpiredEntryIsDroppedOnRead() throws Exception {
        Fixture fixture = new Fixture(10);

        fixture.get("/api/orders/1");
        assertEquals(1, fixture.cache.size());
        fixture.clock.advance(TTL_MS);

        fixture.get("/api/orders/1");
        assertEquals(1L, fixture.cache.getExpirations(), "the stale entry is removed, not just ignored");
        assertEquals(1, fixture.cache.size());
    }

    @Test
    void testCacheRejectsNonPositiveLimits() {
        assertThrows(IllegalArgumentException.class, () -> new ResponseCache(0, TTL_MS));
        assertThrows(IllegalArgumentException.class, () -> new ResponseCache(1, 0L));
        assertThrows(IllegalArgumentException.class, () -> new ResponseCache(1, TTL_MS, null));
    }
}
