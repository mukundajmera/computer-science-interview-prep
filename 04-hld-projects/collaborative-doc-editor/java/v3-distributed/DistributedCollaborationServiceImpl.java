package collab.v3;

import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Faithful Java port of the Python v3-distributed service: RGA-backed
 * document replication with causal broadcast (state vectors + buffering),
 * MD5-based owner routing, snapshot rebuild and tombstone compaction.
 * Same observable behavior as the Python DistributedCollaborationServiceImpl.
 */
public final class DistributedCollaborationServiceImpl implements DistributedCollaborationService {

    private final String nodeId;
    private final Map<String, RGADocument> documents = new HashMap<>();
    private final Map<String, Map<String, Integer>> stateVectors = new HashMap<>();  // doc -> node -> seq
    private final Map<String, List<OperationReplicationEvent>> buffers = new HashMap<>();
    private final List<String> nodes = List.of("node-1", "node-2", "node-3", "node-default");

    public DistributedCollaborationServiceImpl(String nodeId) {
        this.nodeId = nodeId;
    }

    /** Simple consistent hash over the static node list, identical to Python's md5 % len. */
    @Override
    public String routeDocumentOwner(String documentId) {
        try {
            byte[] digest = MessageDigest.getInstance("MD5").digest(documentId.getBytes());
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) hex.append(String.format("%02x", b));
            int idx = new BigInteger(hex.toString(), 16)
                    .mod(BigInteger.valueOf(nodes.size())).intValue();
            return nodes.get(idx);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("MD5 unavailable", e);
        }
    }

    private RGADocument getOrCreateDoc(String documentId) {
        return documents.computeIfAbsent(documentId, id -> {
            Map<String, Integer> sv = new HashMap<>();
            sv.put(nodeId, 0);
            stateVectors.put(id, sv);
            buffers.put(id, new ArrayList<>());
            return new RGADocument();
        });
    }

    @Override
    public synchronized void replicateOperation(OperationReplicationEvent event) {
        getOrCreateDoc(event.documentId);
        buffers.get(event.documentId).add(event);
        tryDeliverBuffered(event.documentId);
    }

    private void tryDeliverBuffered(String documentId) {
        List<OperationReplicationEvent> buf = buffers.get(documentId);
        Map<String, Integer> sv = stateVectors.get(documentId);

        boolean progress = true;
        while (progress) {
            progress = false;
            for (int i = 0; i < buf.size(); i++) {
                OperationReplicationEvent event = buf.get(i);
                boolean ready = true;

                // causal deps must be dominated by our local state vector
                for (Map.Entry<String, Integer> dep : event.deps.vector.entrySet()) {
                    if (sv.getOrDefault(dep.getKey(), 0) < dep.getValue()) {
                        ready = false;
                        break;
                    }
                }

                // and the event must be exactly the next sequence from its origin
                int expectedSeq = sv.getOrDefault(event.nodeId, 0) + 1;
                if (event.nodeSeq > expectedSeq) {
                    ready = false;
                } else if (event.nodeSeq < expectedSeq) {
                    buf.remove(i);  // already delivered, discard
                    progress = true;
                    break;
                }

                if (ready) {
                    applyInternal(documentId, event);
                    sv.put(event.nodeId, event.nodeSeq);
                    buf.remove(i);
                    progress = true;
                    break;
                }
            }
        }
    }

    private void applyInternal(String documentId, OperationReplicationEvent event) {
        RGADocument doc = documents.get(documentId);
        String[] parts = event.payload.split(" ");
        String opType = parts[0];

        if ("INSERT".equals(opType)) {
            String prevTs = parts[1];
            String prevClient = parts[2];
            long ts = Long.parseLong(parts[3]);
            String client = parts[4];
            String val = parts.length > 5 ? parts[5] : " ";

            RGADocument.RGANodeID prevNodeId = "null".equals(prevTs)
                    ? null
                    : new RGADocument.RGANodeID(Long.parseLong(prevTs), prevClient);
            doc.insert(prevNodeId, new RGADocument.RGANodeID(ts, client), val);
        } else if ("DELETE".equals(opType)) {
            doc.delete(new RGADocument.RGANodeID(Long.parseLong(parts[1]), parts[2]));
        }
    }

    @Override
    public synchronized void rebuildSessionFromSnapshot(String documentId) {
        documents.put(documentId, new RGADocument());
        Map<String, Integer> sv = new HashMap<>();
        sv.put(nodeId, 0);
        stateVectors.put(documentId, sv);
        buffers.put(documentId, new ArrayList<>());
    }

    public synchronized String getDocumentContent(String documentId) {
        return getOrCreateDoc(documentId).getContent();
    }

    public synchronized void compactTombstones(String documentId) {
        RGADocument doc = documents.get(documentId);
        if (doc != null) doc.compactTombstones();
    }
}
