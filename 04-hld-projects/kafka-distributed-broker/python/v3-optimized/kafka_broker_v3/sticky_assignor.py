"""v3 cooperative sticky rebalancing (FOLLOW-UPS.md #1).

v2's range assignor rebuilds the assignment from scratch on every
membership change, so one consumer joining can move nearly every
partition: every moved partition is a stop-and-restart for its old and
new owner. The sticky assignor keeps as much of the PREVIOUS assignment
as balance allows and moves only the partitions it must: balance means
member loads differ by at most one partition, and among balanced
assignments this one minimizes moves (revocations are counted so tests
can prove the churn dropped). Move-minimality is exact: each member's
capacity is floor partitions, plus one for the `extra` heaviest previous
holders (kept = sum of min(previous load, capacity) is then maximal), so
only genuinely overloaded members and orphans ever move. Orphaned
partitions (whose owner left) and excess partitions (taken from
overloaded members) go to the least-loaded members, ties broken by
member id for determinism.
"""
from typing import Dict, List


class StickyAssignor:
    def assign(self, members: List[str], partitions: List[str],
               previous: Dict[str, List[str]]) -> Dict[str, List[str]]:
        members = sorted(members)
        partitions = sorted(partitions)
        if not members:
            return {}
        floor = len(partitions) // len(members)
        extra = len(partitions) % len(members)
        ceil = floor + (1 if extra else 0)

        previous = previous or {}
        previous_load = {m: len(previous.get(m, [])) for m in members}

        # 1. Per-member capacities: floor for everyone, plus one for the
        #    `extra` members with the HEAVIEST previous load (ties by
        #    member id). This is the exact move-minimum: a member keeps
        #    min(previous load, capacity) partitions, and giving the
        #    larger capacities to the heaviest holders maximizes what is
        #    kept. With even division (extra == 0) every capacity is
        #    exactly floor, so members at their fair share keep all of
        #    their partitions.
        by_load = sorted(members, key=lambda m: (-previous_load[m], m))
        capacity = {m: floor for m in members}
        for m in by_load[:extra]:
            capacity[m] = ceil

        # 2. Keep every previous assignment whose owner is still a member.
        owner_of = {}
        for member, owned in previous.items():
            for partition in owned:
                owner_of[partition] = member
        keep: Dict[str, List[str]] = {m: [] for m in members}
        pool = []
        for partition in partitions:
            owner = owner_of.get(partition)
            if owner in keep:
                keep[owner].append(partition)
            else:
                pool.append(partition)
        # 3. Only genuinely overloaded members (above their capacity)
        #    give partitions up, highest partition ids first.
        for member in members:
            while len(keep[member]) > capacity[member]:
                pool.append(keep[member].pop())
        # 4. Fill remaining capacity lightest-first (ties by member id).
        #    Filling never moves a kept assignment, so the only moves are
        #    the forced trims and orphan reassignments above.
        for partition in sorted(pool):
            targets = [m for m in members if len(keep[m]) < capacity[m]]
            member = min(targets, key=lambda m: (len(keep[m]), m))
            keep[member].append(partition)
        return keep

    @staticmethod
    def count_moves(previous: Dict[str, List[str]], new: Dict[str, List[str]]) -> int:
        """Partitions whose owner changed between two assignments: the
        rebalance-churn metric."""
        def owner_of(assignment, partition):
            for member, owned in assignment.items():
                if partition in owned:
                    return member
            return None
        partitions = set()
        for owned in list(previous.values()) + list(new.values()):
            partitions.update(owned)
        return sum(1 for p in partitions if owner_of(previous, p) != owner_of(new, p))
