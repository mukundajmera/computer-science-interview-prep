package kafka_broker_v3;

import kafka_broker_v2.BrokerCluster;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * v3-optimized Kafka broker cluster.
 *
 * Improvements over v2-extended (each has dedicated tests):
 *
 * 1. Transactional writes across partitions (FOLLOW-UPS.md #3, the half
 *    of EOS v2 leaves out): begin/produce/commit/abort. A transaction
 *    buffers its batches and commits them to every involved partition in
 *    ONE critical section, so a consumer never observes half a
 *    transaction. Atomicity argument: the commit first PRE-CHECKS every
 *    involved partition (leader present, ISR >= min_isr, tracked by the
 *    overridden failBroker/recoverBroker bookkeeping since v2's partition
 *    map is private) and only then appends; messages were already
 *    size-validated at produce time, and v2's produce path cannot fail
 *    once that pre-check passes (its ISR raise happens only when the ISR
 *    is short, and the simulated follower fetch always catches a full ISR
 *    up). `this` is held across pre-check AND appends, so no failBroker
 *    can interleave. A failed pre-check leaves the transaction OPEN so
 *    the caller can abort or retry - nothing has been appended in that
 *    case. Aborts discard the buffer; nothing was ever appended. One open
 *    transaction per producer (matches Kafka's model), and pending bytes
 *    per transaction are bounded (back-pressure, not unbounded memory).
 *
 * 2. Producer batching with compression (PITFALLS.md "Ignoring the
 *    Network"): see BatchAccumulator; the cluster accepts flushed batches
 *    through produceBatch() in original order.
 *
 * 3. Cooperative sticky rebalancing (FOLLOW-UPS.md #1): see
 *    StickyAssignor.
 *
 */
public class BrokerClusterV3 extends BrokerCluster {

    public static class TransactionError extends RuntimeException {
        public TransactionError(String message) { super(message); }
    }

    private static class Transaction {
        final int txnId;
        final String producerId;
        // partitionId -> buffered messages in produce order
        final Map<String, List<byte[]>> batches = new LinkedHashMap<>();
        int pendingBytes = 0;

        Transaction(int txnId, String producerId) {
            this.txnId = txnId;
            this.producerId = producerId;
        }
    }

    private final int maxTransactionPendingBytes;
    private final int maxSegmentBytes;
    private final Object txnLock = new Object();
    private final Map<String, Transaction> openTxns = new HashMap<>();
    private final Set<String> knownPartitions = new HashSet<>();
    // ISR bookkeeping for the commit pre-check. v2's BrokerCluster keeps
    // its partition map private, so the v3 cluster mirrors the one ISR
    // fact it needs through the overridden lifecycle methods below.
    // Exact mirror of v2's rules: failBroker removes the broker from the
    // ISR (a partition has a leader afterwards iff its ISR is non-empty);
    // recoverBroker re-adds a replica once it has caught up, which in
    // this simulation is always (the recovery fetch only fails on a
    // retention gap, documented divergence: after an actual retention
    // gap during recovery this bookkeeping can be one replica optimistic).
    private final Map<String, Set<String>> isrByPartition = new HashMap<>();
    private final Map<String, String> leaderByPartition = new HashMap<>();
    private int nextTxnId = 0;
    public int committedTransactions = 0;
    public int abortedTransactions = 0;

    public BrokerClusterV3(List<String> brokerIds, int maxTransactionPendingBytes, int maxSegmentBytes) {
        super(brokerIds);
        this.maxTransactionPendingBytes = maxTransactionPendingBytes;
        this.maxSegmentBytes = maxSegmentBytes;
    }

    public BrokerClusterV3(List<String> brokerIds) {
        this(brokerIds, 65536, 1024);
    }

    @Override
    public void createPartition(String partitionId, List<String> replicaIds, String leaderId) {
        super.createPartition(partitionId, replicaIds, leaderId);
        synchronized (txnLock) {
            knownPartitions.add(partitionId);
            isrByPartition.put(partitionId, new HashSet<>(replicaIds));
            leaderByPartition.put(partitionId, leaderId);
        }
    }

    @Override
    public void failBroker(String brokerId) {
        super.failBroker(brokerId);
        synchronized (txnLock) {
            for (Map.Entry<String, Set<String>> entry : isrByPartition.entrySet()) {
                entry.getValue().remove(brokerId);
                if (brokerId.equals(leaderByPartition.get(entry.getKey()))) {
                    // v2 elects a new leader from the ISR iff it is
                    // non-empty, else sets "" - so leader-presence is
                    // exactly ISR-non-emptiness.
                    leaderByPartition.put(entry.getKey(),
                            entry.getValue().isEmpty() ? "" : "re-elected");
                }
            }
        }
    }

    @Override
    public void recoverBroker(String brokerId) {
        super.recoverBroker(brokerId);
        synchronized (txnLock) {
            for (Map.Entry<String, Set<String>> entry : isrByPartition.entrySet()) {
                // v2 re-adds the replica once it has caught up (leo >= hw).
                if (!leaderByPartition.get(entry.getKey()).isEmpty()) {
                    entry.getValue().add(brokerId);
                }
            }
        }
    }

    public int beginTransaction(String producerId) {
        synchronized (txnLock) {
            if (openTxns.containsKey(producerId)) {
                throw new TransactionError("producer " + producerId + " already has an open transaction");
            }
            nextTxnId++;
            openTxns.put(producerId, new Transaction(nextTxnId, producerId));
            return nextTxnId;
        }
    }

    /** Buffers a batch inside the producer's open transaction. Nothing is
     * appended to any log, so nothing is fetchable, until commit. */
    public void produceTransactional(String producerId, String partitionId, byte[] data) {
        synchronized (txnLock) {
            Transaction txn = openTxns.get(producerId);
            if (txn == null) {
                throw new TransactionError("producer " + producerId + " has no open transaction");
            }
            if (!knownPartitions.contains(partitionId)) {
                throw new IllegalArgumentException("Partition not found");
            }
            if (data.length > maxSegmentBytes) {
                throw new IllegalArgumentException("Message too large for a single segment");
            }
            if (txn.pendingBytes + data.length > maxTransactionPendingBytes) {
                throw new BackpressureError("transaction pending-byte bound reached; commit or abort");
            }
            txn.batches.computeIfAbsent(partitionId, k -> new ArrayList<>()).add(data);
            txn.pendingBytes += data.length;
        }
    }

    /** Appends every buffered batch to its partition in ONE critical
     * section and closes the transaction. Returns the assigned offsets
     * per partition. If an involved partition currently lacks a leader or
     * enough ISR, this raises TransactionError and leaves the transaction
     * OPEN so the caller can abort or retry once the cluster heals;
     * nothing has been appended in that case. */
    public Map<String, List<Integer>> commitTransaction(String producerId) {
        Transaction txn;
        synchronized (txnLock) {
            txn = openTxns.get(producerId);
            if (txn == null) {
                throw new TransactionError("producer " + producerId + " has no open transaction");
            }
        }
        synchronized (this) {
            // Pre-check every involved partition BEFORE appending: v2's
            // produce appends to the leader log before its ISR check, so
            // an ISR failure mid-commit would leave a half-applied write.
            // Holding `this` across pre-check AND appends means no
            // failBroker can interleave.
            Set<String> involved = txn.batches.keySet();
            synchronized (txnLock) {
                for (String partitionId : involved) {
                    Set<String> isr = isrByPartition.get(partitionId);
                    if (isr == null) {
                        throw new TransactionError("partition " + partitionId + " not found; transaction left open");
                    }
                    String leader = leaderByPartition.get(partitionId);
                    if (leader == null || leader.isEmpty()) {
                        throw new TransactionError("partition " + partitionId + " has no leader; transaction left open");
                    }
                    if (isr.size() < 2) { // v2's PartitionInfo.minIsr
                        throw new TransactionError("partition " + partitionId + " has insufficient ISR ("
                                + isr.size() + " < 2); transaction left open");
                    }
                }
            }
            synchronized (txnLock) {
                openTxns.remove(producerId);
            }
            Map<String, List<Integer>> offsets = new LinkedHashMap<>();
            for (Map.Entry<String, List<byte[]>> entry : txn.batches.entrySet()) {
                for (byte[] data : entry.getValue()) {
                    // acks=all: a committed transactional batch is durable
                    // on every ISR before it is visible.
                    int offset = produce(entry.getKey(), data, -1);
                    offsets.computeIfAbsent(entry.getKey(), k -> new ArrayList<>()).add(offset);
                }
            }
            synchronized (txnLock) {
                committedTransactions++;
            }
            return offsets;
        }
    }

    /** Discards the buffer; nothing was ever appended. */
    public void abortTransaction(String producerId) {
        synchronized (txnLock) {
            Transaction txn = openTxns.remove(producerId);
            if (txn == null) {
                throw new TransactionError("producer " + producerId + " has no open transaction");
            }
            abortedTransactions++;
        }
    }

    /** Item 2 entry point: one flushed producer batch, appended in order,
     * returning the contiguous offsets. */
    public List<Integer> produceBatch(String partitionId, List<byte[]> datas, int acks) {
        List<Integer> offsets = new ArrayList<>();
        for (byte[] data : datas) {
            offsets.add(produce(partitionId, data, acks));
        }
        return offsets;
    }
}
