package kafka_broker_v3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * v3 cooperative sticky rebalancing (FOLLOW-UPS.md #1).
 *
 * v2's range assignor rebuilds the assignment from scratch on every
 * membership change, so one consumer joining can move nearly every
 * partition: every moved partition is a stop-and-restart for its old and
 * new owner. The sticky assignor keeps as much of the PREVIOUS assignment
 * as balance allows and moves only the partitions it must: balance means
 * member loads differ by at most one partition, and among balanced
 * assignments this one minimizes moves (countMoves reports the churn so
 * tests can prove it dropped). Move-minimality is exact: each member's
 * capacity is floor partitions, plus one for the `extra` heaviest
 * previous holders (kept = sum of min(previous load, capacity) is then
 * maximal), so only genuinely overloaded members and orphans ever move.
 * Orphaned partitions (whose owner left) and excess partitions (taken
 * from overloaded members) go to the least-loaded members, ties broken
 * by member id for determinism.
 */
public class StickyAssignor {

    public Map<String, List<String>> assign(List<String> members, List<String> partitions,
                                            Map<String, List<String>> previous) {
        List<String> sortedMembers = new ArrayList<>(members);
        Collections.sort(sortedMembers);
        List<String> sortedPartitions = new ArrayList<>(partitions);
        Collections.sort(sortedPartitions);
        Map<String, List<String>> keep = new LinkedHashMap<>();
        if (sortedMembers.isEmpty()) {
            return keep;
        }
        int floor = sortedPartitions.size() / sortedMembers.size();
        int extra = sortedPartitions.size() % sortedMembers.size();
        int ceil = floor + (extra > 0 ? 1 : 0);

        Map<String, Integer> previousLoad = new HashMap<>();
        for (String member : sortedMembers) {
            List<String> owned = previous == null ? null : previous.get(member);
            previousLoad.put(member, owned == null ? 0 : owned.size());
        }

        // 1. Per-member capacities: floor for everyone, plus one for the
        //    `extra` members with the HEAVIEST previous load (ties by
        //    member id). This is the exact move-minimum: a member keeps
        //    min(previous load, capacity) partitions, and giving the
        //    larger capacities to the heaviest holders maximizes what is
        //    kept. With even division (extra == 0) every capacity is
        //    exactly floor, so members at their fair share keep all of
        //    their partitions.
        List<String> byLoad = new ArrayList<>(sortedMembers);
        byLoad.sort((a, b) -> {
            int byLoadDesc = Integer.compare(previousLoad.get(b), previousLoad.get(a));
            return byLoadDesc != 0 ? byLoadDesc : a.compareTo(b);
        });
        Map<String, Integer> capacity = new HashMap<>();
        for (String member : sortedMembers) {
            capacity.put(member, floor);
        }
        for (int i = 0; i < extra && i < byLoad.size(); i++) {
            capacity.put(byLoad.get(i), ceil);
        }

        // 2. Keep every previous assignment whose owner is still a member.
        Map<String, String> ownerOf = new HashMap<>();
        if (previous != null) {
            for (Map.Entry<String, List<String>> entry : previous.entrySet()) {
                for (String partition : entry.getValue()) {
                    ownerOf.put(partition, entry.getKey());
                }
            }
        }
        for (String member : sortedMembers) {
            keep.put(member, new ArrayList<>());
        }
        List<String> pool = new ArrayList<>();
        for (String partition : sortedPartitions) {
            String owner = ownerOf.get(partition);
            if (owner != null && keep.containsKey(owner)) {
                keep.get(owner).add(partition);
            } else {
                pool.add(partition);
            }
        }
        // 3. Only genuinely overloaded members (above their capacity)
        //    give partitions up, highest partition ids first.
        for (String member : sortedMembers) {
            List<String> owned = keep.get(member);
            while (owned.size() > capacity.get(member)) {
                pool.add(owned.remove(owned.size() - 1));
            }
        }
        // 4. Fill remaining capacity lightest-first (ties by member id).
        //    Filling never moves a kept assignment, so the only moves are
        //    the forced trims and orphan reassignments above.
        Collections.sort(pool);
        for (String partition : pool) {
            String best = null;
            for (String member : sortedMembers) {
                if (keep.get(member).size() < capacity.get(member)
                        && (best == null || keep.get(member).size() < keep.get(best).size())) {
                    best = member;
                }
            }
            keep.get(best).add(partition);
        }
        return keep;
    }

    /** Partitions whose owner changed between two assignments: the
     * rebalance-churn metric. */
    public static int countMoves(Map<String, List<String>> previous, Map<String, List<String>> next) {
        Map<String, String> ownerBefore = invert(previous);
        Map<String, String> ownerAfter = invert(next);
        Set<String> all = new HashSet<>();
        all.addAll(ownerBefore.keySet());
        all.addAll(ownerAfter.keySet());
        int moves = 0;
        for (String partition : all) {
            String before = ownerBefore.get(partition);
            String after = ownerAfter.get(partition);
            if (before == null ? after != null : !before.equals(after)) {
                moves++;
            }
        }
        return moves;
    }

    private static Map<String, String> invert(Map<String, List<String>> assignment) {
        Map<String, String> owner = new HashMap<>();
        if (assignment != null) {
            for (Map.Entry<String, List<String>> entry : assignment.entrySet()) {
                for (String partition : entry.getValue()) {
                    owner.put(partition, entry.getKey());
                }
            }
        }
        return owner;
    }
}
