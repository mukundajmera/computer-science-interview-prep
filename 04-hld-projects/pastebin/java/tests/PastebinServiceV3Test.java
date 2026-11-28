import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

public class PastebinServiceV3Test {

    private static String paddedLink(long pasteId) {
        String link = Base62EncoderV3.encode(
                Base62EncoderV3.permuteId(pasteId, Base62EncoderV3.DEFAULT_FEISTEL_KEY));
        while (link.length() < 7) {
            link = "0" + link;
        }
        return link;
    }

    // ------------------------------------------------------------------
    // v2 parity tests: same scenarios as PastebinServiceV2Test (which
    // includes the v1 scenarios), run against v3.
    // ------------------------------------------------------------------

    @Test
    public void testBase62DeterministicEncoding() {
        assertEquals("0", Base62EncoderV3.encode(0));
        assertEquals("1", Base62EncoderV3.encode(1));
        assertEquals("a", Base62EncoderV3.encode(10));
        assertEquals("A", Base62EncoderV3.encode(36));
        assertEquals("Z", Base62EncoderV3.encode(61));
        assertEquals("10", Base62EncoderV3.encode(62));

        long[] testNums = {0, 1, 62, 1000, 1000000000L};
        for (long num : testNums) {
            assertEquals(num, Base62EncoderV3.decode(Base62EncoderV3.encode(num)));
        }
    }

    @Test
    public void testCreateAndRetrievePasteSuccess() {
        PastebinServiceV3 service = new PastebinServiceV3(10, 1.0);
        String content = "Hello, Java Pastebin!";
        String ip = "127.0.0.1";

        String shortLink = service.createPaste(content, ip);
        assertNotNull(shortLink);
        assertTrue(shortLink.length() >= 7);

        String retrieved = service.getPaste(shortLink);
        assertEquals(content, retrieved);
    }

    @Test
    public void testExpiredPasteReturns404() throws InterruptedException {
        PastebinServiceV3 service = new PastebinServiceV3(10, 1.0);
        String content = "Ephemeral content";
        String ip = "127.0.0.2";

        String shortLink = service.createPaste(content, ip, 1L);
        assertNotNull(shortLink);

        // Immediately accessible
        assertEquals(content, service.getPaste(shortLink));

        // Wait for expiration
        Thread.sleep(1100);

        // Passive expiration on read
        assertNull(service.getPaste(shortLink));
    }

    @Test
    public void testRateLimitingThrottlesSpam() {
        // Capacity 2, fill rate 0.5 tokens/sec
        PastebinServiceV3 strictService = new PastebinServiceV3(2, 0.5);
        String ip = "127.0.0.3";

        String link1 = strictService.createPaste("1", ip);
        String link2 = strictService.createPaste("2", ip);
        String link3 = strictService.createPaste("3", ip);

        assertNotNull(link1);
        assertNotNull(link2);
        assertNull(link3); // Should be rate limited
    }

    @Test
    public void testTtlCleanerDeletesExpiredEntries() throws InterruptedException {
        PastebinServiceV3 service = new PastebinServiceV3(10, 1.0);
        String ip = "127.0.0.4";

        String link1 = service.createPaste("Persist", ip);
        String link2 = service.createPaste("Die1", ip, 1L);
        String link3 = service.createPaste("Die2", ip, 1L);

        assertNotNull(link1);
        assertNotNull(link2);
        assertNotNull(link3);

        // Before expiration
        assertEquals(0, service.sweepExpiredPastes());

        Thread.sleep(1100);

        // Sweeper should clean up expired pastes
        assertEquals(2, service.sweepExpiredPastes());

        // Links should be gone
        assertNull(service.getPaste(link2));
        assertNull(service.getPaste(link3));
        // Persistent link remains
        assertEquals("Persist", service.getPaste(link1));
    }

    @Test
    public void testBurnAfterReadingSingleRead() {
        PastebinServiceV3 service = new PastebinServiceV3(10, 1.0);
        String link = service.createPaste("secret", "127.0.0.10", null, true);
        assertNotNull(link);

        assertEquals("secret", service.getPaste(link), "first reader receives the content");
        assertNull(service.getPaste(link), "paste is gone after one read");
    }

