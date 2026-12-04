import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import v3optimized.DnsResolver;

/** Tests for the v3 DNS resolver: negative caching (inherited from v2) and health-aware failover. */
public class DnsResolverV3Test {
    /** A records map that counts lookups of each name. */
    static class CountingRecords extends HashMap<String, List<String>> {
        final List<String> lookups = new ArrayList<>();

        @Override
        public List<String> get(Object key) {
            lookups.add((String) key);
            return super.get(key);
        }

        int count(String name) {
            int n = 0;
            for (String l : lookups) {
                if (l.equals(name)) n++;
            }
            return n;
        }
    }

    final long[] now = {1000};
    final CountingRecords records = new CountingRecords();

    DnsResolver make(long negativeTtl) {
        records.put("a.com", Arrays.asList("1.1.1.1", "1.1.1.2"));
        records.put("b.com", Arrays.asList("2.2.2.2"));
        return new DnsResolver(records, negativeTtl, () -> now[0]);
    }

    @Test
    public void cacheHitUntilTtlThenRoundRobin() {
        DnsResolver r = make(30000);
        assertEquals("1.1.1.1", r.resolve("a.com", 10000));
        now[0] += 9999;
        assertEquals("1.1.1.1", r.resolve("a.com", 10000));
        assertEquals(1, records.count("a.com"));
        now[0] += 1;
        assertEquals("1.1.1.2", r.resolve("a.com", 10000));
        now[0] += 10000;
        assertEquals("1.1.1.1", r.resolve("a.com", 10000));
    }

