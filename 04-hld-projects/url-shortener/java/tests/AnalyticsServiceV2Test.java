import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Tests for the v2-scaled InMemoryAnalyticsService and ClickEventProcessor
 * (AnalyticsService.java). Compile against the v2-scaled folder. The existing
 * multi-version UrlShortenerTest.java is left as is.
 */
class AnalyticsServiceV2Test {

    private static LocalDate today(ClickEvent e) {
        return LocalDate.ofInstant(e.getTimestamp(), ZoneOffset.UTC);
    }

    /** Test-only analytics that fails for one short code and counts the rest. */
    static class FlakyAnalytics implements AnalyticsService {
        final List<String> recorded = new ArrayList<>();

        @Override
        public void recordClick(ClickEvent event) {
            if ("bad".equals(event.getShortCode())) {
                throw new UnsupportedOperationException("boom");
            }
            synchronized (recorded) {
                recorded.add(event.getShortCode());
            }
        }

        @Override
        public long getTotalClicks(String shortCode) {
            return 0;
        }

        @Override
        public long getDailyClicks(String shortCode, LocalDate date) {
            return 0;
        }

        @Override
        public UrlAnalytics getAnalytics(String shortCode) {
            return null;
        }

        int count() {
            synchronized (recorded) {
                return recorded.size();
            }
        }
    }

    @Test
    void testRecordClickCountsTotalDailyCountryAndReferrer() {
        InMemoryAnalyticsService svc = new InMemoryAnalyticsService();
        ClickEvent e1 = new ClickEvent("abc", "ua", "https://ref.example", "h1", "US");
        ClickEvent e2 = new ClickEvent("abc", "ua", "https://ref.example", "h2", "IN");
        ClickEvent e3 = new ClickEvent("abc", "ua", "", "h3", null);
        svc.recordClick(e1);
        svc.recordClick(e2);
        svc.recordClick(e3);

        assertEquals(3L, svc.getTotalClicks("abc"));
        assertEquals(3L, svc.getDailyClicks("abc", today(e1)));
        assertEquals(0L, svc.getDailyClicks("abc", LocalDate.of(2000, 1, 1)));

        UrlAnalytics a = svc.getAnalytics("abc");
        assertEquals("abc", a.getShortCode());
        assertEquals(3L, a.getTotalClicks());
        Map<String, Long> byCountry = a.getClicksByCountry();
        assertEquals(2, byCountry.size());
        assertEquals(Long.valueOf(1), byCountry.get("US"));
        assertEquals(Long.valueOf(1), byCountry.get("IN"));
        // the empty referrer and the null country are skipped
        assertEquals(1, a.getTopReferrers().size());
        assertEquals(Long.valueOf(2), a.getTopReferrers().get("https://ref.example"));
        assertEquals(Long.valueOf(3), a.getClicksByDate().get(today(e1).toString()));
    }

    @Test
    void testShortCodesDoNotLeakIntoEachOthersAnalytics() {
        InMemoryAnalyticsService svc = new InMemoryAnalyticsService();
        svc.recordClick(new ClickEvent("ab", null, "r1", null, "US"));
        svc.recordClick(new ClickEvent("abc", null, "r2", null, "FR"));

        UrlAnalytics a = svc.getAnalytics("ab");
        assertEquals(1L, a.getTotalClicks());
        assertEquals(1, a.getClicksByCountry().size());
        assertEquals(Long.valueOf(1), a.getClicksByCountry().get("US"));
        assertEquals(Long.valueOf(1), a.getTopReferrers().get("r1"));
        assertNull(a.getTopReferrers().get("r2"));
        assertEquals(1, a.getTopReferrers().size());
        assertEquals(1, a.getClicksByDate().size());
        assertEquals(Long.valueOf(1), a.getClicksByDate().values().iterator().next());
    }

