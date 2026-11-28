import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.regex.Pattern;

/**
 * v3-optimized pastebin service.
 *
 * Improvements over v2-extended (each has dedicated tests):
 *
 * 1. Unpredictable short links (PITFALLS.md #5 sequential/predictable
 *    ids): KGS-allocated ids pass through the keyed 32-bit Feistel
 *    permutation in Base62EncoderV3 before encoding. The permutation is
 *    bijective, so uniqueness still comes from the KeyBlockAllocator
 *    alone - but consecutive ids produce unrelated-looking links and
 *    the service cannot be scraped by incrementing the URL. If a
 *    generated link ever collides with a taken custom alias
 *    (improvement #3), the allocator advances to the next id instead
 *    of failing or overwriting.
 *
 * 2. Paste size cap (PITFALLS.md #4 unbounded paste sizes):
 *    createPaste rejects content larger than maxPasteBytes (default
 *    10 MB, the doc's gateway limit) with IllegalArgumentException
 *    BEFORE a rate-limit token or a key is spent, counted in
 *    rejectedOversized; oversized pastes never reach the stores.
 *
 * 3. Custom aliases (FOLLOW-UPS.md Variant B): createPaste accepts a
 *    customAlias. Aliases are validated (2-64 chars of [0-9A-Za-z_-])
 *    and must be unique across aliases AND generated links - a
 *    collision throws AliasConflictException (409-style) instead of
 *    silently overwriting. Aliases live in the same metadata store, so
 *    the read path, TTL, burn-after-reading and the hot-key cache all
 *    work unchanged.
 *
 * Notes: the Feistel domain is 32-bit, so KGS ids must stay below 2^32
 * (about 3.29 billion pastes past the allocator's 1e9 start); an id
 * past the ceiling raises IllegalArgumentException from permuteId. An
 * AliasConflictException is raised after the request's rate-limit
 * token is consumed - conflicts are client errors, but they still
 * cost the request.
 *
 * Implementation note: v2's fields are private, so this class is
 * standalone rather than a subclass; the v2 logic (burn-after-reading
 * atomic read+delete, hot-key LRU cache with metrics, KGS allocation,
 * TTL sweeper) is re-stated with the three additions interposed, and
 * the sweeper reuses the public TtlCleanerV2.
 */
public class PastebinServiceV3 {

    /** 409-style: the requested custom alias is already taken. */
    public static class AliasConflictException extends IllegalArgumentException {
        public AliasConflictException(String message) {
            super(message);
        }
    }

    public static final long DEFAULT_MAX_PASTE_BYTES = 10L * 1024 * 1024; // PITFALLS.md #4 gateway limit
    private static final Pattern ALIAS_PATTERN = Pattern.compile("^[0-9A-Za-z_-]{2,64}$");
    private static final int MAX_LINK_ALLOCATION_ATTEMPTS = 100;

    private final Map<String, PasteMetadataV2> metadataStore;
    private final Map<String, String> blobStore;
    private final Map<String, TokenBucket> rateLimiters;
    private final ReadWriteLock lock;
    private final KeyBlockAllocatorV2 keyAllocator;
    private final TtlCleanerV2 ttlCleaner;

    private final int capacity;
    private final double fillRate;
    private final long maxPasteBytes;
    private final long feistelKey;
    private long rejectedOversized = 0;

    // v2 improvement #2: hot-key read cache (short-lived LRU) + metrics.
    private final int readCacheMaxEntries;
    private final long readCacheTtlMs;
    private final Map<String, CacheEntry> readCache;
    private long readCacheHits = 0;
    private long readCacheMisses = 0;

    private static class CacheEntry {
        final String content;
        final long cachedAtMs;

        CacheEntry(String content, long cachedAtMs) {
            this.content = content;
            this.cachedAtMs = cachedAtMs;
        }
    }

