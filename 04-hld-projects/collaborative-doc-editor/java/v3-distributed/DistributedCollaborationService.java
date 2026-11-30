package collab.v3;

public interface DistributedCollaborationService {
    String routeDocumentOwner(String documentId);
    void replicateOperation(OperationReplicationEvent event);
    void rebuildSessionFromSnapshot(String documentId);
}

final class OperationReplicationEvent {
    public final String documentId;
    public final long operationId;
    public final String payload;
    public final String nodeId;      // origin node ("" when unknown)
    public final int nodeSeq;        // per-origin sequence number
    public final StateVector deps;   // causal dependencies

    OperationReplicationEvent(String documentId, long operationId, String payload) {
        this(documentId, operationId, payload, "", 0,
                new StateVector(java.util.Collections.emptyMap()));
    }

    OperationReplicationEvent(String documentId, long operationId, String payload,
                              String nodeId, int nodeSeq, StateVector deps) {
        this.documentId = documentId;
        this.operationId = operationId;
        this.payload = payload;
        this.nodeId = nodeId;
        this.nodeSeq = nodeSeq;
        this.deps = deps;
    }
}
