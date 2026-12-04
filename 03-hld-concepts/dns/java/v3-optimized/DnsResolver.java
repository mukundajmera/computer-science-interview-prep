package v3optimized;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;

/**
 * DNS resolver with a cache, round-robin responses, negative caching and health-aware failover.
 *
 * <p>v2 remembers a miss for {@code negativeTtlMillis}, so repeated lookups of a missing name stop
 * reaching the records until the miss expires. v3 adds failover: {@link #markUnhealthy} takes an
 * address out of rotation and drops a cached answer that points at it, and {@link #markHealthy}
 * puts it back. When every address of a name is unhealthy the answer is null. The clock is a
 * parameter so tests can move time without sleeping.
 */
public class DnsResolver {
    private final Map<String, List<String>> records;
    private final long negativeTtlMillis;
    private final LongSupplier clock;
    private final Map<String, CacheEntry> cache = new HashMap<>();
    private final Map<String, Long> negative = new HashMap<>();
    private final Map<String, Integer> indices = new HashMap<>();
    private final Map<String, Set<String>> unhealthy = new HashMap<>();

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

    /** Takes one address out of rotation and drops a cached answer that uses it. */
    public void markUnhealthy(String domain, String ip) {
        unhealthy.computeIfAbsent(domain, k -> new HashSet<>()).add(ip);
        CacheEntry cached = cache.get(domain);
        if (cached != null && cached.ip.equals(ip)) {
            cache.remove(domain);
        }
    }

    /** Puts an address back into rotation. */
    public void markHealthy(String domain, String ip) {
        Set<String> down = unhealthy.get(domain);
        if (down != null) {
            down.remove(ip);
        }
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
        Set<String> down = unhealthy.getOrDefault(domain, new HashSet<>());
        List<String> healthy = new ArrayList<>();
        for (String candidate : ips) {
            if (!down.contains(candidate)) {
                healthy.add(candidate);
            }
        }
        if (healthy.isEmpty()) {
            return null;
        }
        int idx = indices.getOrDefault(domain, 0);
        String ip = healthy.get(idx % healthy.size());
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