    @Test
    public void testBurnAfterReadingConcurrentSingleWinner() throws InterruptedException {
        PastebinServiceV3 service = new PastebinServiceV3(10, 1.0);
        String link = service.createPaste("one-time", "127.0.0.11", null, true);

        int readers = 8;
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(readers);
        List<String> results = new ArrayList<>();
        for (int i = 0; i < readers; i++) {
            new Thread(() -> {
                try {
                    start.await();
                    synchronized (results) {
                        results.add(service.getPaste(link));
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            }).start();
        }
        start.countDown();
        assertTrue(done.await(5, TimeUnit.SECONDS));

        int winners = 0;
        int losers = 0;
        for (String r : results) {
            if ("one-time".equals(r)) {
                winners++;
            } else if (r == null) {
                losers++;
            }
        }
        assertEquals(1, winners, "exactly one concurrent reader wins");
        assertEquals(readers - 1, losers);
    }

    @Test
    public void testBurnAfterReadingNeverCached() {
        PastebinServiceV3 service = new PastebinServiceV3(10, 1.0);
        String link = service.createPaste("no-cache", "127.0.0.12", null, true);
        service.getPaste(link);

        assertFalse(service.readCacheContains(link), "burned pastes must not linger in the cache");
    }

    @Test
    public void testReadCacheAbsorbsRepeatReads() {
        PastebinServiceV3 service = new PastebinServiceV3(10, 1.0);
        String link = service.createPaste("viral", "127.0.0.13");

        assertEquals("viral", service.getPaste(link)); // miss, fills cache
        assertEquals("viral", service.getPaste(link)); // hit
        assertEquals("viral", service.getPaste(link)); // hit

        assertEquals(1, service.getReadCacheMisses());
        assertEquals(2, service.getReadCacheHits());
    }

    @Test
    public void testReadCacheEntriesExpire() throws InterruptedException {
        PastebinServiceV3 service = new PastebinServiceV3(10, 1.0, new KeyBlockAllocatorV2(), 128, 100L,
                PastebinServiceV3.DEFAULT_MAX_PASTE_BYTES, Base62EncoderV3.DEFAULT_FEISTEL_KEY);
        String link = service.createPaste("brief", "127.0.0.14");

        service.getPaste(link); // miss
        Thread.sleep(150);
        service.getPaste(link); // stale cache entry -> miss again

        assertEquals(2, service.getReadCacheMisses());
        assertEquals(0, service.getReadCacheHits());
    }

    @Test
    public void testSweepPurgesReadCache() throws InterruptedException {
        PastebinServiceV3 service = new PastebinServiceV3(10, 1.0);
        String link = service.createPaste("cached-die", "127.0.0.15", 1L);
        service.getPaste(link); // fills cache
        assertTrue(service.readCacheContains(link));

        Thread.sleep(1100);
        assertEquals(1, service.sweepExpiredPastes());
        assertFalse(service.readCacheContains(link), "swept pastes leave no cache residue");
    }

    @Test
    public void testKeyBlockAllocatorHandsOutUniqueIds() {
        KeyBlockAllocatorV2 allocator = new KeyBlockAllocatorV2(1000, 4, null);
        Set<Long> ids = new HashSet<>();
        for (int i = 0; i < 9; i++) {
            ids.add(allocator.nextId());
        }

        assertEquals(9, ids.size(), "every id is unique across blocks");
        assertEquals(3, allocator.getBlocksAllocated(), "4+4+1 ids span three blocks");
        for (long id : ids) {
            assertTrue(id >= 1000);
        }
    }

    @Test
    public void testKeyBlockAllocatorExhaustionIsLoud() {
        KeyBlockAllocatorV2 allocator = new KeyBlockAllocatorV2(5000, 2, 1);
        PastebinServiceV3 service = new PastebinServiceV3(10, 1.0, allocator, 128, 5000L,
                PastebinServiceV3.DEFAULT_MAX_PASTE_BYTES, Base62EncoderV3.DEFAULT_FEISTEL_KEY);

        String link1 = service.createPaste("a", "127.0.0.16");
        String link2 = service.createPaste("b", "127.0.0.16");
        assertNotNull(link1);
        assertNotNull(link2);
        assertNotEquals(link1, link2);

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> service.createPaste("c", "127.0.0.16"));
        assertTrue(thrown.getMessage().contains("KeyPoolExhausted"),
                "exhausted key pool must raise, never silently collide");
    }

    // ------------------------------------------------------------------
    // v3-only tests: one or more per improvement.
    // ------------------------------------------------------------------

    // Improvement #1: unpredictable short links (PITFALLS.md #5).

    @Test
    public void testFeistelPermutationRoundtrip() {
        long[] ids = {0, 1, 2, 62, 1000, 1000000000L, 2147483647L, 4294967295L};
        for (long id : ids) {
            assertEquals(id, Base62EncoderV3.unpermuteId(
                    Base62EncoderV3.permuteId(id, Base62EncoderV3.DEFAULT_FEISTEL_KEY),
                    Base62EncoderV3.DEFAULT_FEISTEL_KEY));
        }
        // A different key re-shuffles the space.
        assertNotEquals(
                Base62EncoderV3.permuteId(1000000000L, 0xDEADBEEFL),
                Base62EncoderV3.permuteId(1000000000L, Base62EncoderV3.DEFAULT_FEISTEL_KEY));
    }

    @Test
    public void testGeneratedLinksUniqueOverSequence() {
        PastebinServiceV3 service = new PastebinServiceV3(1000, 1000.0);
        Set<String> links = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            String link = service.createPaste("paste " + i, "127.0.0.20");
            assertNotNull(link);
            links.add(link);
        }
        assertEquals(200, links.size(), "obfuscation preserves KGS uniqueness");
    }

