import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;

/**
 * Tests for the v2-scaled CachedUrlShorteningService (CachedUrlShorteningService.java)
 * with the real in-memory repository, cache and queue plus test-only fakes for the
 * generator and a failing queue. Compile against the v2-scaled folder. The existing
 * multi-version UrlShortenerTest.java is left as is.
 */
class CachedUrlShorteningServiceV2Test {

    /** Test-only generator that hands out a fixed sequence, then repeats the last value. */
    static class SequenceGenerator implements ShortCodeGenerator {
        final List<String> codes;
        int calls = 0;

        SequenceGenerator(String... codes) {
            this.codes = Arrays.asList(codes);
        }

        @Override
        public String generate() {
            int i = Math.min(calls, codes.size() - 1);
            calls++;
            return codes.get(i);
        }

        @Override
        public boolean isValidCustomAlias(String alias) {
            return new CounterBasedGenerator().isValidCustomAlias(alias);
        }
    }

    /** Test-only queue that always fails to publish, with a configurable exception. */
    static class FailingQueue implements MessageQueue {
        final RuntimeException error;

        FailingQueue() {
            this(new IllegalStateException("queue down"));
        }

        FailingQueue(RuntimeException error) {
            this.error = error;
        }

        @Override
        public void publishClickEvent(ClickEvent event) {
            throw error;
        }
    }

    /** Test-only cache that records the ttl of every put. */
    static class RecordingCache extends InMemoryUrlCache {
        final List<Integer> ttls = new ArrayList<>();

        @Override
        public void put(String shortCode, String longUrl, int ttlSeconds) {
            ttls.add(ttlSeconds);
            super.put(shortCode, longUrl, ttlSeconds);
        }
    }

    private static final String BASE = "http://short.ly";

    private static CachedUrlShorteningService service(UrlRepository repo, ShortCodeGenerator gen,
                                                      UrlCache cache, MessageQueue queue) {
        return new CachedUrlShorteningService(repo, gen, cache, queue, BASE);
    }

    @Test
    void testCreateStoresCachesAndBuildsShortUrl() {
        InMemoryUrlRepository repo = new InMemoryUrlRepository();
        InMemoryUrlCache cache = new InMemoryUrlCache();
        CachedUrlShorteningService svc = service(repo, new SequenceGenerator("abc1234"), cache,
                new InMemoryMessageQueue());

        CreateUrlResponse r = svc.createShortUrl(new CreateUrlRequest("https://example.com/a", null, null, "u1"));

        assertEquals("abc1234", r.getShortCode());
        assertEquals("http://short.ly/abc1234", r.getShortUrl());
        assertEquals("https://example.com/a", r.getLongUrl());
        assertNull(r.getExpiresAt());
        assertTrue(repo.existsByShortCode("abc1234"));
        assertTrue(cache.exists("abc1234"));
        assertFalse(repo.findByShortCode("abc1234").get().isCustom());
        assertEquals("u1", repo.findByShortCode("abc1234").get().getUserId());
    }

    @Test
    void testCustomAliasIsValidatedAndMustBeUnique() {
        InMemoryUrlRepository repo = new InMemoryUrlRepository();
        CachedUrlShorteningService svc = service(repo, new SequenceGenerator("zzz0000"),
                new InMemoryUrlCache(), new InMemoryMessageQueue());

        CreateUrlResponse r = svc.createShortUrl(new CreateUrlRequest("https://example.com/a", "my-link", null, null));
        assertEquals("my-link", r.getShortCode());
        assertTrue(repo.findByShortCode("my-link").get().isCustom());

        assertThrows(AliasAlreadyExistsException.class,
                () -> svc.createShortUrl(new CreateUrlRequest("https://example.com/b", "my-link", null, null)));
        assertThrows(IllegalArgumentException.class,
                () -> svc.createShortUrl(new CreateUrlRequest("https://example.com/b", "ab", null, null)));
        assertThrows(IllegalArgumentException.class,
                () -> svc.createShortUrl(new CreateUrlRequest("https://example.com/b", "-bad", null, null)));
    }

