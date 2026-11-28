"""v3-optimized Kafka broker cluster.

Improvements over v2-extended (each has dedicated tests):

1. Transactional writes across partitions (FOLLOW-UPS.md #3, the half of
   EOS v2 leaves out): begin/produce/commit/abort. A transaction buffers
   its batches and commits them to every involved partition in ONE
   critical section, so a consumer never observes half a transaction.
   Atomicity argument: the commit first PRE-CHECKS every involved
   partition under the cluster lock (leader present, ISR >= min_isr) and
   only then appends; messages were already size-validated at produce
   time, and v2's produce path cannot fail once that pre-check passes
   (its ISR raise happens only when the ISR is short, and the simulated
   follower fetch always catches a full ISR up). The lock is held across
   pre-check AND appends, so no fail_broker can interleave. A failed
   pre-check leaves the transaction OPEN so the caller can abort or
   retry - nothing has been appended in that case. Aborts discard the
   buffer; nothing was ever appended. One open transaction per producer
   (matches Kafka's model), and pending bytes per transaction are bounded
   (back-pressure, not unbounded memory).

2. Producer batching with compression (PITFALLS.md "Ignoring the
   Network"): see batch_accumulator.py; the cluster accepts flushed
   batches through produce_batch() in original order.

3. Cooperative sticky rebalancing (FOLLOW-UPS.md #1): see
   sticky_assignor.py.
"""
import threading
from typing import Dict, List, Optional

from kafka_broker_v2.broker_cluster import BrokerClusterV2
from .batch_accumulator import BackpressureError  # one definition, shared


class TransactionError(Exception):
    pass


class _Transaction:
    def __init__(self, txn_id: int, producer_id: str):
        self.txn_id = txn_id
        self.producer_id = producer_id
        # partition_id -> list of (data, acks) in produce order
        self.batches: Dict[str, List[bytes]] = {}
        self.pending_bytes = 0


class BrokerClusterV3(BrokerClusterV2):
    """v2 cluster plus transactional multi-partition writes."""

    def __init__(self, broker_ids: List[str], max_transaction_pending_bytes: int = 65536,
                 max_segment_bytes: int = 1024):
        super().__init__(broker_ids)
        self.max_transaction_pending_bytes = max_transaction_pending_bytes
        # v2's Replica builds PartitionLogV2() with this default; messages
        # are pre-validated against it so a commit cannot fail mid-way.
        self.max_segment_bytes = max_segment_bytes
        self._txn_lock = threading.RLock()
        self._open_txns: Dict[str, _Transaction] = {}  # producer_id -> open txn
        self._next_txn_id = 0
        self.committed_transactions = 0
        self.aborted_transactions = 0

    def begin_transaction(self, producer_id: str) -> int:
        with self._txn_lock:
            if producer_id in self._open_txns:
                raise TransactionError(
                    f"producer {producer_id} already has an open transaction")
            self._next_txn_id += 1
            txn = _Transaction(self._next_txn_id, producer_id)
            self._open_txns[producer_id] = txn
            return txn.txn_id

    def produce_transactional(self, producer_id: str, partition_id: str,
                              data: bytes) -> None:
        """Buffers a batch inside the producer's open transaction. Nothing
        is appended to any log, so nothing is fetchable, until commit."""
        with self._txn_lock:
            txn = self._open_txns.get(producer_id)
            if txn is None:
                raise TransactionError(f"producer {producer_id} has no open transaction")
            if partition_id not in self.partitions:
                raise ValueError("Partition not found")
            if len(data) > self.max_segment_bytes:
                raise ValueError("Message too large for a single segment")
            if txn.pending_bytes + len(data) > self.max_transaction_pending_bytes:
                raise BackpressureError(
                    "transaction pending-byte bound reached; commit or abort")
            txn.batches.setdefault(partition_id, []).append(data)
            txn.pending_bytes += len(data)

    def commit_transaction(self, producer_id: str) -> Dict[str, List[int]]:
        """Appends every buffered batch to its partition in ONE critical
        section and closes the transaction. Returns the assigned offsets
        per partition. Committing with no open transaction raises. If an
        involved partition currently lacks a leader or enough ISR, this
        raises TransactionError and leaves the transaction OPEN so the
        caller can abort or retry once the cluster heals; nothing has
        been appended in that case."""
        with self._txn_lock:
            txn = self._open_txns.get(producer_id)
            if txn is None:
                raise TransactionError(f"producer {producer_id} has no open transaction")
            # One critical section across pre-check AND appends: observers
            # see either everything or nothing.
            with self.lock:
                for partition_id in txn.batches:
                    p_info = self.partitions[partition_id]
                    if not p_info.leader_id:
                        raise TransactionError(
                            f"partition {partition_id} has no leader; "
                            "transaction left open")
                    if len(p_info.isr) < p_info.min_isr:
                        raise TransactionError(
                            f"partition {partition_id} has insufficient ISR "
                            f"({len(p_info.isr)} < {p_info.min_isr}); "
                            "transaction left open")
                # The pre-check passed under the lock, so v2's produce
                # cannot hit its ISR failure path now, and the size and
                # partition checks already ran at produce time.
                del self._open_txns[producer_id]
                offsets: Dict[str, List[int]] = {}
                for partition_id, datas in txn.batches.items():
                    for data in datas:
                        # acks=all: a committed transactional batch is
                        # durable on every ISR before it is visible.
                        offset = self.produce(partition_id, data, acks=-1)
                        offsets.setdefault(partition_id, []).append(offset)
            self.committed_transactions += 1
            return offsets

    def abort_transaction(self, producer_id: str) -> None:
        """Discards the buffer; nothing was ever appended."""
        with self._txn_lock:
            txn = self._open_txns.pop(producer_id, None)
            if txn is None:
                raise TransactionError(f"producer {producer_id} has no open transaction")
            self.aborted_transactions += 1

    # --- Item 2 entry point: one compressed batch, appended in order ---

    def produce_batch(self, partition_id: str, datas: List[bytes], acks: int = 1) -> List[int]:
        """Appends a flushed producer batch preserving message order and
        returns the contiguous offsets."""
        return [self.produce(partition_id, data, acks) for data in datas]
