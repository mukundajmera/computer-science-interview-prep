import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * v3-optimized distributed object storage simulator.
 *
 * Builds on v2-extended (throttled repair, self-describing container
 * frames, version retention GC - all preserved) with the three
 * optimizations the project docs name:
 *
 * 1. Erasure-coded storage class EC(2+1) (PITFALLS #3, cost of 3x
 *    replication at 100PB scale): each object is striped into two data
 *    fragments plus one XOR parity fragment, one fragment per chunk
 *    server, giving single-fragment-loss tolerance at 1.5x storage
 *    overhead instead of 3x. New puts default to EC(2+1); REPLICATION
 *    stays available and multipart parts keep v2's replicated path.
 *    Parity is private to one object version, so retention GC never
 *    leaves deleted bytes reconstructable from another object's parity.
 *    Fragment placement uses MD5 (stable across processes and matching
 *    the Python track), never a runtime-dependent hash.
 * 2. Data-path write/read quorum (FOLLOW-UPS #2, strict consistency): a
 *    put fails closed unless at least 2 of 3 fragment writes acknowledge,
 *    and the metadata record commits only after that quorum, so a client
 *    reading immediately after overwriting always sees the latest
 *    version. A read reconstructs the object from any 2
 *    checksum-verified fragments and read-repairs the missing third. A
 *    put that commits with only 2 of 3 fragments acknowledged (a server
 *    down or a write error) is a degraded stripe: it increments
 *    degradedWrites, is reported by repairPass, and heals to full
 *    redundancy on the next repairPass.
 * 3. Trie prefix index (FOLLOW-UPS #1, rapid bucket listings): a
 *    per-bucket trie serves listObjects(prefix) without scanning the
 *    whole metadata map. EVERY metadata-creating or hiding path feeds
 *    it - putObject, completeMultipartUpload (add) and deleteObject
 *    (discard) - so the result set is exactly v2's metadata scan, in
 *    lexicographic order (deterministic).
 */
public class ObjectStorageServiceV3 {

    public static final String EC_2_1 = "EC_2_1";
    public static final String REPLICATION = "REPLICATION";
    private static final int WRITE_QUORUM = 2;  // of 3 fragments

    /** Result of one throttled repair sweep. */
    public static class RepairResult {
        public final List<String> repaired = new ArrayList<>();
        public long bytesWritten = 0;
        public final List<String> unrecoverable = new ArrayList<>();
        /** Stripes committed without full 3-of-3 acknowledgment so far. */
        public long degradedWrites = 0;
    }

    /** Per-bucket trie of object keys (FOLLOW-UPS #1). */
    public static class PrefixIndex {
        private static class TrieNode {
            final Map<Character, TrieNode> children = new HashMap<>();
            boolean terminal;
        }

        private final Map<String, TrieNode> roots = new ConcurrentHashMap<>();

        public void add(String bucket, String key) {
            TrieNode node = roots.computeIfAbsent(bucket, k -> new TrieNode());
            for (char ch : key.toCharArray()) {
                node = node.children.computeIfAbsent(ch, c -> new TrieNode());
            }
            node.terminal = true;
        }

        public void discard(String bucket, String key) {
            TrieNode node = roots.get(bucket);
            if (node == null) {
                return;
            }
            for (char ch : key.toCharArray()) {
                node = node.children.get(ch);
                if (node == null) {
                    return;
                }
            }
            node.terminal = false;
        }

        public List<String> keysWithPrefix(String bucket, String prefix) {
            TrieNode node = roots.get(bucket);
            if (node == null) {
                return new ArrayList<>();
            }
            for (char ch : prefix.toCharArray()) {
                node = node.children.get(ch);
                if (node == null) {
                    return new ArrayList<>();
                }
            }
            List<String> out = new ArrayList<>();
            collect(node, new StringBuilder(prefix), out);
            return out;
        }

        private void collect(TrieNode node, StringBuilder path, List<String> out) {
            if (node.terminal) {
                out.add(path.toString());
            }
            List<Character> chars = new ArrayList<>(node.children.keySet());
            Collections.sort(chars);
            for (char ch : chars) {
                path.append(ch);
                collect(node.children.get(ch), path, out);
                path.setLength(path.length() - 1);
            }
        }
    }

    private static class MultipartUploadInfo {
        final String bucket;
        final String key;
        final Map<Integer, ChunkMeta> parts = new TreeMap<>();

        MultipartUploadInfo(String bucket, String key) {
            this.bucket = bucket;
            this.key = key;
        }
    }

    private static class ChunkMeta {
        final String chunkId;
        final long size;

        ChunkMeta(String chunkId, long size) {
            this.chunkId = chunkId;
            this.size = size;
        }
    }

    private final MetadataStoreV3 metadataStore;
    private final List<ChunkServerV3> chunkServers;
    private final int replicationFactor = 3;
    private final ReentrantLock lock = new ReentrantLock();
    private final Map<String, MultipartUploadInfo> multipartUploads = new ConcurrentHashMap<>();
    private final Integer retentionKeepLatest;
    private final String defaultStorageClass;
    public final PrefixIndex prefixIndex = new PrefixIndex();
    /** Stripes committed without full 3-of-3 acknowledgment (server down
     * or write error). Reported by repairPass; never silent. */
    public volatile long degradedWrites = 0;

    public ObjectStorageServiceV3(String dataDir) throws IOException {
        this(dataDir, null, EC_2_1);
    }

    public ObjectStorageServiceV3(String dataDir, Integer retentionKeepLatest) throws IOException {
        this(dataDir, retentionKeepLatest, EC_2_1);
    }

    public ObjectStorageServiceV3(String dataDir, Integer retentionKeepLatest,
                                  String defaultStorageClass) throws IOException {
        this.metadataStore = new MetadataStoreV3();
        this.chunkServers = new ArrayList<>();
        for (int i = 0; i < replicationFactor; i++) {
            this.chunkServers.add(new ChunkServerV3(dataDir, "server_" + i));
        }
        this.retentionKeepLatest = retentionKeepLatest;
        this.defaultStorageClass = defaultStorageClass;
    }

    public MetadataStoreV3 getMetadataStore() {
        return metadataStore;
    }

    public List<ChunkServerV3> getChunkServers() {
        return chunkServers;
    }

    public void createBucket(String bucketName) {
        metadataStore.createBucket(bucketName);
    }

    // --- v2 replicated path (unchanged, for REPLICATION versions and parts) ---

    private List<ChunkServerV3> getReplicas(String chunkId) {
        int hashVal = Math.abs(chunkId.hashCode());
        List<ChunkServerV3> replicas = new ArrayList<>();
        for (int i = 0; i < replicationFactor; i++) {
            replicas.add(chunkServers.get((hashVal + i) % chunkServers.size()));
        }
        return replicas;
    }

    private void writeChunkReplicas(String chunkId, byte[] data) throws IOException {
        List<ChunkServerV3> replicas = getReplicas(chunkId);
        int successCount = 0;
        for (ChunkServerV3 replica : replicas) {
            if (replica.isDown()) {
                continue;
            }
            try {
                replica.writeChunk(chunkId, data);
                successCount++;
            } catch (IllegalArgumentException e) {
                if (e.getMessage() != null && e.getMessage().contains("already exists")) {
                    successCount++;
                }
            }
        }
        if (successCount == 0) {
            throw new RuntimeException("Failed to write chunk to any replica");
        }
    }

    private byte[] readReplicatedObject(MetadataStoreV3.ObjectMetadata metadata) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        for (String chunkId : metadata.chunks) {
            List<ChunkServerV3> replicas = getReplicas(chunkId);
            byte[] chunkData = null;
            for (ChunkServerV3 replica : replicas) {
                if (replica.isDown()) {
                    continue;
                }
                try {
                    chunkData = replica.readChunk(chunkId);
                    break;
                } catch (IllegalArgumentException | IllegalStateException e) {
                    // Try next replica
                }
            }
            if (chunkData == null) {
                throw new RuntimeException("Data loss: Chunk " + chunkId
                        + " unavailable or corrupt on all replicas");
            }
            outputStream.write(chunkData);
            // Read repair for replicas that are up but missing or corrupt.
            for (ChunkServerV3 replica : replicas) {
                if (replica.isDown()) {
                    continue;
                }
                try {
                    replica.readChunk(chunkId);
                } catch (IllegalArgumentException | IllegalStateException | IOException e) {
                    replica.repairChunk(chunkId, chunkData);
                }
            }
        }
        return outputStream.toByteArray();
    }

    // --- v3 item 1+2: erasure-coded write/read with data-path quorum ---

    private static byte[] xorPadded(byte[] a, byte[] b) {
        int n = Math.max(a.length, b.length);
        byte[] out = new byte[n];
        for (int i = 0; i < n; i++) {
            byte x = i < a.length ? a[i] : 0;
            byte y = i < b.length ? b[i] : 0;
            out[i] = (byte) (x ^ y);
        }
        return out;
    }

    /** Stable routing: MD5 first-4-bytes big-endian, matching the Python
     * track; never a runtime-dependent hash. */
    private int placementBase(String familyId) {
        try {
            MessageDigest md5 = MessageDigest.getInstance("MD5");
            byte[] digest = md5.digest(familyId.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            long value = ((digest[0] & 0xFFL) << 24) | ((digest[1] & 0xFFL) << 16)
                    | ((digest[2] & 0xFFL) << 8) | (digest[3] & 0xFFL);
            return (int) (value % chunkServers.size());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("MD5 unavailable", e);
        }
    }

    private List<String> ecFragmentIds(String familyId) {
        return Arrays.asList(familyId + "#d0", familyId + "#d1", familyId + "#p0");
    }

    private List<ChunkServerV3> ecFragmentServers(String familyId) {
        int base = placementBase(familyId);
        List<ChunkServerV3> servers = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            servers.add(chunkServers.get((base + i) % chunkServers.size()));
        }
        return servers;
    }

    private List<String> writeEcObject(String bucketName, String objKey, String versionId,
                                       byte[] data) throws IOException {
        String familyId = bucketName + "_" + objKey + "_" + versionId;
        int half = (data.length + 1) / 2;
        byte[] d0 = Arrays.copyOfRange(data, 0, half);
        byte[] d1 = Arrays.copyOfRange(data, half, data.length);
        byte[][] fragments = {d0, d1, xorPadded(d0, d1)};
        List<String> fragmentIds = ecFragmentIds(familyId);
        List<ChunkServerV3> servers = ecFragmentServers(familyId);
        int acks = 0;
        for (int i = 0; i < 3; i++) {
            ChunkServerV3 server = servers.get(i);
            if (server.isDown()) {
                continue;
            }
            try {
                server.writeChunk(fragmentIds.get(i), fragments[i]);
                acks++;
            } catch (IllegalArgumentException e) {
                if (e.getMessage() != null && e.getMessage().contains("already exists")) {
                    acks++;
                }
            }
        }
        if (acks >= WRITE_QUORUM && acks < 3) {
            // Degraded stripe: committed without full acknowledgment. The
            // missing fragment heals on the next repairPass.
            degradedWrites++;
        }
        if (acks < WRITE_QUORUM) {
            // Fail closed: no metadata commit, so no version ever points at
            // an unreadable stripe. Any orphaned fragment is not active and
            // the next compaction reclaims it.
            throw new RuntimeException(
                    "Write quorum not reached for " + objKey + ": " + acks + "/" + WRITE_QUORUM
                            + " fragments acknowledged");
        }
        return fragmentIds;
    }

    private byte[] readEcObject(MetadataStoreV3.ObjectMetadata metadata) throws IOException {
        List<String> fragmentIds = metadata.chunks;
        String familyId = fragmentIds.get(0).substring(0, fragmentIds.get(0).length() - 3);
        List<ChunkServerV3> servers = ecFragmentServers(familyId);
        long size = metadata.size;
        int half = (int) ((size + 1) / 2);

        Map<Integer, byte[]> fragments = new HashMap<>();
        for (int i = 0; i < 3; i++) {
            ChunkServerV3 server = servers.get(i);
            if (server.isDown()) {
                continue;
            }
            try {
                fragments.put(i, server.readChunk(fragmentIds.get(i)));
            } catch (IllegalArgumentException | IllegalStateException e) {
                // Try the other fragments
            }
        }
        if (fragments.size() < WRITE_QUORUM) {
            throw new RuntimeException("Data loss: only " + fragments.size()
                    + "/3 fragments of " + metadata.objKey + " readable");
        }

        byte[] data;
        if (fragments.containsKey(0) && fragments.containsKey(1)) {
            data = concat(fragments.get(0), fragments.get(1));
        } else if (!fragments.containsKey(0)) {
            byte[] d0 = Arrays.copyOf(xorPadded(fragments.get(1), fragments.get(2)), half);
            data = concat(d0, fragments.get(1));
        } else {  // fragment 1 missing
            byte[] d1 = Arrays.copyOf(xorPadded(fragments.get(0), fragments.get(2)),
                    (int) size - half);
            data = concat(fragments.get(0), d1);
        }

        // Read repair: restore the missing fragment on its home server.
        if (fragments.size() == 2) {
            int missing = fragments.containsKey(0) ? (fragments.containsKey(1) ? 2 : 1) : 0;
            ChunkServerV3 server = servers.get(missing);
            if (!server.isDown()) {
                byte[] payload;
                if (missing == 0) {
                    payload = Arrays.copyOf(xorPadded(fragments.get(1), fragments.get(2)), half);
                } else if (missing == 1) {
                    payload = Arrays.copyOf(xorPadded(fragments.get(0), fragments.get(2)),
                            (int) size - half);
                } else {
                    payload = xorPadded(fragments.get(0), fragments.get(1));
                }
                server.repairChunk(fragmentIds.get(missing), payload);
            }
        }
        return data;
    }

    private static byte[] concat(byte[] a, byte[] b) {
        byte[] out = Arrays.copyOf(a, a.length + b.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }

    // --- public API ---

    public String putObject(String bucketName, String objKey, byte[] data) throws IOException {
        return putObject(bucketName, objKey, data, null);
    }

    public String putObject(String bucketName, String objKey, byte[] data,
                            String storageClass) throws IOException {
        String sc = storageClass != null ? storageClass : defaultStorageClass;
        String versionId = UUID.randomUUID().toString();
        List<String> chunks;
        if (EC_2_1.equals(sc)) {
            chunks = writeEcObject(bucketName, objKey, versionId, data);
        } else {
            String chunkId = bucketName + "_" + objKey + "_" + versionId + "_0";
            writeChunkReplicas(chunkId, data);
            chunks = new ArrayList<>(Collections.singletonList(chunkId));
        }
        MetadataStoreV3.ObjectMetadata metadata =
                new MetadataStoreV3.ObjectMetadata(objKey, versionId, false, sc);
        metadata.chunks.addAll(chunks);
        metadata.size = data.length;
        // Metadata commits only after the data-path quorum: strict
        // read-after-overwrite (FOLLOW-UPS #2).
        metadataStore.putObjectMetadata(bucketName, objKey, metadata);
        prefixIndex.add(bucketName, objKey);
        return versionId;
    }

    public byte[] getObject(String bucketName, String objKey, String versionId) throws IOException {
        MetadataStoreV3.ObjectMetadata metadata =
                metadataStore.getObjectMetadata(bucketName, objKey, versionId);
        if (metadata == null || metadata.isDeleteMarker) {
            return null;
        }
        if (EC_2_1.equals(metadata.storageClass)) {
            return readEcObject(metadata);
        }
        return readReplicatedObject(metadata);
    }

    public byte[] getObject(String bucketName, String objKey) throws IOException {
        return getObject(bucketName, objKey, null);
    }

    public String deleteObject(String bucketName, String objKey) {
        String versionId = UUID.randomUUID().toString();
        MetadataStoreV3.ObjectMetadata metadata =
                new MetadataStoreV3.ObjectMetadata(objKey, versionId, true);
        metadataStore.putObjectMetadata(bucketName, objKey, metadata);
        // The trailing delete marker hides the key from listings.
        prefixIndex.discard(bucketName, objKey);
        return versionId;
    }

    public String initiateMultipartUpload(String bucketName, String objKey) {
        lock.lock();
        try {
            String uploadId = UUID.randomUUID().toString();
            multipartUploads.put(uploadId, new MultipartUploadInfo(bucketName, objKey));
            return uploadId;
        } finally {
            lock.unlock();
        }
    }

    public void uploadPart(String uploadId, int partNumber, byte[] data) throws IOException {
        MultipartUploadInfo uploadInfo;
        lock.lock();
        try {
            uploadInfo = multipartUploads.get(uploadId);
            if (uploadInfo == null) {
                throw new IllegalArgumentException("Invalid upload ID");
            }
        } finally {
            lock.unlock();
        }
        String chunkId = uploadInfo.bucket + "_" + uploadInfo.key + "_" + uploadId + "_" + partNumber;
        writeChunkReplicas(chunkId, data);
        lock.lock();
        try {
            if (multipartUploads.containsKey(uploadId)) {
                multipartUploads.get(uploadId).parts.put(partNumber, new ChunkMeta(chunkId, data.length));
            } else {
                throw new IllegalArgumentException("Upload ID was completed or cancelled");
            }
        } finally {
            lock.unlock();
        }
    }

    public String completeMultipartUpload(String uploadId) {
        MultipartUploadInfo uploadInfo;
        lock.lock();
        try {
            uploadInfo = multipartUploads.remove(uploadId);
            if (uploadInfo == null) {
                throw new IllegalArgumentException("Invalid upload ID");
            }
        } finally {
            lock.unlock();
        }
        // Multipart parts keep v2's replicated path (each part is small and
        // short-lived).
        MetadataStoreV3.ObjectMetadata metadata =
                new MetadataStoreV3.ObjectMetadata(uploadInfo.key, uploadId, false, REPLICATION);
        long totalSize = 0;
        for (Map.Entry<Integer, ChunkMeta> entry : uploadInfo.parts.entrySet()) {
            metadata.chunks.add(entry.getValue().chunkId);
            totalSize += entry.getValue().size;
        }
        metadata.size = totalSize;
        metadataStore.putObjectMetadata(uploadInfo.bucket, uploadInfo.key, metadata);
        prefixIndex.add(uploadInfo.bucket, uploadInfo.key);
        return uploadId;
    }

    /** Served from the trie prefix index (FOLLOW-UPS #1). Same result set
     * as v2, in lexicographic order. */
    public List<String> listObjects(String bucketName, String prefix) {
        if (!metadataStore.listBuckets().contains(bucketName)) {
            throw new IllegalArgumentException("Bucket " + bucketName + " does not exist");
        }
        return prefixIndex.keysWithPrefix(bucketName, prefix);
    }

    public void compactStorage() throws IOException {
        Set<String> activeChunks = metadataStore.getAllActiveChunks();
        for (ChunkServerV3 server : chunkServers) {
            server.compact(activeChunks);
        }
    }

    /** One throttled rebuild sweep. Replicated chunks follow v2's
     * re-replication; EC fragments are reconstructed from their two
     * siblings onto the fragment's home server. A stripe missing two
     * fragments is unrecoverable and reported, never half-repaired. */
    public RepairResult repairPass(long byteBudget) throws IOException {
        RepairResult result = new RepairResult();
        long spent = 0;
        outer:
        for (MetadataStoreV3.ObjectMetadata version : metadataStore.getActiveVersions()) {
            if (EC_2_1.equals(version.storageClass)) {
                String familyId = version.chunks.get(0).substring(0, version.chunks.get(0).length() - 3);
                List<ChunkServerV3> servers = ecFragmentServers(familyId);
                int half = (int) ((version.size + 1) / 2);
                for (int i = 0; i < 3; i++) {
                    String fragmentId = version.chunks.get(i);
                    ChunkServerV3 server = servers.get(i);
                    if (server.isDown() || server.hasChunk(fragmentId)) {
                        continue;
                    }
                    Map<Integer, byte[]> siblings = new HashMap<>();
                    for (int j = 0; j < 3; j++) {
                        if (j == i) {
                            continue;
                        }
                        try {
                            siblings.put(j, servers.get(j).readChunk(version.chunks.get(j)));
                        } catch (IllegalArgumentException | IllegalStateException | IOException e) {
                            // unreadable sibling
                        }
                    }
                    if (siblings.size() < 2) {
                        result.unrecoverable.add(fragmentId);
                        continue;
                    }
                    byte[] payload;
                    if (i == 0) {
                        payload = Arrays.copyOf(xorPadded(siblings.get(1), siblings.get(2)), half);
                    } else if (i == 1) {
                        payload = Arrays.copyOf(xorPadded(siblings.get(0), siblings.get(2)),
                                (int) version.size - half);
                    } else {
                        payload = xorPadded(siblings.get(0), siblings.get(1));
                    }
                    if (spent + payload.length > byteBudget) {
                        break outer;
                    }
                    server.repairChunk(fragmentId, payload);
                    spent += payload.length;
                    result.repaired.add(fragmentId);
                }
            } else {
                for (String chunkId : version.chunks) {
                    List<ChunkServerV3> replicas = getReplicas(chunkId);
                    ChunkServerV3 holder = null;
                    ChunkServerV3 missing = null;
                    for (ChunkServerV3 replica : replicas) {
                        if (replica.isDown()) {
                            continue;
                        }
                        if (replica.hasChunk(chunkId)) {
                            if (holder == null) {
                                holder = replica;
                            }
                        } else if (missing == null) {
                            missing = replica;
                        }
                    }
                    if (holder == null || missing == null) {
                        continue;
                    }
                    byte[] data = holder.readChunk(chunkId);
                    if (spent + data.length > byteBudget) {
                        break outer;
                    }
                    missing.repairChunk(chunkId, data);
                    spent += data.length;
                    result.repaired.add(chunkId);
                }
            }
        }
        result.bytesWritten = spent;
        result.degradedWrites = degradedWrites;
        return result;
    }

    /** Unbounded repair sweep. */
    public RepairResult repairPass() throws IOException {
        return repairPass(Long.MAX_VALUE);
    }

    /** Version-retention GC (v2 improvement #3, unchanged): prunes
     * superseded versions per the keep-latest-N policy, then compacts
     * every container so the pruned chunks' space is actually reclaimed.
     * EC parity is per-version, so pruned bytes are not reconstructable. */
    public List<String> collectGarbage(Integer keepLatest) throws IOException {
        Integer keep = keepLatest != null ? keepLatest : retentionKeepLatest;
        if (keep == null) {
            throw new IllegalStateException(
                    "No retention policy: pass keepLatest or configure retentionKeepLatest");
        }
        List<String> pruned = metadataStore.pruneVersions(Math.max(1, keep));
        compactStorage();
        return pruned;
    }
}