    @Test
    public void testConsecutiveIdsProduceUnrelatedLinks() {
        List<String> links = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            links.add(paddedLink(1000000000L + i));
        }
        assertEquals(100, new HashSet<>(links).size());
        for (int i = 0; i + 1 < links.size(); i++) {
            String a = links.get(i);
            String b = links.get(i + 1);
            int differing = 0;
            for (int j = 0; j < a.length(); j++) {
                if (a.charAt(j) != b.charAt(j)) {
                    differing++;
                }
            }
            assertTrue(differing >= 3, "consecutive ids do not produce adjacent links");
        }
        // And the first one is not the trivially predictable base62 of the raw id.
        String raw = Base62EncoderV2.encode(1000000000L);
        while (raw.length() < 7) {
            raw = "0" + raw;
        }
        assertNotEquals(raw, paddedLink(1000000000L));
    }

    // Improvement #2: paste size cap (PITFALLS.md #4).

    @Test
    public void testOversizedRejectedBeforeTokenOrKeySpent() {
        PastebinServiceV3 service = new PastebinServiceV3(1, 0.001, new KeyBlockAllocatorV2(), 128, 5000L,
                16, Base62EncoderV3.DEFAULT_FEISTEL_KEY);
        assertThrows(IllegalArgumentException.class,
                () -> service.createPaste("xxxxxxxxxxxxxxxxx", "127.0.0.21")); // 17 bytes

        assertEquals(1, service.getRejectedOversized());
        // Neither the single rate-limit token nor the first KGS key was spent.
        assertEquals(paddedLink(1000000000L), service.createPaste("ok", "127.0.0.21"));
    }

    @Test
    public void testSizeCapIsByteExact() {
        PastebinServiceV3 service = new PastebinServiceV3(10, 1.0, new KeyBlockAllocatorV2(), 128, 5000L,
                16, Base62EncoderV3.DEFAULT_FEISTEL_KEY);
        // 16 bytes of multibyte content pass; 18 bytes fail (bytes, not chars).
        StringBuilder sixteen = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            sixteen.append('é');
        }
        assertNotNull(service.createPaste(sixteen.toString(), "127.0.0.22"));
        assertThrows(IllegalArgumentException.class,
                () -> service.createPaste(sixteen.append('é').toString(), "127.0.0.22"));
        assertEquals(1, service.getRejectedOversized());
    }

    // Improvement #3: custom aliases (FOLLOW-UPS.md Variant B).

    @Test
    public void testCustomAliasRoundtrip() {
        PastebinServiceV3 service = new PastebinServiceV3(10, 1.0);
        String link = service.createPaste("aliased content", "127.0.0.23", null, false, "my-paste");
        assertEquals("my-paste", link);
        assertEquals("aliased content", service.getPaste("my-paste"));
    }

    @Test
    public void testDuplicateAliasConflictKeepsOriginal() {
        PastebinServiceV3 service = new PastebinServiceV3(10, 1.0);
        service.createPaste("first", "127.0.0.24", null, false, "taken");
        assertThrows(PastebinServiceV3.AliasConflictException.class,
                () -> service.createPaste("second", "127.0.0.24", null, false, "taken"));
        assertEquals("first", service.getPaste("taken"), "conflict never overwrites");
    }

    @Test
    public void testAliasCollidingWithGeneratedLinkIsSkipped() {
        PastebinServiceV3 service = new PastebinServiceV3(10, 1.0);
        // The alias create consumes id 1000000000 for bookkeeping, so the
        // first generated draw is 1000000001: squat on exactly its link.
        String blocked = paddedLink(1000000001L);
        service.createPaste("squatter", "127.0.0.25", null, false, blocked);
        String generated = service.createPaste("generated", "127.0.0.25");
        assertNotNull(generated);
        assertEquals(paddedLink(1000000002L), generated, "allocator skips links taken by aliases");
        assertEquals("squatter", service.getPaste(blocked));
        assertEquals("generated", service.getPaste(generated));
    }

    @Test
    public void testInvalidAliasRejectedWithoutStoring() {
        PastebinServiceV3 service = new PastebinServiceV3(10, 1.0);
        String sixtyFive = new String(new char[65]).replace('\0', 'x');
        // "abc\n" guards the round-2 review fix: a "$"-anchored match
        // would accept a trailing newline where Java matches() never
        // did; the languages must agree on the alias alphabet.
        String[] badAliases = {"", "a", "has space", sixtyFive, "unicode-é", "abc\n"};
        for (String bad : badAliases) {
            assertThrows(IllegalArgumentException.class,
                    () -> service.createPaste("content", "127.0.0.26", null, false, bad));
        }
        // No token trouble and the very first KGS key is still next:
        // nothing was consumed or stored.
        assertEquals(paddedLink(1000000000L), service.createPaste("content", "127.0.0.26"));
    }

    @Test
    public void testAliasPastesKeepTtlAndBurnSemantics() {
        PastebinServiceV3 service = new PastebinServiceV3(10, 1.0);
        String link = service.createPaste("one-time-alias", "127.0.0.27", null, true, "burn-me");
        assertEquals("burn-me", link);
        assertEquals("one-time-alias", service.getPaste(link));
        assertNull(service.getPaste(link), "burned alias paste is gone after one read");
    }
}
