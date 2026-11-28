package v3_optimized;

/**
 * v3-optimized S3 storage service.
 *
 * Builds on v2-extended (chunks-before-metadata, integrity + scrubber,
 * multipart TTL) with the three optimizations the project docs name:
 *
 * 1. Hot-partition key salting (FOLLOW-UPS #1): object metadata lives in a
 *    PartitionedMetadataStore. Every logical key is salted with a short md5
 *    prefix and routed to one of N partitions by the md5 digest, so
 *    sequential keys (logs/2023-10-24/0001, 0002, ...) spread across
 *    partitions instead of hot-spotting one. Per-partition write counters
 *    make the distribution observable via partitionWriteCounts().
 * 2. Cross-region replication (FOLLOW-UPS #4): every committed object write
 *    or whole-object delete appends a ReplicationEvent to the service's
 *    replication log (the message-queue stand-in). A ReplicationWorker drains
 *    the log and applies each event to a replica service asynchronously. A
 *    failed event is retried on the next drain (requeued at the back, so a
 *    bad event never blocks healthy ones) and dead-lettered after
 *    maxAttempts, with a dead-letter list and counter on the worker. The
 *    replica service is created with emitReplicationEvents=false so
 *    replication does not cascade. Scope: writes and whole-object delete
 *    markers replicate; VERSIONED deletes (deleteObject with a versionId)
 *    do not, because the replica assigns its own version ids. The worker is
 *    a single-consumer contract: one worker per source log; producers may
 *    append from any thread (the log is lock-guarded).
 * 3. Erasure-coded chunk store (PITFALLS #3): ErasureCodedChunkStore groups
 *    every k=4 data chunks into a parity group and stores m=2 pairwise-XOR
 *    parity chunks (one per pair), 1.5x storage overhead instead of the
 *    replica scheme's 2x. Any single lost or corrupted chunk per pair is
 *    reconstructed from its pair-mate and parity, both on GET (self-heal)
 *    and in scrub(). Documented limitation: losing BOTH chunks of the same
 *    pair is unrecoverable (the parity covers exactly one loss per pair).
 *    Freed chunks are tombstoned: they are never reconstructed by GET or
 *    scrub, and their pair's parity is rewritten from the surviving member
 *    so deleted bytes are unrecoverable (retention-safe delete).
 */

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class S3StorageService {

    public static final int DEFAULT_CHUNK_SIZE = 16; // bytes; small so tests exercise multi-chunk objects
    public static final int DEFAULT_METADATA_PARTITIONS = 8;

    public static class ChunkIntegrityError extends RuntimeException {
        public ChunkIntegrityError(String message) { super(message); }
    }

    public static class InjectedWriteError extends RuntimeException {
        public InjectedWriteError(String message) { super(message); }
    }

    static class ChunkRecord {
        final String chunkId;
        byte[] data;
        final byte[] replica; // null in the erasure-coded store
        final String checksum;

        ChunkRecord(String chunkId, byte[] data) {
            this(chunkId, data, true);
        }

        ChunkRecord(String chunkId, byte[] data, boolean keepReplica) {
            this.chunkId = chunkId;
            this.data = data;
            this.replica = keepReplica ? Arrays.copyOf(data, data.length) : null;
            this.checksum = md5Hex(data);
        }

        boolean primaryOk() {
            return md5Hex(data).equals(checksum);
        }
    }

    /** Simulated blob-node store: primary copy plus one replica per chunk,
     * with a write-failure injection hook and a corruption hook for scrub
     * tests. */
    public static class ChunkStore {
        public final Map<String, ChunkRecord> chunks = new HashMap<>();
        private int failNextWrites = 0;
        private int skipWrites = 0;

        /** Arm `count` simulated write failures, applied after `skip`
         * successful writes (so a failure can strike mid-stream). */
        public void injectWriteFailures(int count, int skip) {
            this.failNextWrites = count;
            this.skipWrites = skip;
        }

        public String put(byte[] data) {
            if (skipWrites > 0) {
                skipWrites--;
            } else if (failNextWrites > 0) {
                failNextWrites--;
                throw new InjectedWriteError("simulated blob-node write failure");
            }
            String chunkId = UUID.randomUUID().toString();
            chunks.put(chunkId, new ChunkRecord(chunkId, data));
            return chunkId;
        }

        public byte[] get(String chunkId) {
            ChunkRecord record = chunks.get(chunkId);
            if (record == null) {
                throw new IllegalArgumentException("Chunk not found: " + chunkId);
            }
            if (!record.primaryOk()) {
                throw new ChunkIntegrityError("checksum mismatch on chunk " + chunkId);
            }
            return record.data;
        }

        /** Test hook: flip one byte of the primary copy (bitrot). */
        public void corrupt(String chunkId) {
            ChunkRecord record = chunks.get(chunkId);
            byte[] flipped = Arrays.copyOf(record.data, record.data.length);
            flipped[0] ^= (byte) 0xFF;
            record.data = flipped;
        }

        /** Detect corrupted primaries and repair them from the replica.
         * Returns the number of chunks repaired. */
        public int scrub() {
            int repaired = 0;
            for (ChunkRecord record : chunks.values()) {
                if (!record.primaryOk()) {
                    record.data = Arrays.copyOf(record.replica, record.replica.length);
                    repaired++;
                }
            }
            return repaired;
        }

        public int free(List<String> chunkIds) {
            int freed = 0;
            for (String chunkId : chunkIds) {
                ChunkRecord record = chunks.remove(chunkId);
                if (record != null) {
                    freed += record.data.length;
                }
            }
            return freed;
        }
    }

    /** Erasure-coded chunk store (v3 item 3): k=4 data chunks per parity
     * group plus m=2 pairwise-XOR parity chunks (P0 covers data chunks
     * 0-1, P1 covers chunks 2-3). Storage overhead is (k+m)/k = 1.5x for
     * full groups versus the replica scheme's 2x, and per-chunk replicas
     * are NOT kept (ChunkRecord.replica is null).
     *
     * A pair's parity is (re)written eagerly as each chunk arrives: a
     * lone first member gets a full copy as its parity, replaced by the
     * real XOR when its pair-mate lands, so every chunk is always
     * covered. A permanently unpaired trailing chunk therefore costs 2x.
     *
     * Any single lost or corrupted chunk is rebuilt from its pair-mate
     * and the pair's parity, on GET (self-heal) and in scrub().
     * Limitation: losing BOTH chunks of the same pair is unrecoverable. */
    public static class ErasureCodedChunkStore extends ChunkStore {
        private final int groupSize;
        // group index -> ordered data chunk ids
        private final Map<Integer, List<String>> groupMembers = new HashMap<>();
        // data chunk id -> group index
        private final Map<String, Integer> groupOf = new HashMap<>();
        // "group:pair" -> parity chunk id
        private final Map<String, String> parityIds = new HashMap<>();
        // parity chunk id -> [group, pair, lenOfFirst, lenOfSecond]
        private final Map<String, int[]> parityInfo = new HashMap<>();
        private int dataWriteIndex = 0;
        // Freed (deleted) chunk ids: never reconstructed, and their
        // pair's parity is rewritten from the survivor so the deleted
        // bytes are unrecoverable (retention-safe delete).
        private final Set<String> freed = new HashSet<>();
        public int scrubUnrecoverable = 0;

        public ErasureCodedChunkStore() {
            this(4);
        }

        public ErasureCodedChunkStore(int groupSize) {
            if (groupSize < 2 || groupSize % 2 != 0) {
                throw new IllegalArgumentException("groupSize must be an even number >= 2");
            }
            this.groupSize = groupSize;
        }

        @Override
        public String put(byte[] data) {
            String chunkId = super.put(data);
            // Erasure coding replaces the per-chunk replica with parity.
            chunks.put(chunkId, new ChunkRecord(chunkId, chunks.get(chunkId).data, false));

            int index = dataWriteIndex++;
            int group = index / groupSize;
            int position = index % groupSize;
            groupOf.put(chunkId, group);
            List<String> members = groupMembers.computeIfAbsent(group, g -> new ArrayList<>());
            members.add(chunkId);

            int pair = position / 2;
            List<String> pairMembers = members.subList(pair * 2, Math.min(pair * 2 + 2, members.size()));
            String oldParityId = parityIds.remove(group + ":" + pair);
            if (oldParityId != null) {
                chunks.remove(oldParityId);
                parityInfo.remove(oldParityId);
            }
            writePairParity(group, pair, pairMembers);
            return chunkId;
        }

        private void writePairParity(int group, int pair, List<String> pairMembers) {
            byte[] first = chunks.get(pairMembers.get(0)).data;
            byte[] second = pairMembers.size() == 2 ? chunks.get(pairMembers.get(1)).data : new byte[0];
            String parityId = UUID.randomUUID().toString();
            chunks.put(parityId, new ChunkRecord(parityId, xorPadded(first, second), false));
            parityIds.put(group + ":" + pair, parityId);
            parityInfo.put(parityId, new int[]{group, pair, first.length, second.length});
        }

        @Override
        public byte[] get(String chunkId) {
            if (freed.contains(chunkId)) {
                throw new IllegalArgumentException("Chunk not found: " + chunkId);
            }
            ChunkRecord record = chunks.get(chunkId);
            if (record != null && record.primaryOk()) {
                return record.data;
            }
            if (!groupOf.containsKey(chunkId)) {
                if (record == null) {
                    throw new IllegalArgumentException("Chunk not found: " + chunkId);
                }
                throw new ChunkIntegrityError("checksum mismatch on chunk " + chunkId);
            }
            return reconstruct(chunkId);
        }

        private byte[] reconstruct(String chunkId) {
            int group = groupOf.get(chunkId);
            List<String> members = groupMembers.get(group);
            int position = members.indexOf(chunkId);
            int pair = position / 2;
            List<String> pairMembers = members.subList(pair * 2, Math.min(pair * 2 + 2, members.size()));
            String parityId = parityIds.get(group + ":" + pair);
            ChunkRecord parity = parityId != null ? chunks.get(parityId) : null;

            if (parity == null || !parity.primaryOk()) {
                throw new ChunkIntegrityError(
                    "unrecoverable: chunk " + chunkId
                        + " lost together with its parity (documented 2-loss limitation)");
            }

            int[] info = parityInfo.get(parityId);
            byte[] data;
            if (pairMembers.size() == 1) {
                // Trailing singleton: the parity IS a copy of the chunk.
                data = Arrays.copyOf(parity.data, info[2]);
            } else {
                String siblingId = position % 2 == 0 ? pairMembers.get(1) : pairMembers.get(0);
                ChunkRecord sibling = siblingId.equals(chunkId) ? null : chunks.get(siblingId);
                int siblingSlotLen = position % 2 == 0 ? info[3] : info[2];
                int targetLen = position % 2 == 0 ? info[2] : info[3];
                if (sibling != null && sibling.primaryOk()) {
                    data = Arrays.copyOf(xorPadded(sibling.data, parity.data), targetLen);
                } else if (siblingSlotLen == 0) {
                    // The sibling was FREED: its slot contributes nothing
                    // and the parity was rewritten as a straight copy of
                    // the survivor, so the surviving chunk still
                    // reconstructs.
                    data = Arrays.copyOf(parity.data, targetLen);
                } else {
                    throw new ChunkIntegrityError(
                        "unrecoverable: chunk " + chunkId
                            + " lost together with its parity pair-mate (documented 2-loss limitation)");
                }
            }

            chunks.put(chunkId, new ChunkRecord(chunkId, data, false));
            return data;
        }

        /** Test hook: total loss of a chunk (node gone, not just bitrot). */
        public void lose(String chunkId) {
            chunks.remove(chunkId);
        }

        /** Repair every corrupted or lost data chunk via parity. Returns
         * repairs made; unrecoverable chunks (both of a pair lost) are
         * counted on scrubUnrecoverable and left alone. */
        @Override
        public int scrub() {
            int repaired = 0;
            scrubUnrecoverable = 0;
            for (String chunkId : new ArrayList<>(groupOf.keySet())) {
                ChunkRecord record = chunks.get(chunkId);
                if (record != null && record.primaryOk()) {
                    continue;
                }
                try {
                    reconstruct(chunkId);
                    repaired++;
                } catch (ChunkIntegrityError e) {
                    scrubUnrecoverable++;
                }
            }
            // Regenerate parities whose source data is healthy (surviving
            // members only, never freed bytes).
            for (Map.Entry<String, String> entry : new HashMap<>(parityIds).entrySet()) {
                ChunkRecord parity = chunks.get(entry.getValue());
                if (parity != null && parity.primaryOk()) {
                    continue;
                }
                int[] info = parityInfo.get(entry.getValue());
                int group = info[0];
                int pair = info[1];
                List<String> members = groupMembers.get(group);
                List<String> pairMembers = members.subList(pair * 2, Math.min(pair * 2 + 2, members.size()));
                List<String> alive = new ArrayList<>();
                for (String m : pairMembers) {
                    ChunkRecord r = chunks.get(m);
                    if (!freed.contains(m) && r != null && r.primaryOk()) {
                        alive.add(m);
                    }
                }
                if (alive.size() == pairMembers.size() && !alive.isEmpty()) {
                    chunks.remove(entry.getValue());
                    parityInfo.remove(entry.getValue());
                    writePairParity(group, pair, pairMembers);
                } else if (alive.size() == 1) {
                    chunks.remove(entry.getValue());
                    parityInfo.remove(entry.getValue());
                    rewriteSingletonParity(group, pair, pairMembers, alive.get(0));
                }
            }
            return repaired;
        }

        /** Parity for a pair reduced to one member: a straight copy of
         * the survivor, with the freed slot's length zeroed. */
        private void rewriteSingletonParity(int group, int pair, List<String> pairMembers, String survivorId) {
            byte[] survivor = chunks.get(survivorId).data;
            String parityId = UUID.randomUUID().toString();
            chunks.put(parityId, new ChunkRecord(parityId, Arrays.copyOf(survivor, survivor.length), false));
            parityIds.put(group + ":" + pair, parityId);
            boolean survivorFirst = pairMembers.indexOf(survivorId) % 2 == 0;
            parityInfo.put(parityId, new int[]{
                group, pair,
                survivorFirst ? survivor.length : 0,
                survivorFirst ? 0 : survivor.length});
        }

        @Override
        public int free(List<String> chunkIds) {
            int freedBytes = 0;
            Set<String> affectedPairs = new HashSet<>();
            for (String chunkId : chunkIds) {
                ChunkRecord record = chunks.remove(chunkId);
                if (record != null) {
                    freedBytes += record.data.length;
                }
                Integer group = groupOf.remove(chunkId);
                if (group != null) {
                    // Tombstone: scrub/get must never resurrect a freed chunk.
                    freed.add(chunkId);
                    List<String> members = groupMembers.get(group);
                    affectedPairs.add(group + ":" + (members.indexOf(chunkId) / 2));
                }
            }

            // Rewrite each affected pair's parity from its surviving
            // member only, so the freed bytes no longer feed any parity
            // (retention); drop the parity entirely when no member
            // survives.
            for (String groupPair : affectedPairs) {
                int group = Integer.parseInt(groupPair.substring(0, groupPair.indexOf(':')));
                int pair = Integer.parseInt(groupPair.substring(groupPair.indexOf(':') + 1));
                List<String> members = groupMembers.get(group);
                List<String> pairMembers = members.subList(pair * 2, Math.min(pair * 2 + 2, members.size()));
                List<String> alive = new ArrayList<>();
                for (String m : pairMembers) {
                    if (!freed.contains(m) && chunks.containsKey(m)) {
                        alive.add(m);
                    }
                }
                String parityId = parityIds.remove(groupPair);
                if (parityId != null) {
                    ChunkRecord record = chunks.remove(parityId);
                    parityInfo.remove(parityId);
                    if (record != null) {
                        freedBytes += record.data.length;
                    }
                }
                if (alive.size() == 1) {
                    rewriteSingletonParity(group, pair, pairMembers, alive.get(0));
                }
            }

            // A group whose members are all freed drops its bookkeeping.
            groupMembers.entrySet().removeIf(entry -> freed.containsAll(entry.getValue()));
            return freedBytes;
        }

        /** Total stored bytes (data + parity) over data bytes: 1.5 for a
         * full group, versus 2.0 for the replica scheme. */
        public double storageOverhead() {
            int dataBytes = 0;
            for (String chunkId : groupOf.keySet()) {
                ChunkRecord record = chunks.get(chunkId);
                if (record != null) {
                    dataBytes += record.data.length;
                }
            }
            int totalBytes = 0;
            for (ChunkRecord record : chunks.values()) {
                totalBytes += record.data.length;
            }
            return dataBytes == 0 ? 0.0 : (double) totalBytes / dataBytes;
        }
    }

    static byte[] xorPadded(byte[] a, byte[] b) {
        int length = Math.max(a.length, b.length);
        byte[] out = new byte[length];
        for (int i = 0; i < length; i++) {
            byte x = i < a.length ? a[i] : 0;
            byte y = i < b.length ? b[i] : 0;
            out[i] = (byte) (x ^ y);
        }
        return out;
    }

    /** Partitioned metadata store (v3 item 1): salts keys and routes them
     * to one of N partitions by md5 digest while presenting the exact
     * Map interface the service's Bucket.objects expects (logical key ->
     * list of versions). Extends AbstractMap (not LinkedHashMap) so every
     * Map view - size, keySet, entrySet, iteration - reflects the
     * partitioned state rather than an always-empty outer map.
     * Per-partition write counters count metadata writes (each put), the
     * signal FOLLOW-UPS #1 asks about. */
    public static class PartitionedMetadataStore extends AbstractMap<String, List<ObjectMetadata>> {
        private final int numPartitions;
        private final List<Map<String, List<ObjectMetadata>>> partitions = new ArrayList<>();
        private final int[] writeCounts;

        public PartitionedMetadataStore(int numPartitions) {
            if (numPartitions < 1) {
                throw new IllegalArgumentException("numPartitions must be positive");
            }
            this.numPartitions = numPartitions;
            for (int i = 0; i < numPartitions; i++) {
                partitions.add(new HashMap<>());
            }
            this.writeCounts = new int[numPartitions];
        }

        private int partition(String key) {
            // First 4 bytes of the md5 digest as an unsigned big-endian
            // int, mod N; identical to the Python implementation's routing.
            long digest = ByteBuffer.wrap(md5(key.getBytes(StandardCharsets.UTF_8))).getInt() & 0xffffffffL;
            return (int) (digest % numPartitions);
        }

        private String salted(String key) {
            // 6-hex-char salt prefix + "-" + the logical key.
            return md5Hex(key.getBytes(StandardCharsets.UTF_8)).substring(0, 6) + "-" + key;
        }

        @Override
        public List<ObjectMetadata> get(Object key) {
            String k = (String) key;
            return partitions.get(partition(k)).get(salted(k));
        }

        @Override
        public boolean containsKey(Object key) {
            String k = (String) key;
            return partitions.get(partition(k)).containsKey(salted(k));
        }

        @Override
        public List<ObjectMetadata> put(String key, List<ObjectMetadata> value) {
            int p = partition(key);
            writeCounts[p]++;
            return partitions.get(p).put(salted(key), value);
        }

        @Override
        public List<ObjectMetadata> remove(Object key) {
            String k = (String) key;
            return partitions.get(partition(k)).remove(salted(k));
        }

        // Map's default computeIfAbsent routes through this class's get
        // and put, so metadata writes stay counted.

        @Override
        public Set<Entry<String, List<ObjectMetadata>>> entrySet() {
            Set<Entry<String, List<ObjectMetadata>>> out = new HashSet<>();
            for (Map<String, List<ObjectMetadata>> partition : partitions) {
                for (Entry<String, List<ObjectMetadata>> e : partition.entrySet()) {
                    out.add(new SimpleImmutableEntry<>(unsalt(e.getKey()), e.getValue()));
                }
            }
            return out;
        }

        @Override
        public int size() {
            int total = 0;
            for (Map<String, List<ObjectMetadata>> partition : partitions) {
                total += partition.size();
            }
            return total;
        }

        private static String unsalt(String saltedKey) {
            return saltedKey.substring(saltedKey.indexOf('-') + 1);
        }

        /** Per-partition metadata write counts. */
        public int[] writeCounts() {
            return Arrays.copyOf(writeCounts, writeCounts.length);
        }

        /** Per-partition live key counts. */
        public int[] keyCounts() {
            int[] out = new int[numPartitions];
            for (int i = 0; i < numPartitions; i++) {
                out[i] = partitions.get(i).size();
            }
            return out;
        }
    }

    /** One committed mutation, queued for cross-region replication.
     * op is "put" (object write) or "delete" (whole-object delete marker). */
    public static class ReplicationEvent {
        public final String bucketName;
        public final String key;
        public final String versionId;
        public final byte[] data;
        public final String etag;
        public final String op;
        public int attempts = 0; // worker-side retry counter

        public ReplicationEvent(String bucketName, String key, String versionId, byte[] data, String etag) {
            this(bucketName, key, versionId, data, etag, "put");
        }

        public ReplicationEvent(String bucketName, String key, String versionId, byte[] data, String etag, String op) {
            if (!"put".equals(op) && !"delete".equals(op)) {
                throw new IllegalArgumentException("op must be 'put' or 'delete'");
            }
            this.bucketName = bucketName;
            this.key = key;
            this.versionId = versionId;
            this.data = data;
            this.etag = etag;
            this.op = op;
        }
    }

    /** Drains a source service's replication log into a replica service.
     * Each event is independent: a failing event is requeued at the back
     * of the log (no head-of-line blocking of healthy events) and retried
     * on later drains; after maxAttempts it moves to the worker's
     * deadLetters list (counted on eventsDeadLettered) instead of
     * stalling the region forever. Events pop under the log's monitor, so
     * events appended concurrently during a drain are never lost.
     * Single-consumer contract: run ONE worker per source log. */
    public static class ReplicationWorker {
        private final S3StorageService source;
        private final S3StorageService replica;
        private final int maxAttempts;
        public int eventsApplied = 0;
        public int eventsDeadLettered = 0;
        public final List<ReplicationEvent> deadLetters = new ArrayList<>();

        public ReplicationWorker(S3StorageService source, S3StorageService replica) {
            this(source, replica, 3);
        }

        public ReplicationWorker(S3StorageService source, S3StorageService replica, int maxAttempts) {
            if (maxAttempts < 1) {
                throw new IllegalArgumentException("maxAttempts must be positive");
            }
            this.source = source;
            this.replica = replica;
            this.maxAttempts = maxAttempts;
        }

        /** One pass over the log: each event queued at pass start is tried
         * at most once (events appended during the pass wait for the next
         * one); returns how many applied. */
        public int drain() {
            int applied = 0;
            int pending;
            synchronized (source.replicationLog) {
                pending = source.replicationLog.size();
            }
            for (int i = 0; i < pending; i++) {
                ReplicationEvent event;
                synchronized (source.replicationLog) {
                    if (source.replicationLog.isEmpty()) {
                        break;
                    }
                    event = source.replicationLog.remove(0);
                }
                try {
                    apply(event);
                    applied++;
                } catch (RuntimeException e) {
                    event.attempts++;
                    if (event.attempts >= maxAttempts) {
                        deadLetters.add(event);
                        eventsDeadLettered++;
                    } else {
                        synchronized (source.replicationLog) {
                            source.replicationLog.add(event);
                        }
                    }
                }
            }
            eventsApplied += applied;
            return applied;
        }

        private void apply(ReplicationEvent event) {
            if (!replica.buckets.containsKey(event.bucketName)) {
                replica.createBucket(event.bucketName);
            }
            if ("delete".equals(event.op)) {
                replica.deleteObject(event.bucketName, event.key);
            } else {
                replica.putObjectInternal(event.bucketName, event.key, event.data, event.etag);
            }
        }
    }

    public static class ObjectMetadata {
        public final String key;
        public final String versionId;
        public final List<String> chunkIds;
        public final int size;
        public final boolean isDeleted;
        public final long lastModified;
        public final String etag;

        public ObjectMetadata(String key, String versionId, List<String> chunkIds,
                              int size, boolean isDeleted, String etag) {
            this.key = key;
            this.versionId = versionId;
            this.chunkIds = chunkIds != null ? chunkIds : new ArrayList<>();
            this.size = size;
            this.isDeleted = isDeleted;
            this.lastModified = System.currentTimeMillis();
            this.etag = etag;
        }
    }

    static class Bucket {
        final String name;
        final PartitionedMetadataStore objects;

        Bucket(String name, int numPartitions) {
            this.name = name;
            this.objects = new PartitionedMetadataStore(numPartitions);
        }
    }

    private final Map<String, Bucket> buckets = new HashMap<>();
    public final ChunkStore chunkStore;
    private final int chunkSize;
    private final int metadataPartitions;
    private final boolean emitReplicationEvents;
    private final byte[] secretAccessKey = "test-secret-key".getBytes(StandardCharsets.UTF_8);
    private final Set<String> usedSignatures = new HashSet<>();
    /** Chunks written before a failed metadata commit, awaiting GC (v2 item 1). */
    public final List<String> orphanChunkIds = new ArrayList<>();
    /** Committed writes awaiting cross-region replication (v3 item 2). */
    public final List<ReplicationEvent> replicationLog = new ArrayList<>();

    public S3StorageService() {
        this(new ErasureCodedChunkStore(), DEFAULT_CHUNK_SIZE, DEFAULT_METADATA_PARTITIONS, true);
    }

    public S3StorageService(ChunkStore chunkStore, int chunkSize) {
        this(chunkStore, chunkSize, DEFAULT_METADATA_PARTITIONS, true);
    }

    public S3StorageService(ChunkStore chunkStore, int chunkSize, int metadataPartitions, boolean emitReplicationEvents) {
        if (chunkSize < 1) {
            throw new IllegalArgumentException("chunkSize must be positive");
        }
        if (metadataPartitions < 1) {
            throw new IllegalArgumentException("metadataPartitions must be positive");
        }
        this.chunkStore = chunkStore;
        this.chunkSize = chunkSize;
        this.metadataPartitions = metadataPartitions;
        this.emitReplicationEvents = emitReplicationEvents;
    }

    // --- bucket operations (parity with v1) ---

    public void createBucket(String bucketName) {
        buckets.putIfAbsent(bucketName, new Bucket(bucketName, metadataPartitions));
    }

    public void deleteBucket(String bucketName) {
        buckets.remove(bucketName);
    }

    // --- write path (v2 item 1: chunks first, metadata last) ---

    private String generateVersionId() {
        return UUID.randomUUID().toString();
    }

    private List<String> writeChunks(byte[] data) {
        List<String> chunkIds = new ArrayList<>();
        for (int offset = 0; offset < data.length; offset += chunkSize) {
            int end = Math.min(data.length, offset + chunkSize);
            chunkIds.add(chunkStore.put(Arrays.copyOfRange(data, offset, end)));
        }
        return chunkIds;
    }

    public String putObject(String bucketName, String key, byte[] data) {
        if (!buckets.containsKey(bucketName)) {
            throw new IllegalArgumentException("Bucket not found");
        }
        return commitObject(bucketName, key, data, md5Hex(data));
    }

    private String commitObject(String bucketName, String key, byte[] data, String etag) {
        // v2 item 1: write every data chunk and gather acks BEFORE metadata.
        Set<String> writtenBefore = new HashSet<>(chunkStore.chunks.keySet());
        List<String> chunkIds;
        try {
            chunkIds = writeChunks(data);
        } catch (InjectedWriteError e) {
            // No metadata is committed, so no GET can ever see this object;
            // the partial chunks are tracked as orphans for the GC sweep.
            for (String id : chunkStore.chunks.keySet()) {
                if (!writtenBefore.contains(id)) {
                    orphanChunkIds.add(id);
                }
            }
            throw e;
        }

        Bucket bucket = buckets.get(bucketName);
        String versionId = generateVersionId();
        ObjectMetadata obj = new ObjectMetadata(key, versionId, chunkIds, data.length, false, etag);
        bucket.objects.computeIfAbsent(key, k -> new ArrayList<>()).add(obj);
        // v3 item 2 (CRR): the event is emitted only after metadata
        // commits, so a failed PUT never reaches the replica either.
        emitReplicationEvent(new ReplicationEvent(bucketName, key, versionId, Arrays.copyOf(data, data.length), etag));
        return versionId;
    }

    private void emitReplicationEvent(ReplicationEvent event) {
        if (emitReplicationEvents) {
            synchronized (replicationLog) {
                replicationLog.add(event);
            }
        }
    }

    /** GC sweep for chunks left behind by failed PUTs. Returns bytes freed. */
    public int collectOrphanChunks() {
        int freed = chunkStore.free(orphanChunkIds);
        orphanChunkIds.clear();
        return freed;
    }

    // --- read path (v2 item 2: verified against chunk checksums) ---

    private byte[] readChunks(ObjectMetadata obj) {
        byte[] out = new byte[obj.size];
        int offset = 0;
        for (String chunkId : obj.chunkIds) {
            byte[] chunk = chunkStore.get(chunkId);
            System.arraycopy(chunk, 0, out, offset, chunk.length);
            offset += chunk.length;
        }
        return out;
    }

    public byte[] getObject(String bucketName, String key, String versionId) {
        return getObjectWithRange(bucketName, key, versionId, -1, -1);
    }

    public byte[] getObjectWithRange(String bucketName, String key, String versionId, int start, int end) {
        if (!buckets.containsKey(bucketName)) {
            throw new IllegalArgumentException("Bucket not found");
        }

        Bucket bucket = buckets.get(bucketName);
        List<ObjectMetadata> versions = bucket.objects.get(key);
        if (versions == null || versions.isEmpty()) {
            throw new IllegalArgumentException("Object not found");
        }

        ObjectMetadata obj = null;
        if (versionId == null) {
            obj = versions.get(versions.size() - 1);
        } else {
            for (ObjectMetadata v : versions) {
                if (v.versionId.equals(versionId)) {
                    obj = v;
                    break;
                }
            }
        }

        if (obj == null || obj.isDeleted) {
            throw new IllegalArgumentException("Object not found or deleted");
        }

        byte[] data = readChunks(obj);
        if (start < 0 && end < 0) {
            return data;
        }

        int dataLen = data.length;
        int s = Math.max(0, start);
        int e = end < 0 ? dataLen - 1 : Math.min(dataLen - 1, end);

        if (s > e || s >= dataLen) {
            throw new IllegalArgumentException("Invalid byte range");
        }

        return Arrays.copyOfRange(data, s, e + 1);
    }

    // --- deletes (parity with v1) ---

    public String deleteObject(String bucketName, String key) {
        if (!buckets.containsKey(bucketName)) {
            throw new IllegalArgumentException("Bucket not found");
        }

        Bucket bucket = buckets.get(bucketName);
        String deleteVersionId = generateVersionId();
        ObjectMetadata deleteMarker = new ObjectMetadata(key, deleteVersionId, null, 0, true, null);
        bucket.objects.computeIfAbsent(key, k -> new ArrayList<>()).add(deleteMarker);
        // Whole-object delete markers replicate. VERSIONED deletes do
        // not: the replica assigns its own version ids, so a source
        // version id means nothing there (documented scope).
        emitReplicationEvent(new ReplicationEvent(bucketName, key, deleteVersionId, new byte[0], null, "delete"));
        return deleteVersionId;
    }

    public String deleteObject(String bucketName, String key, String versionId) {
        if (!buckets.containsKey(bucketName)) {
            throw new IllegalArgumentException("Bucket not found");
        }

        Bucket bucket = buckets.get(bucketName);
        List<ObjectMetadata> versions = bucket.objects.get(key);
        if (versions != null) {
            versions.removeIf(v -> v.versionId.equals(versionId));
            if (versions.isEmpty()) {
                bucket.objects.remove(key);
            }
        }
        return versionId;
    }

    // --- internal hook for multipart completion (parity with v1) ---

    public void putObjectInternal(String bucketName, String key, byte[] data, String etag) {
        if (!buckets.containsKey(bucketName)) {
            throw new IllegalArgumentException("Bucket not found");
        }
        commitObject(bucketName, key, data, etag);
    }

    // --- scrubber (v2 item 2) ---

    /** Run one scrubber pass over the chunk store; returns repairs made. */
    public int scrub() {
        return chunkStore.scrub();
    }

    /** Test/debug helper: physical chunk ids backing an object version. */
    public List<String> chunkIdsFor(String bucketName, String key, String versionId) {
        List<ObjectMetadata> versions = buckets.get(bucketName).objects.get(key);
        if (versionId == null) {
            return new ArrayList<>(versions.get(versions.size() - 1).chunkIds);
        }
        for (ObjectMetadata v : versions) {
            if (v.versionId.equals(versionId)) {
                return new ArrayList<>(v.chunkIds);
            }
        }
        throw new IllegalArgumentException("Version not found");
    }

    /** v3 item 1: per-partition metadata write counts for a bucket. */
    public int[] partitionWriteCounts(String bucketName) {
        return buckets.get(bucketName).objects.writeCounts();
    }

    /** v3 item 1: per-partition live key counts for a bucket. */
    public int[] partitionKeyCounts(String bucketName) {
        return buckets.get(bucketName).objects.keyCounts();
    }

    // --- presigned URLs (parity with v1) ---

    public String generatePresignedUrl(String bucketName, String key, String httpMethod, long expiryMillis) {
        // Note: This is an educational implementation and is not AWS SigV4 compatible.
        // It does not provide a production security guarantee.
        String basePath = "https://" + bucketName + ".s3.amazonaws.com/" + key;
        String canonicalRequest = httpMethod + "\n" + basePath + "\n" + expiryMillis;
        String signature = generateSignature(canonicalRequest, secretAccessKey);

        return basePath + "?expires=" + expiryMillis + "&signature=" + signature;
    }

    public boolean verifyPresignedUrl(String url, String httpMethod, long currentTimeMillis) {
        // Note: This is an educational implementation and is not AWS SigV4 compatible.
        // It does not provide a production security guarantee.
        try {
            if (!url.contains("?")) {
                return false;
            }

            String[] parts = url.split("\\?", 2);
            String basePath = parts[0];
            Map<String, String> params = new HashMap<>();
            for (String p : parts[1].split("&")) {
                String[] kv = p.split("=", 2);
                if (kv.length == 2) {
                    params.put(kv[0], kv[1]);
                }
            }

            long expires = Long.parseLong(params.getOrDefault("expires", "0"));
            String signature = params.get("signature");

            if (signature == null || expires == 0) {
                return false;
            }

            if (currentTimeMillis > expires) {
                return false;
            }

            if (usedSignatures.contains(signature)) {
                return false; // Replay attack
            }

            String canonicalRequest = httpMethod + "\n" + basePath + "\n" + expires;
            String expectedSignature = generateSignature(canonicalRequest, secretAccessKey);

            boolean isValid = MessageDigest.isEqual(
                expectedSignature.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8));
            if (isValid) {
                usedSignatures.add(signature);
            }
            return isValid;
        } catch (Exception e) {
            return false;
        }
    }

    static byte[] md5(byte[] data) {
        try {
            return MessageDigest.getInstance("MD5").digest(data);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    static String md5Hex(byte[] data) {
        byte[] digest = md5(data);
        StringBuilder sb = new StringBuilder();
        for (byte b : digest) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private static String generateSignature(String data, byte[] secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : raw) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