    @Test
    void testAliasTakenOnlyInCacheOrOnlyInRepositoryIsRejected() {
        InMemoryUrlRepository repo = new InMemoryUrlRepository();
        InMemoryUrlCache cache = new InMemoryUrlCache();
        CachedUrlShorteningService svc = service(repo, new SequenceGenerator("zzz0000"), cache, new InMemoryMessageQueue());
        cache.put("cache-only", "https://example.com/c", 60);
        repo.save(new UrlEntity("repo-only", "https://example.com/r", null, null, false));

        assertThrows(AliasAlreadyExistsException.class,
                () -> svc.createShortUrl(new CreateUrlRequest("https://example.com/x", "cache-only", null, null)));
        assertThrows(AliasAlreadyExistsException.class,
                () -> svc.createShortUrl(new CreateUrlRequest("https://example.com/x", "repo-only", null, null)));
    }

    @Test
    void testGeneratedCodeTakenOnlyInCacheOrOnlyInRepositoryIsSkipped() {
        InMemoryUrlRepository repo = new InMemoryUrlRepository();
        InMemoryUrlCache cache = new InMemoryUrlCache();
        cache.put("incache", "https://example.com/c", 60);
        repo.save(new UrlEntity("inrepo", "https://example.com/r", null, null, false));
        SequenceGenerator gen = new SequenceGenerator("incache", "inrepo", "fresh01");
        CachedUrlShorteningService svc = service(repo, gen, cache, new InMemoryMessageQueue());

        assertEquals("fresh01", svc.createShortUrl(new CreateUrlRequest("https://example.com/x")).getShortCode());
        assertEquals(3, gen.calls);
    }

    @Test
    void testUrlValidationRejectsEmptyMalformedAndNonHttp() {
        CachedUrlShorteningService svc = service(new InMemoryUrlRepository(), new SequenceGenerator("abc1234"),
                new InMemoryUrlCache(), new InMemoryMessageQueue());

        assertThrows(IllegalArgumentException.class, () -> svc.createShortUrl(new CreateUrlRequest(null)));
        assertThrows(IllegalArgumentException.class, () -> svc.createShortUrl(new CreateUrlRequest("")));
        assertThrows(IllegalArgumentException.class, () -> svc.createShortUrl(new CreateUrlRequest("not a url")));
        assertThrows(IllegalArgumentException.class, () -> svc.createShortUrl(new CreateUrlRequest("ftp://example.com/x")));
        assertDoesNotThrow(() -> svc.createShortUrl(new CreateUrlRequest("HTTP://example.com/x")));
    }

    @Test
    void testGeneratedCodeCollisionRetriesAtMostFiveTimesThenOverwrites() {
        InMemoryUrlRepository repo = new InMemoryUrlRepository();
        repo.save(new UrlEntity("dup", "https://old.example.com", null, null, false));
        SequenceGenerator gen = new SequenceGenerator("dup");
        CachedUrlShorteningService svc = service(repo, gen, new InMemoryUrlCache(), new InMemoryMessageQueue());

        CreateUrlResponse r = svc.createShortUrl(new CreateUrlRequest("https://new.example.com"));

        // current behavior: 1 initial call + 5 retries, then the colliding code is used anyway
        assertEquals(6, gen.calls);
        assertEquals("dup", r.getShortCode());
        assertEquals("https://new.example.com", repo.findByShortCode("dup").get().getLongUrl());

        SequenceGenerator gen2 = new SequenceGenerator("dup", "fresh01");
        CachedUrlShorteningService svc2 = service(repo, gen2, new InMemoryUrlCache(), new InMemoryMessageQueue());
        assertEquals("fresh01", svc2.createShortUrl(new CreateUrlRequest("https://third.example.com")).getShortCode());
        assertEquals(2, gen2.calls);
    }

    @Test
    void testResolveUsesCacheAndPublishesClickEvents() {
        InMemoryUrlRepository repo = new InMemoryUrlRepository();
        InMemoryMessageQueue queue = new InMemoryMessageQueue();
        CachedUrlShorteningService svc = service(repo, new SequenceGenerator("abc1234"), new InMemoryUrlCache(), queue);
        svc.createShortUrl(new CreateUrlRequest("https://example.com/a"));

        assertEquals(Optional.of("https://example.com/a"), svc.getOriginalUrl("abc1234"));
        assertEquals(Optional.of("https://example.com/a"), svc.getOriginalUrl("abc1234"));

        List<ClickEvent> events = queue.drain();
        assertEquals(2, events.size());
        assertEquals("abc1234", events.get(0).getShortCode());
        assertNull(events.get(0).getCountry());
        assertEquals(0, queue.drain().size());
        // the service only publishes events; the repository counter is untouched
        assertEquals(0L, repo.findByShortCode("abc1234").get().getClickCount());
    }

