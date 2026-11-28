"""
v3-optimized live video streaming pipeline, on top of the merged v2.

v2's behavior is preserved unchanged: the four v2 classes are re-exported
through v3 subclasses (they carry no new state, so parity is structural)
and the v1/v2 scenarios are re-run against them in the v3 test suite.

Three v3 optimizations, each with dedicated tests:

1. Latency-aware global ingest routing (FOLLOW-UPS.md #3): IngestRouter
   sends each creator to the lowest-latency ingest region that is healthy
   AND has spare session capacity, failing over to the next-nearest when
   the closest region is full or down, so a creator far from the primary
   region never eats avoidable packet loss. Routing is deterministic
   (latency, then region id) and bounded (per-region session counts).

2. SEI-timestamped chat synchronization (PITFALLS.md #3):
   SeiTimestampInjector stamps every segment with the absolute NTP time
   of its first frame at ingest; ChatSynchronizer holds chat messages on
   that same timeline and releases a message only once the viewer's
   video position has passed it, so a viewer with a 5s buffer never sees
   a "future" spoiler. Pending messages are bounded (oldest dropped past
   the bound, counted) so a stalled viewer cannot grow memory without
   limit.

3. Viewer-join token-bucket burst protection (DESIGN.md rate limiting,
   FOLLOW-UPS.md #2 flash crowds): ViewerJoinRateLimiter keeps a token
   bucket per stream (burst capacity + steady refill, injectable clock);
   a join is admitted only with a token, so a raid that takes a stream
   from 1,000 to 500,000 viewers is throttled at the edge instead of
   hammering the origin. Rejected joins are counted.
"""

import os
import sys
import threading
import time
from typing import Callable, Dict, List, Optional

sys.path.insert(0, os.path.abspath(os.path.join(os.path.dirname(__file__), '..', 'v2-extended')))

import live_stream_pipeline_v2 as _v2


# --- v2 parity aliases: no new state, so behavior is identical. ---------


class LiveStreamIngestServer(_v2.LiveStreamIngestServer):
    """v2 parity: thread-safe session tracking."""


class AbrTranscoderLadder(_v2.AbrTranscoderLadder):
    """v2 parity: node failover with time-aligned keyframes."""


class LiveManifestManager(_v2.LiveManifestManager):
    """v2 parity: sliding live window plus full history for VOD."""


class OriginShieldTree(_v2.OriginShieldTree):
    """v2 parity: singleflight collapsing, LRU-bounded tiers, metrics."""


# --- Optimization 1: latency-aware global ingest routing -----------------


class IngestRouter:
    """Routes a creator to the best ingest region (FOLLOW-UPS.md #3).

    The best region is the lowest-latency one that is healthy and has a
    free session slot; ties break on the region id, so every ingest
    gateway makes the same deterministic choice for the same creator. A
    full or unhealthy region fails over to the next-nearest one, which is
    what keeps a South-African creator off a congested Virginia front
    door. Regions marked unhealthy keep their EXISTING sessions (an
    established SRT/RTMP connection is not dropped); only new routes
    avoid them.
    """

    def __init__(self, regions: Dict[str, int],
                 latency_provider: Callable[[str, str], float]):
        # regions: region id -> max concurrent ingest sessions.
        self._capacity = dict(regions)
        self._latency = latency_provider
        self._assignments: Dict[str, str] = {}  # stream_id -> region
        self._region_load: Dict[str, int] = {r: 0 for r in regions}
        self._unhealthy = set()
        self._lock = threading.Lock()

    def route(self, creator_id: str, stream_id: str) -> str:
        """Pick and reserve a region for this stream; returns the region."""
        with self._lock:
            if stream_id in self._assignments:
                raise ValueError("stream {} already routed".format(stream_id))
            candidates = [
                r for r in self._capacity
                if r not in self._unhealthy and self._region_load[r] < self._capacity[r]
            ]
            if not candidates:
                raise RuntimeError(
                    "NoIngestRegionAvailable: every region is full or unhealthy")
            best = min(candidates, key=lambda r: (self._latency(creator_id, r), r))
            self._assignments[stream_id] = best
            self._region_load[best] += 1
            return best

    def release(self, stream_id: str) -> bool:
        """Free the stream's slot when the broadcast ends."""
        with self._lock:
            region = self._assignments.pop(stream_id, None)
            if region is None:
                return False
            self._region_load[region] -= 1
            return True

    def mark_unhealthy(self, region: str):
        with self._lock:
            self._unhealthy.add(region)

    def mark_healthy(self, region: str):
        with self._lock:
            self._unhealthy.discard(region)

    def region_load(self, region: str) -> int:
        with self._lock:
            return self._region_load[region]


# --- Optimization 2: SEI-timestamped chat synchronization ----------------


class SeiTimestampInjector:
    """Stamps segments with absolute NTP time at ingest (PITFALLS.md #3).

    The stamp rides inside the video (an SEI NAL unit in the real
    pipeline), so every player's renderer and the chat UI share one
    timeline no matter how large each viewer's buffer is.
    """

    def __init__(self, stream_start_ntp: float, segment_duration_seconds: float = 2.0):
        self.stream_start_ntp = stream_start_ntp
        self.segment_duration_seconds = segment_duration_seconds

    def stamp_segment(self, segment_id: int) -> float:
        """Absolute NTP timestamp of the segment's first frame."""
        return self.stream_start_ntp + segment_id * self.segment_duration_seconds