    public PastebinServiceV3(int capacity, double fillRate) {
        this(capacity, fillRate, new KeyBlockAllocatorV2(), 128, 5000L,
                DEFAULT_MAX_PASTE_BYTES, Base62EncoderV3.DEFAULT_FEISTEL_KEY);
    }

    public PastebinServiceV3(int capacity, double fillRate, KeyBlockAllocatorV2 keyAllocator,
                             int readCacheMaxEntries, long readCacheTtlMs,
                             long maxPasteBytes, long feistelKey) {
        if (maxPasteBytes < 1) {
            throw new IllegalArgumentException("maxPasteBytes must be positive");
        }
        this.metadataStore = new HashMap<>();
        this.blobStore = new HashMap<>();
        this.rateLimiters = new HashMap<>();
        this.lock = new ReentrantReadWriteLock();
        this.keyAllocator = keyAllocator;
        this.ttlCleaner = new TtlCleanerV2(metadataStore, blobStore, lock);
        this.capacity = capacity;
        this.fillRate = fillRate;
        this.readCacheMaxEntries = readCacheMaxEntries;
        this.readCacheTtlMs = readCacheTtlMs;
        this.readCache = new LinkedHashMap<>(16, 0.75f, true);
        this.maxPasteBytes = maxPasteBytes;
        this.feistelKey = feistelKey;
    }

    private TokenBucket getLimiter(String ipAddress) {
        lock.writeLock().lock();
        try {
            return rateLimiters.computeIfAbsent(ipAddress, k -> new TokenBucket(capacity, fillRate));
        } finally {
            lock.writeLock().unlock();
        }
    }

    private static String padToSeven(String shortLink) {
        while (shortLink.length() < 7) {
            shortLink = "0" + shortLink;
        }
        return shortLink;
    }

