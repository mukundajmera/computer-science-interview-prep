import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Tests for the v2-scaled KeyGenerationService and InMemoryKeyRepository
 * (KeyGenerationService.java). Compile against the v2-scaled folder. The existing
 * multi-version UrlShortenerTest.java is left as is.
 */
class KeyGenerationServiceV2Test {

    /** Test-only repository with a fixed list of keys. */
    static class FixedKeyRepository implements KeyRepository {
        final List<String> unused = new ArrayList<>();
        final List<String> used = new ArrayList<>();
        int fetches = 0;

        FixedKeyRepository(String... keys) {
            unused.addAll(Arrays.asList(keys));
        }

        @Override
        public List<String> getUnusedKeys(int count) {
            fetches++;
            List<String> out = new ArrayList<>();
            while (out.size() < count && !unused.isEmpty()) {
                out.add(unused.remove(0));
            }
            return out;
        }

        @Override
        public void markAsUsed(String shortCode) {
            used.add(shortCode);
        }

        @Override
        public void addKeys(List<String> keys) {
            unused.addAll(keys);
        }

        @Override
        public int getUnusedKeyCount() {
            return unused.size();
        }
    }

    @Test
    void testGenerateHandsOutKeysInOrderAndMarksThemUsed() {
        FixedKeyRepository repo = new FixedKeyRepository("k1", "k2");
        KeyGenerationService svc = new KeyGenerationService(repo);

        assertEquals(2, svc.getPoolSize());
        assertEquals("k1", svc.generate());
        assertEquals(1, svc.getPoolSize());
        assertEquals("k2", svc.generate());
        assertEquals(0, svc.getPoolSize());
        assertEquals(Arrays.asList("k1", "k2"), repo.used);
    }

    @Test
    void testGenerateReturnsNullWhenRepositoryIsExhausted() {
        FixedKeyRepository repo = new FixedKeyRepository("only1");
        KeyGenerationService svc = new KeyGenerationService(repo);

        assertEquals("only1", svc.generate());
        // current behavior: no exception, the caller gets null and nothing is marked used
        assertNull(svc.generate());
        assertEquals(Arrays.asList("only1"), repo.used);
        assertEquals(0, svc.getPoolSize());
    }

    @Test
    void testLowPoolTriggersRefillFromRepository() {
        FixedKeyRepository repo = new FixedKeyRepository("a1", "a2");
        KeyGenerationService svc = new KeyGenerationService(repo);
        int fetchesAfterConstruct = repo.fetches;
        assertEquals(1, fetchesAfterConstruct);

        repo.addKeys(Arrays.asList("b1", "b2", "b3"));
        // pool (2) is below the refill threshold, so generate pulls the new keys in first
        assertEquals("a1", svc.generate());
        assertEquals(2, repo.fetches);
        assertEquals(4, svc.getPoolSize());
    }

    @Test
    void testCustomAliasRules() {
        KeyGenerationService svc = new KeyGenerationService(new FixedKeyRepository());
        String twenty = "abcdefghijklmnopqrst";
        assertEquals(20, twenty.length());

        assertFalse(svc.isValidCustomAlias(null));
        assertFalse(svc.isValidCustomAlias(""));
        assertFalse(svc.isValidCustomAlias("ab"));
        assertTrue(svc.isValidCustomAlias("abc"));
        assertTrue(svc.isValidCustomAlias(twenty));
        assertFalse(svc.isValidCustomAlias(twenty + "u"));
        assertTrue(svc.isValidCustomAlias("a_b-c9"));
        assertFalse(svc.isValidCustomAlias("-abc"));
        assertFalse(svc.isValidCustomAlias("abc-"));
        assertFalse(svc.isValidCustomAlias("a b c"));
        assertFalse(svc.isValidCustomAlias("ab!"));
        // current behavior: only a leading or trailing hyphen is rejected, underscores are fine
        assertTrue(svc.isValidCustomAlias("_abc_"));
    }

    @Test
    void testInMemoryKeyRepositoryProducesUniqueBase62SevenCharKeys() {
        InMemoryKeyRepository repo = new InMemoryKeyRepository();
        int before = repo.getUnusedKeyCount();
        assertTrue(before > 9000 && before <= 10000);

        List<String> keys = repo.getUnusedKeys(50);
        assertEquals(50, keys.size());
        assertEquals(before - 50, repo.getUnusedKeyCount());
        Set<String> distinct = new HashSet<>(keys);
        assertEquals(50, distinct.size());
        for (String k : keys) {
            assertEquals(7, k.length());
            assertTrue(k.matches("[a-zA-Z0-9]{7}"));
        }
    }

    @Test
    void testInMemoryKeyRepositoryGeneratesMoreKeysWhenDrained() {
        InMemoryKeyRepository repo = new InMemoryKeyRepository();
        repo.getUnusedKeys(repo.getUnusedKeyCount());

        List<String> more = repo.getUnusedKeys(3);

        assertEquals(3, more.size());
        assertTrue(repo.getUnusedKeyCount() > 0);
    }

    @Test
    void testInMemoryKeyRepositoryAddKeysSkipsUsedKeys() {
        InMemoryKeyRepository repo = new InMemoryKeyRepository();
        repo.getUnusedKeys(repo.getUnusedKeyCount());
        assertEquals(0, repo.getUnusedKeyCount());

        repo.markAsUsed("usedKey");
        repo.addKeys(Arrays.asList("usedKey", "newKey1"));
        assertEquals(1, repo.getUnusedKeyCount());
        assertEquals(Arrays.asList("newKey1"), repo.getUnusedKeys(1));
    }

    @Test
    void testKeyGenerationServiceWithRealRepositoryNeverRepeats() {
        InMemoryKeyRepository repo = new InMemoryKeyRepository();
        KeyGenerationService svc = new KeyGenerationService(repo);
        assertTrue(svc.getPoolSize() >= 1000);

        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            String key = svc.generate();
            assertNotNull(key);
            assertTrue(seen.add(key));
        }
    }

    /** Cheap shape pin for KeyRepository: plain interface with exactly these operations. */
    @Test
    void testKeyRepositoryInterfaceShape() {
        TreeSet<String> names = new TreeSet<>();
        for (Method m : KeyRepository.class.getDeclaredMethods()) {
            names.add(m.getName());
            assertFalse(m.isDefault());
        }
        assertTrue(KeyRepository.class.isInterface());
        assertEquals(0, KeyRepository.class.getTypeParameters().length);
        assertEquals(0, KeyRepository.class.getDeclaredFields().length);
        assertEquals(new TreeSet<>(Arrays.asList("addKeys", "getUnusedKeyCount", "getUnusedKeys", "markAsUsed")), names);
    }
}
