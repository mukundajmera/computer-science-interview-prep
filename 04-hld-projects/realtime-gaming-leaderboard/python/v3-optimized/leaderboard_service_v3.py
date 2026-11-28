"""
v3-optimized real-time gaming leaderboard.

Improvements over v2-extended (each has dedicated tests):

1. Hot/cold tiered storage for all-time leaderboards (FOLLOW-UPS.md
   #2): the hot tier (v2's partitioned index) holds at most
   hot_capacity users; when an update would exceed it, the
   least-recently-updated hot users spill to a cold dict, the in-memory
   stand-in for Cassandra/MySQL cold storage. Every read path (rank,
   top-k, relative window, score) unions both tiers, so a cold user's
   global rank stays exact. Updating a cold user promotes them back to
   hot. The tier split is a pure function of update order, so
   replay_log() reproduces it exactly; hot_demotions and
   cold_promotions are counted. (A real deployment would give the cold
   tier its own index; this sim scans it, documented per query below.)

2. Friends-only leaderboards (FOLLOW-UPS.md Variants): set_friends()
   records a social graph and get_friends_leaderboard() ranks a user
   against exactly their graph via O(1) score lookups (both tiers) and
   an in-memory sort - no global scan, the way the doc describes.

3. Batch ingest with bounded batches (the spec's batching and
   back-pressure concerns): submit_batch() applies a list of updates
   under one lock acquisition instead of one per update, validates
   each item against max_increment exactly as increment_score() does
   (rejected items are counted and never logged; the rest apply), and
   rejects a whole batch larger than max_batch_size with nothing
   applied, counted in batches_rejected - the API-level back-pressure
   answer for a client spraying the ingest path.
"""

import bisect
import threading
import zlib
from typing import Dict, Iterable, List, Optional, Tuple


class LeaderboardEntry:
    def __init__(self, user_id: str, score: int, timestamp: int):
        self.user_id = user_id
        self.score = score
        self.timestamp = timestamp

    def __lt__(self, other):
        # Higher score comes first
        if self.score != other.score:
            return self.score > other.score
        # Tie-breaker: earlier timestamp comes first
        if self.timestamp != other.timestamp:
            return self.timestamp < other.timestamp
        return self.user_id < other.user_id

    def __eq__(self, other):
        if not isinstance(other, LeaderboardEntry):
            return False
        return (self.score == other.score and
                self.timestamp == other.timestamp and
                self.user_id == other.user_id)

    def __hash__(self):
        return hash((self.user_id, self.score, self.timestamp))

    def __repr__(self):
        return "LeaderboardEntry(%r, %r, %r)" % (self.user_id, self.score, self.timestamp)


class PartitionLeaderboard:
    """Parity copy of v2's per-bucket index."""

    def __init__(self):
        self.sorted_entries: List[LeaderboardEntry] = []
        self.user_map: Dict[str, LeaderboardEntry] = {}
        self.lock = threading.RLock()

    def update_score(self, user_id: str, new_score: int, timestamp: int):
        with self.lock:
            old_entry = self.user_map.get(user_id)
            if old_entry:
                idx = bisect.bisect_left(self.sorted_entries, old_entry)
                if idx < len(self.sorted_entries) and self.sorted_entries[idx] == old_entry:
                    self.sorted_entries.pop(idx)

            new_entry = LeaderboardEntry(user_id, new_score, timestamp)
            bisect.insort(self.sorted_entries, new_entry)
            self.user_map[user_id] = new_entry

    def remove_user(self, user_id: str):
        with self.lock:
            old_entry = self.user_map.pop(user_id, None)
            if old_entry:
                idx = bisect.bisect_left(self.sorted_entries, old_entry)
                if idx < len(self.sorted_entries) and self.sorted_entries[idx] == old_entry:
                    self.sorted_entries.pop(idx)

    def get_rank(self, user_id: str) -> int:
        with self.lock:
            entry = self.user_map.get(user_id)
            if not entry:
                return -1
            idx = bisect.bisect_left(self.sorted_entries, entry)
            if idx < len(self.sorted_entries) and self.sorted_entries[idx] == entry:
                return idx + 1
            return -1

    def __len__(self):
        return len(self.sorted_entries)


