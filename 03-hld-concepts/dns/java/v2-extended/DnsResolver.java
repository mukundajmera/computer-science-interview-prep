package v2extended;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * DNS resolver with a cache, round-robin responses and negative caching.
 *
 * <p>v1 asks the records for an unknown name on every call. v2 remembers a miss for
 * {@code negativeTtlMillis}, so repeated lookups of a missing name stop reaching the records until
 * the miss expires. The clock is a parameter so tests can move time without sleeping.
 */
public class DnsResolver {
    private final Map<String, List<String>> records;
    private final long negativeTtlMillis;
    private final LongSupplier clock;
    private final Map<String, CacheEntry> cache = new HashMap<>();
    private final Map<String, Long> negative = new HashMap<>();
    private final Map<String, Integer> indices = new HashMap<>();

    public DnsResolver(Map<String, List<String>> records) {
        this(records, 30000, System::currentTimeMillis);
    }

    public DnsResolver(Map<String, List<String>> records, long negativeTtlMillis, LongSupplier clock) {
        if (records == null || records.isEmpty()) {
            throw new IllegalArgumentException("records cannot be empty");
        }
        if (negativeTtlMillis < 0) {
            throw new IllegalArgumentException("negative_ttl must be >= 0");
        }
        this.records = records;
        this.negativeTtlMillis = negativeTtlMillis;
        this.clock = clock;
    }

    public String resolve(String domain, long ttlMillis) {
        long now = clock.getAsLong();
        CacheEntry cached = cache.get(domain);
        if (cached != null && cached.expiresAt > now) {
            return cached.ip;
        }

        Long missingUntil = negative.get(domain);
        if (missingUntil != null && missingUntil > now) {
            return null;
        }

        List<String> ips = records.get(domain);
        if (ips == null || ips.isEmpty()) {
            negative.put(domain, now + negativeTtlMillis);
            return null;
        }

        negative.remove(domain);
        int idx = indices.getOrDefault(domain, 0);
        String ip = ips.get(idx % ips.size());
        indices.put(domain, idx + 1);
        cache.put(domain, new CacheEntry(ip, now + ttlMillis));
        return ip;
    }

    private static class CacheEntry {
        final String ip;
        final long expiresAt;

        CacheEntry(String ip, long expiresAt) {
            this.ip = ip;
            this.expiresAt = expiresAt;
        }
    }
}
