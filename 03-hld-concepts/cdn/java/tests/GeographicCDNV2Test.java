import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tests for CDN v2 Realistic: the GeographicCDN track. The unmarked
 * CdnTest covers routing, shield caching and global purge happy paths;
 * this marker-named suite pins routing fallbacks, case handling,
 * empty-content caching and per-edge purge semantics. Plain main()
 * style to match the unit's existing test framework.
 */
public class GeographicCDNV2Test {

    public static void main(String[] args) throws Exception {
        unknownRegionDefaultsToUsEast();
        regionMatchingIsCaseSensitive();
        emptyContentIsCached();
        expiredEdgeEntryIsServedFromShield();
        purgingOneEdgeKeepsTheShieldCopy();
        fetchResultSourceStrings();
        System.out.println("GeographicCDNV2Test: all tests passed.");
    }

    private static void assertEquals(Object expected, Object actual) {
        if (expected == null && actual == null) return;
        if (expected != null && expected.equals(actual)) return;
        throw new AssertionError("Expected " + expected + " but got " + actual);
    }

    static void unknownRegionDefaultsToUsEast() {
        GeographicCDN cdn = new GeographicCDN(url -> "c", 60000, 30000);
        assertEquals("us-east", cdn.routeToEdge("atlantis").name);
    }

    static void regionMatchingIsCaseSensitive() {
        // java v2 does not lowercase the region (python v2 does; pinned
        // there and logged as a cross-language finding)
        GeographicCDN cdn = new GeographicCDN(url -> "c", 60000, 30000);
        assertEquals("us-east", cdn.routeToEdge("JAPAN").name);
        assertEquals("asia-east", cdn.routeToEdge("japan").name);
    }

    static void emptyContentIsCached() {
        // java v2 guards with content != null, so an empty-string body
        // IS cached (python v2 re-fetches it every time)
        AtomicInteger calls = new AtomicInteger();
        GeographicCDN cdn = new GeographicCDN(url -> { calls.incrementAndGet(); return ""; }, 60000, 30000);
        cdn.fetch("japan", "/empty");
        cdn.fetch("japan", "/empty");
        assertEquals(1, calls.get());
    }

    static void expiredEdgeEntryIsServedFromShield() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        GeographicCDN cdn = new GeographicCDN(url -> { calls.incrementAndGet(); return "video"; }, 60000, 1000);
        GeographicCDN.FetchResult first = cdn.fetch("japan", "/v.mp4");
        assertEquals("origin", first.source);
        Thread.sleep(1200); // edge entry expires; shield (60s) stays fresh
        GeographicCDN.FetchResult second = cdn.fetch("japan", "/v.mp4");
        assertEquals(1, calls.get()); // no new origin call
        assertEquals("shield (cache)", second.source);
    }

    static void purgingOneEdgeKeepsTheShieldCopy() {
        AtomicInteger calls = new AtomicInteger();
        GeographicCDN cdn = new GeographicCDN(url -> { calls.incrementAndGet(); return "video"; }, 60000, 30000);
        cdn.fetch("japan", "/v.mp4");
        cdn.routeToEdge("japan").purge("/v.mp4");
        GeographicCDN.FetchResult second = cdn.fetch("japan", "/v.mp4");
        assertEquals(1, calls.get()); // shield still serves it
        assertEquals("shield (cache)", second.source);
    }

    static void fetchResultSourceStrings() {
        GeographicCDN cdn = new GeographicCDN(url -> "c", 60000, 30000);
        GeographicCDN.FetchResult cold = cdn.fetch("japan", "/a");
        assertEquals("origin", cold.source);
        assertEquals("asia-east", cold.servedBy);
        GeographicCDN.FetchResult warm = cdn.fetch("japan", "/a");
        assertEquals("asia-east (cache)", warm.source);
        GeographicCDN.FetchResult otherEdge = cdn.fetch("germany", "/a");
        assertEquals("shield (cache)", otherEdge.source);
    }
}
