package v1_basic;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

public class CacheEntryTest {

    @Test
    void testConstructorSetsFieldsCorrectly() {
        String key = "testKey";
        String value = "testValue";
        long ttlMs = 1000L;
        
        CacheEntry<String, String> entry = new CacheEntry<>(key, value, ttlMs);
        
        Assertions.assertEquals(key, entry.key);
        Assertions.assertEquals(value, entry.value);
        Assertions.assertEquals(1, entry.frequency);
        Assertions.assertTrue(entry.createdAt > 0);
        Assertions.assertEquals(entry.createdAt, entry.lastAccessedAt);
        Assertions.assertTrue(entry.expireAt > 0);
    }

    @Test
    void testIsExpiredReturnsFalseForNoTtl() {
        // When ttlMs is -1, expireAt is -1. isExpired() returns false.
        CacheEntry<String, String> entry = new CacheEntry<>("key", "value", -1);
        Assertions.assertFalse(entry.isExpired(), "Entry with no TTL should not be expired");
    }

    @Test
    void testIsExpiredReturnsFalseForZeroTtl() {
        // When ttlMs is 0, expireAt is -1. isExpired() returns false.
        CacheEntry<String, String> entry = new CacheEntry<>("key", "value", 0);
        Assertions.assertFalse(entry.isExpired(), "Entry with zero TTL should not be expired");
    }
}