    @Test
    void testResolveFallsBackToRepositoryAndRepopulatesCache() {
        InMemoryUrlRepository repo = new InMemoryUrlRepository();
        InMemoryUrlCache cache = new InMemoryUrlCache();
        repo.save(new UrlEntity("stored1", "https://example.com/s", null, null, false));
        InMemoryMessageQueue queue = new InMemoryMessageQueue();
        CachedUrlShorteningService svc = service(repo, new SequenceGenerator("x"), cache, queue);

        assertFalse(cache.exists("stored1"));
        assertEquals(Optional.of("https://example.com/s"), svc.getOriginalUrl("stored1"));
        assertTrue(cache.exists("stored1"));
        // the repository-hit path publishes a click event too
        List<ClickEvent> events = queue.drain();
        assertEquals(1, events.size());
        assertEquals("stored1", events.get(0).getShortCode());
        // a miss publishes nothing
        assertEquals(Optional.empty(), svc.getOriginalUrl("missing"));
        assertEquals(0, queue.drain().size());
    }

    @Test
    void testCacheTtlIsOneDayOnCreateAndOnRepositoryFill() {
        InMemoryUrlRepository repo = new InMemoryUrlRepository();
        RecordingCache cache = new RecordingCache();
        CachedUrlShorteningService svc = service(repo, new SequenceGenerator("abc1234"), cache, new InMemoryMessageQueue());
        svc.createShortUrl(new CreateUrlRequest("https://example.com/a"));
        repo.save(new UrlEntity("stored1", "https://example.com/s", null, null, false));
        svc.getOriginalUrl("stored1");

        assertEquals(Arrays.asList(86400, 86400), cache.ttls);
    }

    @Test
    void testExpiredEntryThrowsAndEvictsButCachedCopyStillResolves() {
        InMemoryUrlRepository repo = new InMemoryUrlRepository();
        InMemoryUrlCache cache = new InMemoryUrlCache();
        repo.save(new UrlEntity("old0001", "https://example.com/o", Instant.now().minusSeconds(60), null, false));
        CachedUrlShorteningService svc = service(repo, new SequenceGenerator("x"), cache, new InMemoryMessageQueue());

        assertThrows(UrlExpiredException.class, () -> svc.getOriginalUrl("old0001"));
        assertFalse(cache.exists("old0001"));

        // current behavior: a still-cached copy is served without an expiry check
        cache.put("old0001", "https://example.com/o", 60);
        assertEquals(Optional.of("https://example.com/o"), svc.getOriginalUrl("old0001"));
    }

    @Test
    void testQueueFailureDoesNotBreakResolution() {
        InMemoryUrlRepository repo = new InMemoryUrlRepository();
        repo.save(new UrlEntity("q000001", "https://example.com/q", null, null, false));
        CachedUrlShorteningService svc = service(repo, new SequenceGenerator("x"), new InMemoryUrlCache(), new FailingQueue());

        assertEquals(Optional.of("https://example.com/q"), svc.getOriginalUrl("q000001"));
        assertEquals(Optional.of("https://example.com/q"), svc.getOriginalUrl("q000001"));

        // a different exception type from the queue is swallowed as well
        CachedUrlShorteningService other = service(repo, new SequenceGenerator("x"), new InMemoryUrlCache(),
                new FailingQueue(new UnsupportedOperationException("other")));
        assertEquals(Optional.of("https://example.com/q"), other.getOriginalUrl("q000001"));
    }

    @Test
    void testStatsAndDelete() {
        InMemoryUrlRepository repo = new InMemoryUrlRepository();
        InMemoryUrlCache cache = new InMemoryUrlCache();
        CachedUrlShorteningService svc = service(repo, new SequenceGenerator("abc1234"), cache, new InMemoryMessageQueue());
        svc.createShortUrl(new CreateUrlRequest("https://example.com/a"));
        repo.incrementClickCount("abc1234");
        repo.incrementClickCount("abc1234");

        UrlStats stats = svc.getStats("abc1234").get();
        assertEquals("abc1234", stats.getShortCode());
        assertEquals("https://example.com/a", stats.getLongUrl());
        assertEquals(2L, stats.getClickCount());
        assertEquals(Optional.empty(), svc.getStats("nope"));

        assertTrue(svc.deleteUrl("abc1234"));
        assertFalse(cache.exists("abc1234"));
        assertEquals(Optional.empty(), svc.getOriginalUrl("abc1234"));
        assertFalse(svc.deleteUrl("abc1234"));

        // current behavior: nothing is evicted from the cache when the repository had nothing to delete
        cache.put("ghost", "https://example.com/g", 60);
        assertFalse(svc.deleteUrl("ghost"));
        assertTrue(cache.exists("ghost"));
    }