    public String createPaste(String content, String ipAddress, Long ttlSeconds,
                              boolean burnAfterReading, String customAlias) {
        // Improvement #2: reject oversized BEFORE a token or key is
        // spent (the doc's 413-at-the-gateway behavior).
        if (content.getBytes(StandardCharsets.UTF_8).length > maxPasteBytes) {
            rejectedOversized++;
            throw new IllegalArgumentException("paste exceeds maxPasteBytes (" + maxPasteBytes + ")");
        }
        // Improvement #3: alias format is deterministic, so validate it
        // before spending a token too.
        if (customAlias != null && !ALIAS_PATTERN.matcher(customAlias).matches()) {
            throw new IllegalArgumentException("invalid custom alias: " + customAlias);
        }

        TokenBucket limiter = getLimiter(ipAddress);
        if (!limiter.consume()) {
            return null; // Rate limit exceeded
        }

        lock.writeLock().lock();
        try {
            final long pasteId;
            final String shortLink;
            if (customAlias != null) {
                if (metadataStore.containsKey(customAlias)) {
                    throw new AliasConflictException("custom alias already taken: " + customAlias);
                }
                pasteId = keyAllocator.nextId(); // ids stay KGS-issued for bookkeeping
                shortLink = customAlias;
            } else {
                // Improvement #1: draw the next KGS id, permute and
                // encode it; skip the rare link that collides with a
                // taken alias.
                long candidateId = -1;
                String candidateLink = null;
                for (int attempt = 0; attempt < MAX_LINK_ALLOCATION_ATTEMPTS; attempt++) {
                    candidateId = keyAllocator.nextId(); // throws KeyPoolExhausted when dry
                    candidateLink = padToSeven(Base62EncoderV3.encode(
                            Base62EncoderV3.permuteId(candidateId, feistelKey)));
                    if (!metadataStore.containsKey(candidateLink)) {
                        break;
                    }
                    candidateLink = null;
                }
                if (candidateLink == null) {
                    throw new IllegalStateException("could not allocate a free short link");
                }
                pasteId = candidateId;
                shortLink = candidateLink;
            }

            long nowMs = System.currentTimeMillis();
            Long expiresAtMs = ttlSeconds != null ? nowMs + (ttlSeconds * 1000) : null;
            PasteMetadataV2 metadata = new PasteMetadataV2(pasteId, shortLink, nowMs, expiresAtMs, burnAfterReading);
            metadataStore.put(shortLink, metadata);
            blobStore.put(shortLink, content);
            return shortLink;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public String createPaste(String content, String ipAddress, Long ttlSeconds, boolean burnAfterReading) {
        return createPaste(content, ipAddress, ttlSeconds, burnAfterReading, null);
    }

    public String createPaste(String content, String ipAddress, Long ttlSeconds) {
        return createPaste(content, ipAddress, ttlSeconds, false, null);
    }

    public String createPaste(String content, String ipAddress) {
        return createPaste(content, ipAddress, null, false, null);
    }

    public String getPaste(String shortLink) {
        lock.writeLock().lock();
        try {
            PasteMetadataV2 metadata = metadataStore.get(shortLink);
            if (metadata == null) {
                return null;
            }

            if (metadata.getExpiresAtMs() != null && System.currentTimeMillis() > metadata.getExpiresAtMs()) {
                // Active TTL validation on read
                deletePaste(shortLink);
                return null;
            }

            // v2 improvement #1: burn-after-reading - atomic read +
            // delete so only one reader ever receives the content.
            if (metadata.isBurnAfterReading()) {
                String content = blobStore.get(shortLink);
                deletePaste(shortLink);
                return content;
            }

            // v2 improvement #2: serve viral pastes from the hot-key cache.
            CacheEntry cached = readCache.get(shortLink);
            if (cached != null) {
                if (System.currentTimeMillis() - cached.cachedAtMs <= readCacheTtlMs) {
                    readCacheHits++;
                    return cached.content;
                }
                readCache.remove(shortLink);
            }
            readCacheMisses++;
            String content = blobStore.get(shortLink);
            if (content != null) {
                readCache.put(shortLink, new CacheEntry(content, System.currentTimeMillis()));
                while (readCache.size() > readCacheMaxEntries) {
                    String eldest = readCache.keySet().iterator().next();
                    readCache.remove(eldest);
                }
            }
            return content;
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void deletePaste(String shortLink) {
        metadataStore.remove(shortLink);
        blobStore.remove(shortLink);
        readCache.remove(shortLink);
    }

    public int sweepExpiredPastes() {
        List<String> swept = ttlCleaner.sweep();
        if (!swept.isEmpty()) {
            lock.writeLock().lock();
            try {
                for (String shortLink : swept) {
                    readCache.remove(shortLink);
                }
            } finally {
                lock.writeLock().unlock();
            }
        }
        return swept.size();
    }

    public long getReadCacheHits() {
        return readCacheHits;
    }

    public long getReadCacheMisses() {
        return readCacheMisses;
    }

    /** Improvement #2 metric: oversized pastes rejected before storing. */
    public long getRejectedOversized() {
        return rejectedOversized;
    }

    /** Test hook: whether a link currently sits in the read cache. */
    public boolean readCacheContains(String shortLink) {
        lock.readLock().lock();
        try {
            return readCache.containsKey(shortLink);
        } finally {
            lock.readLock().unlock();
        }
    }

    private static class TokenBucket {
        private final int capacity;
        private final double fillRate;
        private double tokens;
        private long lastFillMs;

        public TokenBucket(int capacity, double fillRate) {
            this.capacity = capacity;
            this.fillRate = fillRate;
            this.tokens = capacity;
            this.lastFillMs = System.currentTimeMillis();
        }

        public synchronized boolean consume() {
            long nowMs = System.currentTimeMillis();
            double elapsedSeconds = (nowMs - lastFillMs) / 1000.0;

            tokens = Math.min(capacity, tokens + elapsedSeconds * fillRate);
            lastFillMs = nowMs;

            if (tokens >= 1.0) {
                tokens -= 1.0;
                return true;
            }
            return false;
        }
    }
}
