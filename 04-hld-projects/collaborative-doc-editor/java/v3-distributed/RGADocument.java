package collab.v3;

import java.util.HashMap;
import java.util.Map;

/**
 * Replicated Growable Array (RGA) document: insertion-order conflict-free
 * text with tombstone deletes. Faithful port of the Python v3 RGADocument.
 */
public final class RGADocument {

    /** Unique, totally ordered id for one inserted element. */
    public static final class RGANodeID implements Comparable<RGANodeID> {
        public final long timestamp;
        public final String clientId;

        public RGANodeID(long timestamp, String clientId) {
            this.timestamp = timestamp;
            this.clientId = clientId;
        }

        @Override
        public int compareTo(RGANodeID other) {
            int byTs = Long.compare(timestamp, other.timestamp);
            return byTs != 0 ? byTs : clientId.compareTo(other.clientId);
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof RGANodeID)) return false;
            RGANodeID other = (RGANodeID) o;
            return timestamp == other.timestamp && clientId.equals(other.clientId);
        }

        @Override
        public int hashCode() {
            return Long.hashCode(timestamp) * 31 + clientId.hashCode();
        }
    }

    private static final class RGANode {
        final RGANodeID nodeId;
        final String value;
        boolean isDeleted = false;
        RGANode next;

        RGANode(RGANodeID nodeId, String value) {
            this.nodeId = nodeId;
            this.value = value;
        }
    }

    private final RGANode head = new RGANode(null, null);
    private final Map<RGANodeID, RGANode> nodesById = new HashMap<>();

    public synchronized void insert(RGANodeID prevNodeId, RGANodeID newNodeId, String value) {
        if (nodesById.containsKey(newNodeId)) return;
        RGANode newNode = new RGANode(newNodeId, value);
        nodesById.put(newNodeId, newNode);

        RGANode prev;
        if (prevNodeId == null) {
            prev = head;
        } else {
            prev = nodesById.get(prevNodeId);
            if (prev == null) return;
        }

        RGANode curr = prev.next;
        while (curr != null && curr.nodeId != null) {
            if (curr.nodeId.compareTo(newNodeId) > 0) {
                prev = curr;
                curr = curr.next;
            } else {
                break;
            }
        }
        newNode.next = curr;
        prev.next = newNode;
    }

    public synchronized void delete(RGANodeID targetNodeId) {
        RGANode node = nodesById.get(targetNodeId);
        if (node != null) node.isDeleted = true;
    }

    public synchronized String getContent() {
        StringBuilder sb = new StringBuilder();
        RGANode curr = head.next;
        while (curr != null) {
            if (!curr.isDeleted && curr.value != null) sb.append(curr.value);
            curr = curr.next;
        }
        return sb.toString();
    }

    /**
     * Simplified tombstone compaction: physically unlinks deleted nodes.
     * A real deployment needs a GC epoch acknowledged by every replica
     * before unlinking (see the Python v3 note).
     */
    public synchronized void compactTombstones() {
        RGANode curr = head;
        while (curr.next != null) {
            if (curr.next.isDeleted) {
                nodesById.remove(curr.next.nodeId);
                curr.next = curr.next.next;
            } else {
                curr = curr.next;
            }
        }
    }
}