    @Test
    void testExpiryTimeIsStoredAndReturned() {
        InMemoryUrlRepository repo = new InMemoryUrlRepository();
        CachedUrlShorteningService svc = service(repo, new SequenceGenerator("abc1234"), new InMemoryUrlCache(),
                new InMemoryMessageQueue());
        Instant expiry = Instant.now().plusSeconds(3600);

        CreateUrlResponse r = svc.createShortUrl(new CreateUrlRequest("https://example.com/a", null, expiry, null));

        assertEquals(expiry, r.getExpiresAt());
        assertEquals(expiry, repo.findByShortCode("abc1234").get().getExpiresAt());
        assertEquals(expiry, svc.getStats("abc1234").get().getExpiresAt());
        assertEquals(r.getCreatedAt(), svc.getStats("abc1234").get().getCreatedAt());
    }

    @Test
    void testInMemoryUrlCacheExpiresEntriesAndEvicts() {
        InMemoryUrlCache cache = new InMemoryUrlCache();
        cache.put("a", "https://example.com/a", 60);
        cache.put("b", "https://example.com/b", 0);
        assertEquals(Optional.of("https://example.com/a"), cache.get("a"));
        assertTrue(cache.exists("a"));
        try {
            Thread.sleep(5);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        assertFalse(cache.exists("b"));
        assertEquals(Optional.empty(), cache.get("b"));
        // a 60 second entry is still alive well after 100 ms
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        assertTrue(cache.exists("a"));
        cache.evict("a");
        assertFalse(cache.exists("a"));
    }

    @Test
    void testInMemoryUrlRepositoryIndexesAndDeletes() {
        InMemoryUrlRepository repo = new InMemoryUrlRepository();
        repo.save(new UrlEntity("c1", "https://example.com/1", null, "u1", false));
        repo.save(new UrlEntity("c2", "https://example.com/2", null, "u1", true));
        repo.save(new UrlEntity("c3", "https://example.com/3", null, "u2", false));

        assertEquals(2, repo.findByUserId("u1").size());
        assertEquals(0, repo.findByUserId("nobody").size());
        assertEquals("c3", repo.findByLongUrl("https://example.com/3").get().getShortCode());
        assertTrue(repo.deleteByShortCode("c3"));
        assertEquals(Optional.empty(), repo.findByLongUrl("https://example.com/3"));
        assertFalse(repo.deleteByShortCode("c3"));
        repo.incrementClickCount("unknown");
    }

    @Test
    void testEntityBuilderRequiresShortCodeAndLongUrl() {
        assertThrows(IllegalStateException.class, () -> new UrlEntityBuilder().longUrl("https://example.com").build());
        assertThrows(IllegalStateException.class, () -> new UrlEntityBuilder().shortCode("abc").build());
        UrlEntity e = new UrlEntityBuilder().shortCode("abc").longUrl("https://example.com").build();
        assertEquals("abc", e.getShortCode());
        assertFalse(e.isCustom());
        assertFalse(e.isExpired());
        assertEquals(0L, e.getClickCount());
    }

    /** Cheap shape pins: plain interfaces with exactly these operations. */
    @Test
    void testCollaboratorInterfacesKeepTheirOperationsAndStayPlain() {
        Object[][] expected = {
            {UrlCache.class, "evict,exists,get,put"},
            {MessageQueue.class, "publishClickEvent"},
            {UrlRepository.class, "deleteByShortCode,existsByShortCode,findByLongUrl,findByShortCode,findByUserId,incrementClickCount,save"},
            {ShortCodeGenerator.class, "generate,isValidCustomAlias"},
            {UrlShorteningService.class, "createShortUrl,deleteUrl,getOriginalUrl,getStats"}
        };
        for (Object[] row : expected) {
            Class<?> type = (Class<?>) row[0];
            TreeSet<String> names = new TreeSet<>();
            for (Method m : type.getDeclaredMethods()) {
                names.add(m.getName());
                assertFalse(m.isDefault());
            }
            assertTrue(type.isInterface());
            assertEquals(0, type.getTypeParameters().length);
            assertEquals(0, type.getDeclaredFields().length);
            assertEquals(new TreeSet<>(Arrays.asList(((String) row[1]).split(","))), names);
        }
    }
}