    @Test
    void testUnknownShortCodeHasEmptyAnalytics() {
        InMemoryAnalyticsService svc = new InMemoryAnalyticsService();
        assertEquals(0L, svc.getTotalClicks("none"));
        UrlAnalytics a = svc.getAnalytics("none");
        assertEquals(0L, a.getTotalClicks());
        assertTrue(a.getClicksByDate().isEmpty());
        assertTrue(a.getClicksByCountry().isEmpty());
        assertTrue(a.getTopReferrers().isEmpty());
    }

    @Test
    void testClickEventCarriesItsFieldsAndATimestamp() {
        ClickEvent e = new ClickEvent("abc", "agent", "ref", "hash", "US");
        assertEquals("abc", e.getShortCode());
        assertEquals("agent", e.getUserAgent());
        assertEquals("ref", e.getReferrer());
        assertEquals("hash", e.getIpHash());
        assertEquals("US", e.getCountry());
        assertNotNull(e.getTimestamp());
    }

    @Test
    void testProcessorDrainsQueueIntoAnalyticsAndRepositoryCounters() throws Exception {
        InMemoryMessageQueue queue = new InMemoryMessageQueue();
        InMemoryAnalyticsService analytics = new InMemoryAnalyticsService();
        InMemoryUrlRepository repo = new InMemoryUrlRepository();
        repo.save(new UrlEntity("abc", "https://example.com", null, null, false));
        queue.publishClickEvent(new ClickEvent("abc", null, null, null, "US"));
        queue.publishClickEvent(new ClickEvent("abc", null, null, null, "US"));

        ClickEventProcessor processor = new ClickEventProcessor(queue, analytics, repo);
        Thread t = new Thread(processor);
        t.start();
        long deadline = System.currentTimeMillis() + 3000;
        while (analytics.getTotalClicks("abc") < 2 && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        processor.stop();
        t.join(2000);

        assertFalse(t.isAlive());
        assertEquals(2L, analytics.getTotalClicks("abc"));
        assertEquals(2L, repo.findByShortCode("abc").get().getClickCount());
    }

    @Test
    void testProcessorSkipsAFailingEventAndKeepsProcessing() throws Exception {
        InMemoryMessageQueue queue = new InMemoryMessageQueue();
        FlakyAnalytics analytics = new FlakyAnalytics();
        InMemoryUrlRepository repo = new InMemoryUrlRepository();
        repo.save(new UrlEntity("good", "https://example.com", null, null, false));
        repo.save(new UrlEntity("bad", "https://example.com/b", null, null, false));
        queue.publishClickEvent(new ClickEvent("bad", null, null, null, null));
        queue.publishClickEvent(new ClickEvent("good", null, null, null, null));

        ClickEventProcessor processor = new ClickEventProcessor(queue, analytics, repo);
        Thread t = new Thread(processor);
        t.start();
        long deadline = System.currentTimeMillis() + 3000;
        while (analytics.count() < 1 && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        processor.stop();
        t.join(2000);

        assertEquals(1, analytics.count());
        assertEquals(1L, repo.findByShortCode("good").get().getClickCount());
        // the failing event never reaches the repository counter
        assertEquals(0L, repo.findByShortCode("bad").get().getClickCount());
    }

    /** Cheap shape pin for AnalyticsService: plain interface with exactly these operations. */
    @Test
    void testAnalyticsServiceInterfaceShape() {
        TreeSet<String> names = new TreeSet<>();
        for (Method m : AnalyticsService.class.getDeclaredMethods()) {
            names.add(m.getName());
            assertFalse(m.isDefault());
        }
        assertTrue(AnalyticsService.class.isInterface());
        assertEquals(0, AnalyticsService.class.getTypeParameters().length);
        assertEquals(0, AnalyticsService.class.getDeclaredFields().length);
        assertEquals(new TreeSet<>(Arrays.asList("getAnalytics", "getDailyClicks", "getTotalClicks", "recordClick")), names);
    }
}
