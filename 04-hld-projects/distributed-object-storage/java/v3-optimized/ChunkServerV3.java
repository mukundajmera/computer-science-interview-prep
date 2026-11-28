import java.io.IOException;

/**
 * v3 ChunkServer: no chunk-server changes over v2.
 *
 * v2's self-describing container frames, checksum-verified reads and index
 * rebuild already answer the storage-node concerns the docs name, so v3
 * reuses the implementation as-is. The v3 optimizations live in
 * ObjectStorageServiceV3 (erasure coding, data-path quorum, prefix index).
 */
public class ChunkServerV3 extends ChunkServerV2 {
    public ChunkServerV3(String dataDir, String serverId) throws IOException {
        super(dataDir, serverId);
    }
}