    @Test
    public void rotationVisitsEveryAddressInOrder() {
        DnsResolver r = make(30000);
        records.put("many.com", Arrays.asList("3.3.3.1", "3.3.3.2", "3.3.3.3"));
        List<String> seen = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            seen.add(r.resolve("many.com", 1000));
            now[0] += 1000;
        }
        assertEquals(Arrays.asList("3.3.3.1", "3.3.3.2", "3.3.3.3", "3.3.3.1"), seen);
    }

    @Test
    public void eachDomainHasItsOwnCacheAndRotation() {
        DnsResolver r = make(30000);
        assertEquals("1.1.1.1", r.resolve("a.com", 1000));
        assertEquals("2.2.2.2", r.resolve("b.com", 1000));
        assertEquals("1.1.1.1", r.resolve("a.com", 1000));
    }

    @Test
    public void emptyRecordsAreRejected() {
        try {
            new DnsResolver(new HashMap<String, List<String>>());
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("records cannot be empty", e.getMessage());
        }
        try {
            new DnsResolver(null);
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("records cannot be empty", e.getMessage());
        }
    }

    @Test
    public void anEmptyAddressListIsAMiss() {
        DnsResolver r = make(30000);
        records.put("c.com", new ArrayList<String>());
        assertNull(r.resolve("c.com", 1000));
    }

    @Test
    public void negativeTtlMustBeNonNegative() {
        make(0);
        try {
            make(-1);
            fail("expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            assertEquals("negative_ttl must be >= 0", e.getMessage());
        }
    }

    @Test
    public void aMissIsCachedForTheNegativeTtl() {
        DnsResolver r = make(30000);
        assertNull(r.resolve("x.com", 1000));
        now[0] += 29999;
        assertNull(r.resolve("x.com", 1000));
        assertNull(r.resolve("x.com", 1000));
        assertEquals(1, records.count("x.com"));
        now[0] += 1;
        assertNull(r.resolve("x.com", 1000));
        assertEquals(2, records.count("x.com"));
    }

    @Test
    public void aCachedMissHidesARecordAddedLaterUntilItExpires() {
        DnsResolver r = make(30000);
        assertNull(r.resolve("new.com", 1000));
        records.put("new.com", Arrays.asList("9.9.9.9"));
        assertNull(r.resolve("new.com", 1000));
        now[0] += 30000;
        assertEquals("9.9.9.9", r.resolve("new.com", 1000));
        assertEquals("9.9.9.9", r.resolve("new.com", 1000));
    }

    @Test
    public void zeroNegativeTtlNeverCachesAMiss() {
        DnsResolver r = make(0);
        assertNull(r.resolve("x.com", 1000));
        assertNull(r.resolve("x.com", 1000));
        assertEquals(2, records.count("x.com"));
    }

    @Test
    public void defaultConstructorUsesThirtySecondNegativeTtlAndTheRealClock() throws Exception {
        records.put("a.com", Arrays.asList("1.1.1.1"));
        DnsResolver r = new DnsResolver(records);
        java.lang.reflect.Field ttl = DnsResolver.class.getDeclaredField("negativeTtlMillis");
        ttl.setAccessible(true);
        assertEquals(30000L, ttl.getLong(r));
        java.lang.reflect.Field clock = DnsResolver.class.getDeclaredField("clock");
        clock.setAccessible(true);
        long before = System.currentTimeMillis();
        long read = ((java.util.function.LongSupplier) clock.get(r)).getAsLong();
        long after = System.currentTimeMillis();
        assertTrue(read >= before && read <= after, "default clock is the wall clock");
        assertNull(r.resolve("x.com", 1000));
        assertNull(r.resolve("x.com", 1000));
        assertEquals(1, records.count("x.com"));
    }

    @Test
    public void aMissForOneNameDoesNotAffectAnother() {
        DnsResolver r = make(30000);
        assertNull(r.resolve("x.com", 1000));
        assertEquals("2.2.2.2", r.resolve("b.com", 1000));
    }

    @Test
    public void aPositiveAnswerClearsTheMiss() {
        DnsResolver r = make(30000);
        assertNull(r.resolve("late.com", 1000));
        records.put("late.com", Arrays.asList("8.8.8.8"));
        now[0] += 30000;
        assertEquals("8.8.8.8", r.resolve("late.com", 5000));
        records.remove("late.com");
        now[0] += 5000;
        assertNull(r.resolve("late.com", 1000));
        records.put("late.com", Arrays.asList("8.8.4.4"));
        assertNull(r.resolve("late.com", 1000));
    }

    @Test
    public void aCachedAnswerWinsOverAMissEntry() {
        DnsResolver r = make(30000);
        assertEquals("2.2.2.2", r.resolve("b.com", 100000));
        records.remove("b.com");
        assertEquals("2.2.2.2", r.resolve("b.com", 1000));
    }

    @Test
    public void anUnhealthyAddressIsSkippedInRotation() {
        DnsResolver r = make3();
        r.markUnhealthy("a.com", "1.1.1.2");
        List<String> seen = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            seen.add(r.resolve("a.com", 1000));
            now[0] += 1000;
        }
        assertEquals(Arrays.asList("1.1.1.1", "1.1.1.3", "1.1.1.1", "1.1.1.3"), seen);
    }

    DnsResolver make3() {
        records.put("a.com", Arrays.asList("1.1.1.1", "1.1.1.2", "1.1.1.3"));
        return new DnsResolver(records, 30000, () -> now[0]);
    }

    @Test
    public void markingTheCachedAddressUnhealthyDropsTheCache() {
        DnsResolver r = make3();
        assertEquals("1.1.1.1", r.resolve("a.com", 100000));
        r.markUnhealthy("a.com", "1.1.1.1");
        assertEquals("1.1.1.3", r.resolve("a.com", 100000));
    }

    @Test
    public void markingAnotherAddressKeepsTheCachedAnswer() {
        DnsResolver r = make3();
        assertEquals("1.1.1.1", r.resolve("a.com", 100000));
        r.markUnhealthy("a.com", "1.1.1.3");
        assertEquals("1.1.1.1", r.resolve("a.com", 100000));
        assertEquals(1, records.count("a.com"));
    }

    @Test
    public void allAddressesUnhealthyGivesNullAndIsNotCached() {
        DnsResolver r = make3();
        for (String ip : records.get("a.com")) {
            r.markUnhealthy("a.com", ip);
        }
        assertNull(r.resolve("a.com", 1000));
        r.markHealthy("a.com", "1.1.1.2");
        assertEquals("1.1.1.2", r.resolve("a.com", 1000));
    }

    @Test
    public void markHealthyPutsTheAddressBack() {
        DnsResolver r = make3();
        r.markUnhealthy("a.com", "1.1.1.1");
        r.markUnhealthy("a.com", "1.1.1.2");
        assertEquals("1.1.1.3", r.resolve("a.com", 1000));
        r.markHealthy("a.com", "1.1.1.1");
        List<String> seen = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            now[0] += 1000;
            seen.add(r.resolve("a.com", 1000));
        }
        assertEquals(Arrays.asList("1.1.1.3", "1.1.1.1", "1.1.1.3"), seen);
    }

    @Test
    public void healthIsTrackedPerDomain() {
        DnsResolver r = make3();
        records.put("b.com", Arrays.asList("2.2.2.2"));
        r.markUnhealthy("a.com", "1.1.1.1");
        assertEquals("2.2.2.2", r.resolve("b.com", 1000));
        r.markUnhealthy("b.com", "1.1.1.1");
        now[0] += 1000;
        assertEquals("2.2.2.2", r.resolve("b.com", 1000));
    }

    @Test
    public void markingHealthyAnAddressNeverMarkedIsANoOp() {
        DnsResolver r = make3();
        r.markHealthy("a.com", "1.1.1.1");
        r.markHealthy("nope.com", "9.9.9.9");
        assertEquals("1.1.1.1", r.resolve("a.com", 1000));
    }

    @Test
    public void anUnhealthyUnknownNameIsStillACachedMiss() {
        DnsResolver r = make(30000);
        r.markUnhealthy("x.com", "1.1.1.1");
        assertNull(r.resolve("x.com", 1000));
        assertNull(r.resolve("x.com", 1000));
        assertEquals(1, records.count("x.com"));
    }
}