class ChatSynchronizer:
    """Delays chat rendering until the viewer's video catches up.

    Messages are posted on the same NTP timeline the SEI stamps provide.
    `renderable(video_position)` returns exactly the pending messages at
    or behind the viewer's current video position, in timestamp order
    (arrival order within a timestamp), each returned exactly once - a
    viewer with a bigger buffer sees the same chat as everyone else, just
    later, and never a spoiler "from the future". Pending messages are
    bounded: past `max_pending` the oldest are dropped and counted, so a
    viewer who pauses for an hour cannot grow memory without limit.
    Use ONE synchronizer per viewer/player: renderable() consumes, so a
    shared instance would release messages on another viewer's position.
    """

    def __init__(self, max_pending: int = 10000):
        self.max_pending = max_pending
        self._pending: List = []  # (ntp_ts, arrival_seq, text)
        self._seq = 0
        self.dropped_count = 0
        self._lock = threading.Lock()

    def post(self, ntp_ts: float, text: str):
        with self._lock:
            self._pending.append((ntp_ts, self._seq, text))
            self._seq += 1
            # The list is arrival-ordered, so pop(0) drops the oldest.
            while len(self._pending) > self.max_pending:
                self._pending.pop(0)
                self.dropped_count += 1

    def renderable(self, video_position: float) -> List[str]:
        with self._lock:
            ready = [m for m in self._pending if m[0] <= video_position]
            self._pending = [m for m in self._pending if m[0] > video_position]
            ready.sort()
            return [text for _, _, text in ready]

    @property
    def pending_count(self) -> int:
        with self._lock:
            return len(self._pending)


# --- Optimization 3: viewer-join token-bucket burst protection ----------


class ViewerJoinRateLimiter:
    """Per-stream token bucket on viewer joins (DESIGN.md rate limiting).

    Each stream gets `burst_capacity` tokens refilling at
    `refill_per_second`; a join consumes one token and is rejected
    (counted) when the bucket is empty. A raid is therefore absorbed as a
    bounded burst at the edge while the steady join rate is capped, which
    is what keeps 500,000 arriving viewers from stampeding the origin
    before caches are warm (FOLLOW-UPS.md #2). The clock is injectable so
    tests are deterministic. The bucket map NEVER exceeds
    `max_tracked_streams`: eviction first drops buckets whose PROJECTED
    tokens (stored + elapsed * rate) have refilled to full - a full
    bucket is equivalent to no bucket - and when none qualify (a spray
    raid with slow refill keeps every bucket partially drained) it evicts
    the least-recently-used bucket instead. The LRU fallback resets one
    active stream's burst allowance: that is the documented trade-off for
    a hard memory bound, and the limiter still throttles every stream
    that matters (the ones joining right now).
    """

    def __init__(self, burst_capacity: int, refill_per_second: float,
                 clock: Callable[[], float] = time.monotonic,
                 max_tracked_streams: int = 100000):
        if burst_capacity < 1:
            raise ValueError("burst_capacity must be >= 1")
        if refill_per_second <= 0:
            raise ValueError("refill_per_second must be > 0")
        self.burst_capacity = burst_capacity
        self.refill_per_second = refill_per_second
        self._clock = clock
        self.max_tracked_streams = max_tracked_streams
        self._buckets: Dict[str, List[float]] = {}  # stream_id -> [tokens, last_refill]
        self.rejected_joins = 0
        self._lock = threading.Lock()

    def _bucket(self, stream_id: str, now: float) -> List[float]:
        bucket = self._buckets.get(stream_id)
        if bucket is None:
            if len(self._buckets) >= self.max_tracked_streams:
                self._evict_one(now)
            bucket = [float(self.burst_capacity), now]
            self._buckets[stream_id] = bucket
        return bucket

    def _evict_one(self, now: float):
        """Make room for one bucket; the map never exceeds the bound.

        Projected-full buckets (stored + elapsed * rate >= capacity) are
        equivalent to no bucket, so they go first - an idle bucket
        refills with time, so the projection must include elapsed time,
        not just the stored level. When every bucket is still partially
        drained (a spray raid with a slow refill), the least-recently-used
        bucket is evicted instead; its burst allowance resets, the
        documented trade-off for a hard bound.
        """
        for s, b in self._buckets.items():
            if (b[0] + max(0.0, now - b[1]) * self.refill_per_second
                    >= self.burst_capacity):
                del self._buckets[s]
                return
        lru = min(self._buckets, key=lambda s: self._buckets[s][1])
        del self._buckets[lru]

    def try_join(self, stream_id: str) -> bool:
        with self._lock:
            now = self._clock()
            bucket = self._bucket(stream_id, now)
            elapsed = max(0.0, now - bucket[1])
            bucket[0] = min(float(self.burst_capacity),
                            bucket[0] + elapsed * self.refill_per_second)
            bucket[1] = now
            if bucket[0] >= 1.0:
                bucket[0] -= 1.0
                return True
            self.rejected_joins += 1
            return False

    def tracked_streams(self) -> int:
        """Buckets currently held (test/observability hook for the bound)."""
        with self._lock:
            return len(self._buckets)

    def tokens(self, stream_id: str) -> float:
        """Current token level for a stream (test/observability hook)."""
        with self._lock:
            bucket = self._buckets.get(stream_id)
            if bucket is None:
                return float(self.burst_capacity)
            now = self._clock()
            elapsed = max(0.0, now - bucket[1])
            return min(float(self.burst_capacity),
                       bucket[0] + elapsed * self.refill_per_second)