class LeaderboardService:
    def __init__(self, partition_size: int = 1000,
                 max_increment: Optional[int] = None,
                 dense_subdivisions: int = 1,
                 hot_capacity: Optional[int] = None,
                 max_batch_size: Optional[int] = None):
        self.partition_size = partition_size
        # v2 improvement #1: per-update anomaly cap (None disables).
        self.max_increment = max_increment
        self.suspicious_rejected = 0
        # v2 improvement #3: hash sub-shards for the densest bucket.
        if dense_subdivisions < 1:
            raise ValueError("dense_subdivisions must be >= 1")
        self.dense_subdivisions = dense_subdivisions
        # Improvement #1: hot/cold tiering (None keeps everyone hot, v2).
        if hot_capacity is not None and hot_capacity < 1:
            raise ValueError("hot_capacity must be >= 1")
        self.hot_capacity = hot_capacity
        self.cold_tier: Dict[str, Tuple[int, int]] = {}  # user -> (score, ts)
        self.hot_demotions = 0
        self.cold_promotions = 0
        # Improvement #3: whole-batch rejection bound (None disables).
        if max_batch_size is not None and max_batch_size < 1:
            raise ValueError("max_batch_size must be >= 1")
        self.max_batch_size = max_batch_size
        self.batches_rejected = 0
        # bound -> list of sub-partitions (length 1 unless subdivided)
        self.partitions: Dict[int, List[PartitionLeaderboard]] = {}
        # HOT users only; insertion order IS update recency (improvement
        # #1's demotion key), so never insert without the re-insert above.
        self.user_scores: Dict[str, int] = {}
        self.user_timestamps: Dict[str, int] = {}    # hot + cold users
        # v2 improvement #2: durable event log of accepted updates.
        self.event_log: List[Tuple[str, int, int]] = []
        # Improvement #2: social graph for friends-only leaderboards.
        self.friends: Dict[str, set] = {}
        self.lock = threading.RLock()

    # -- v2 improvement #3 helpers -------------------------------------------

    def _subdivisions_for(self, bound: int) -> int:
        return self.dense_subdivisions if bound == 0 else 1

    def _sub_index(self, user_id: str, count: int) -> int:
        return zlib.crc32(user_id.encode("utf-8")) % count

    def _get_partition_lists(self, bound: int) -> List[PartitionLeaderboard]:
        if bound not in self.partitions:
            self.partitions[bound] = [PartitionLeaderboard() for _ in range(self._subdivisions_for(bound))]
        return self.partitions[bound]

    def _route(self, bound: int, user_id: str) -> PartitionLeaderboard:
        subs = self._get_partition_lists(bound)
        return subs[self._sub_index(user_id, len(subs))]

    @staticmethod
    def _merged_entries(subs: List[PartitionLeaderboard]) -> List[LeaderboardEntry]:
        merged: List[LeaderboardEntry] = []
        for sub in subs:
            with sub.lock:
                merged.extend(sub.sorted_entries)
        merged.sort()
        return merged

    def _partition_size(self, bound: int) -> int:
        return sum(len(sub) for sub in self.partitions.get(bound, []))

    def _hot_entry(self, user_id: str) -> Optional[LeaderboardEntry]:
        score = self.user_scores.get(user_id)
        if score is None:
            return None
        return LeaderboardEntry(user_id, score, self.user_timestamps[user_id])

    def _hot_rank(self, user_id: str) -> int:
        """v2's rank logic, hot tier only."""
        score = self.user_scores.get(user_id)
        if score is None:
            return -1

        target_bound = (score // self.partition_size) * self.partition_size
        global_rank = 1

        for bound in sorted(self.partitions.keys(), reverse=True):
            if bound > target_bound:
                global_rank += self._partition_size(bound)
            elif bound == target_bound:
                entry = None
                merged = self._merged_entries(self.partitions[bound])
                for idx, e in enumerate(merged):
                    if e.user_id == user_id:
                        entry = idx + 1
                        break
                if entry is not None:
                    return global_rank + entry - 1
            else:
                break
        return -1

    # -- improvement #1: hot/cold tiering ------------------------------------

    def _enforce_hot_capacity(self):
        """Spill the least-recently-updated hot users past the cap.
        user_scores is insertion-ordered by update recency (every update
        re-inserts), so the first key is the least recently updated -
        O(1) eviction and a pure function of update ORDER, which is what
        makes replay reproduce the exact tier split."""
        if self.hot_capacity is None:
            return
        while len(self.user_scores) > self.hot_capacity:
            coldest_id = next(iter(self.user_scores))
            entry = self._hot_entry(coldest_id)
            bound = (entry.score // self.partition_size) * self.partition_size
            if bound in self.partitions:
                self._route(bound, coldest_id).remove_user(coldest_id)
            del self.user_scores[coldest_id]
            self.cold_tier[coldest_id] = (entry.score, entry.timestamp)
            self.hot_demotions += 1

    def _cold_entries_sorted(self) -> List[LeaderboardEntry]:
        entries = [LeaderboardEntry(u, s, t) for u, (s, t) in self.cold_tier.items()]
        entries.sort()
        return entries

    # -- core API (v1/v2-compatible signatures) -------------------------------

    def increment_score(self, user_id: str, score_increment: int, timestamp: int) -> bool:
        """Increment a player's score. Returns True when accepted.
        v2's per-update anomaly cap applies first, unchanged."""
        with self.lock:
            if self.max_increment is not None and score_increment > self.max_increment:
                self.suspicious_rejected += 1
                return False
            self._apply_locked(user_id, score_increment, timestamp)
            return True

    def _apply_locked(self, user_id: str, score_increment: int, timestamp: int):
        """One accepted update: store, index, tier, log."""
        # Improvement #1: a cold user updating is promoted back to hot.
        # Their stored cold score is the base - promotion must not drop it.
        if user_id in self.cold_tier:
            current_score = self.cold_tier.pop(user_id)[0]
            self.cold_promotions += 1
        else:
            current_score = self.user_scores.get(user_id, 0)
        new_score = current_score + score_increment

        old_bound = (current_score // self.partition_size) * self.partition_size
        new_bound = (new_score // self.partition_size) * self.partition_size

        if user_id in self.user_scores and old_bound != new_bound:
            if old_bound in self.partitions:
                self._route(old_bound, user_id).remove_user(user_id)

        # Re-insert so dict order tracks update recency (improvement #1
        # demotion key), independent of caller-supplied timestamps.
        if user_id in self.user_scores:
            del self.user_scores[user_id]
        self.user_scores[user_id] = new_score
        self.user_timestamps[user_id] = timestamp
        self._route(new_bound, user_id).update_score(user_id, new_score, timestamp)
        # v2 improvement #2: only accepted updates reach the durable log.
        self.event_log.append((user_id, score_increment, timestamp))
        self._enforce_hot_capacity()

    def get_top_k(self, k: int) -> List[LeaderboardEntry]:
        with self.lock:
            if k <= 0:
                return []
            result = []
            for bound in sorted(self.partitions.keys(), reverse=True):
                remaining = k - len(result)
                if remaining <= 0:
                    break
                result.extend(self._merged_entries(self.partitions[bound])[:remaining])
            if not self.cold_tier:
                return result
            # Improvement #1: union the cold tier (a real deployment
            # would merge two index scans; the sim sorts the cold dict).
            merged = result + self._cold_entries_sorted()
            merged.sort()
            return merged[:k]

    def get_rank(self, user_id: str) -> int:
        with self.lock:
            if user_id in self.user_scores:
                entry = self._hot_entry(user_id)
                hot_rank = self._hot_rank(user_id)
                if hot_rank == -1:
                    return -1
                # Cold users ranked above this hot entry shift it down.
                colder_better = sum(
                    1 for u, (s, t) in self.cold_tier.items()
                    if LeaderboardEntry(u, s, t) < entry)
                return hot_rank + colder_better
            if user_id in self.cold_tier:
                entry = LeaderboardEntry(user_id, *self.cold_tier[user_id])
                better = 0
                for bound in sorted(self.partitions.keys(), reverse=True):
                    for e in self._merged_entries(self.partitions[bound]):
                        if e < entry:
                            better += 1
                better += sum(
                    1 for u, (s, t) in self.cold_tier.items()
                    if u != user_id and LeaderboardEntry(u, s, t) < entry)
                return better + 1
            return -1

    def get_relative_window(self, user_id: str, radius: int) -> List[LeaderboardEntry]:
        with self.lock:
            rank = self.get_rank(user_id)
            if rank == -1:
                return []
            min_rank = max(1, rank - radius)
            max_rank = rank + radius

            if not self.cold_tier:
                # v2's walk, hot tier only.
                window = []
                current_rank = 1
                for bound in sorted(self.partitions.keys(), reverse=True):
                    for entry in self._merged_entries(self.partitions[bound]):
                        if min_rank <= current_rank <= max_rank:
                            window.append(entry)
                        if current_rank > max_rank:
                            return window
                        current_rank += 1
                return window

            # Improvement #1: merged walk over both tiers (sim scans the
            # cold dict; production would union two index scans).
            merged: List[LeaderboardEntry] = []
            for bound in sorted(self.partitions.keys(), reverse=True):
                merged.extend(self._merged_entries(self.partitions[bound]))
            merged.extend(self._cold_entries_sorted())
            merged.sort()
            return merged[min_rank - 1:max_rank]

    def get_score(self, user_id: str) -> Optional[int]:
        with self.lock:
            if user_id in self.user_scores:
                return self.user_scores[user_id]
            cold = self.cold_tier.get(user_id)
            return cold[0] if cold is not None else None

    # -- v2 improvement #2: replay rebuild ------------------------------------

    def replay_log(self, event_log: List[Tuple[str, int, int]]):
        """Rebuild the full ranking state from a durable event log.
        The hot/cold split is a pure function of update order, so
        replaying the same accepted updates in the same order restores
        the exact tier membership and ranks. The social graph is not
        ranking state and is preserved; counters measure work done, so
        a replay counts its own promotions/demotions again."""
        with self.lock:
            self.partitions = {}
            self.user_scores = {}
            self.user_timestamps = {}
            self.cold_tier = {}
            self.event_log = []
            for user_id, score_increment, timestamp in event_log:
                # Replay mirrors _apply_locked minus validation (the log
                # only ever holds accepted updates) and minus re-logging.
                if user_id in self.cold_tier:
                    current_score = self.cold_tier.pop(user_id)[0]
                    # Counter parity with applyLocked: a replay counts its
                    # own promotions, exactly like its own demotions.
                    self.cold_promotions += 1
                else:
                    current_score = self.user_scores.get(user_id, 0)
                new_score = current_score + score_increment
                old_bound = (current_score // self.partition_size) * self.partition_size
                new_bound = (new_score // self.partition_size) * self.partition_size
                if user_id in self.user_scores and old_bound != new_bound:
                    if old_bound in self.partitions:
                        self._route(old_bound, user_id).remove_user(user_id)
                if user_id in self.user_scores:
                    del self.user_scores[user_id]
                self.user_scores[user_id] = new_score
                self.user_timestamps[user_id] = timestamp
                self._route(new_bound, user_id).update_score(user_id, new_score, timestamp)
                self.event_log.append((user_id, score_increment, timestamp))
                self._enforce_hot_capacity()

    # -- improvement #2: friends-only leaderboard ------------------------------

    def set_friends(self, user_id: str, friend_ids: Iterable[str]):
        with self.lock:
            self.friends[user_id] = set(friend_ids)

    def get_friends_leaderboard(self, user_id: str) -> List[LeaderboardEntry]:
        """The user ranked against exactly their social graph (FOLLOW-UPS
        Variants): O(1) score lookups per friend across both tiers, then
        an in-memory sort - no global scan. Unknown users are skipped."""
        with self.lock:
            group = set(self.friends.get(user_id, set()))
            group.add(user_id)
            entries = []
            for member in group:
                if member in self.user_scores:
                    entries.append(self._hot_entry(member))
                elif member in self.cold_tier:
                    entries.append(LeaderboardEntry(member, *self.cold_tier[member]))
            entries.sort()
            return entries

    # -- improvement #3: batch ingest ------------------------------------------

    def submit_batch(self, updates: List[Tuple[str, int, int]]) -> List[bool]:
        """Apply a batch of (user_id, increment, timestamp) updates under
        one lock acquisition. Each item faces the same max_increment
        validation as increment_score(); the returned list says which
        items were accepted. A batch larger than max_batch_size is
        rejected whole - nothing applies - and counted (back-pressure)."""
        with self.lock:
            if self.max_batch_size is not None and len(updates) > self.max_batch_size:
                self.batches_rejected += 1
                return [False] * len(updates)
            accepted = []
            for user_id, score_increment, timestamp in updates:
                if self.max_increment is not None and score_increment > self.max_increment:
                    self.suspicious_rejected += 1
                    accepted.append(False)
                    continue
                self._apply_locked(user_id, score_increment, timestamp)
                accepted.append(True)
            return accepted

    # -- test hooks --------------------------------------------------------------

    def hot_size(self) -> int:
        return len(self.user_scores)

    def cold_size(self) -> int:
        return len(self.cold_tier)
