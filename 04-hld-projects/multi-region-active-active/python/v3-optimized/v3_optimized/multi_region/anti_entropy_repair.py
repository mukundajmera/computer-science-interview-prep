"""v3 optimization 2: anti-entropy repair after a partition heals.

v2's bounded replication queues drop the OLDEST record on overflow and
document the consequence: the peer then silently misses those writes
forever - there is no resync. One repair pass closes that gap.

LWW with the (hlc, origin_region) order is commutative, associative and
idempotent, so exchanging the winning record for every divergent key
converges both replicas in a single pass regardless of how the
divergence happened (dropped queue entries, lost messages, a peer that
was down). Records move through apply_replication, so every ingress
rule applies unchanged - including the v3 far-future quarantine, which
means a skewed record cannot smuggle itself into a healthy region via a
repair. Healed records are counted on the receiving side's metrics.
"""
from typing import Optional

from v2_extended.multi_region.record import Record
from v3_optimized.multi_region.region_database import RegionDatabaseV3


class AntiEntropyRepair:
    """Converges two replicas by exchanging winners per divergent key."""

    @staticmethod
    def _wins(challenger: Record, holder: Record) -> bool:
        """The exact order v2's apply_replication merge uses."""
        if challenger.hlc != holder.hlc:
            return challenger.hlc > holder.hlc
        return challenger.origin_region > holder.origin_region

    @staticmethod
    def repair(first: RegionDatabaseV3, second: RegionDatabaseV3) -> int:
        """One repair pass between two regions; returns records healed.

        Healed = records applied to a replica that did not already hold
        that exact winner. After the pass, every key held by either
        replica holds the same winning record on both (unless the winner
        tripped the far-future quarantine, which is counted there).
        """
        healed = 0
        with first._lock:
            first_snapshot = dict(first.store)
        with second._lock:
            second_snapshot = dict(second.store)
        for key in set(first_snapshot) | set(second_snapshot):
            first_record = first_snapshot.get(key)
            second_record = second_snapshot.get(key)
            if first_record is not None and (
                    second_record is None
                    or AntiEntropyRepair._wins(first_record, second_record)):
                healed += AntiEntropyRepair._deliver(
                    first_record, sender=first, receiver=second)
            elif second_record is not None and (
                    first_record is None
                    or AntiEntropyRepair._wins(second_record, first_record)):
                healed += AntiEntropyRepair._deliver(
                    second_record, sender=second, receiver=first)
            # Equal winners on both sides: nothing to heal.
        return healed

    @staticmethod
    def _deliver(record: Record, sender: RegionDatabaseV3,
                 receiver: RegionDatabaseV3) -> int:
        """Apply one winning record; 1 when it landed, 0 when the
        receiver's far-future quarantine refused it (counted there, so
        the divergence stays observable instead of being hidden by the
        repair counter)."""
        quarantined_before = receiver.quarantined_records
        receiver.apply_replication(record)
        if receiver.quarantined_records != quarantined_before:
            return 0
        metrics = receiver.metrics
        on_repair = getattr(metrics, "on_repair", None)
        if on_repair is not None:
            on_repair(sender.region_name, receiver.region_name, 1)
        return 1
