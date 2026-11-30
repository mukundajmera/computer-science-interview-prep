"""Distributed cache v1: public interface plus the in-memory core.

A cache node with LRU eviction and TTL, a consistent-hash router (MD5
ring with virtual nodes, per the project DESIGN.md reference), and a
cluster that writes to the primary plus replicas and reads with replica
fallback. Behaves exactly like the Java v1.
"""
import bisect
import hashlib
import threading
import time
from typing import Callable, Dict, List, Optional, Protocol


class CacheService(Protocol):
    def set(self, key: str, value: str, ttl_seconds: int) -> None: ...
    def get(self, key: str) -> Optional[str]: ...
    def delete(self, key: str) -> bool: ...


class _Entry:
    __slots__ = ("value", "expires_at_ms")

    def __init__(self, value: str, expires_at_ms: float) -> None:
        self.value = value
        self.expires_at_ms = expires_at_ms

    def expired(self, now_ms: float) -> bool:
        return now_ms >= self.expires_at_ms


_NEVER = float("inf")


class CacheNode:
    """A single cache node: bounded in-memory store with LRU eviction
    and per-entry TTL. ttl_seconds <= 0 means the entry never expires."""

    def __init__(self, capacity: int,
                 clock_ms: Optional[Callable[[], float]] = None) -> None:
        if capacity <= 0:
            raise ValueError("capacity must be positive")
        self._capacity = capacity
        self._clock_ms = clock_ms or (lambda: time.time() * 1000.0)
        self._store: Dict[str, _Entry] = {}  # insertion order = LRU order
        self._lock = threading.Lock()

    def set(self, key: str, value: str, ttl_seconds: int) -> None:
        expires_at = (_NEVER if ttl_seconds <= 0
                      else self._clock_ms() + ttl_seconds * 1000.0)
        with self._lock:
            self._store.pop(key, None)
            self._store[key] = _Entry(value, expires_at)
            while len(self._store) > self._capacity:
                eldest = next(iter(self._store))
                del self._store[eldest]

    def get(self, key: str) -> Optional[str]:
        with self._lock:
            entry = self._store.get(key)
            if entry is None:
                return None
            if entry.expired(self._clock_ms()):
                del self._store[key]
                return None
            # Touch: re-insert at the end so the eldest stays first.
            self._store[key] = self._store.pop(key)
            return entry.value

    def delete(self, key: str) -> bool:
        with self._lock:
            return self._store.pop(key, None) is not None

    def size(self) -> int:
        with self._lock:
            return len(self._store)


class ConsistentHashRouter:
    """MD5 consistent-hash ring with virtual nodes, per DESIGN.md."""

    def __init__(self, vnodes: int) -> None:
        if vnodes <= 0:
            raise ValueError("vnodes must be positive")
        self.vnodes = vnodes
        self._keys: List[int] = []
        self._nodes: Dict[int, str] = {}

    @staticmethod
    def _hash(value: str) -> int:
        digest = hashlib.md5(value.encode("utf-8")).digest()
        return int.from_bytes(digest[:4], byteorder="little", signed=True)

    def add_node(self, node: str) -> None:
        for i in range(self.vnodes):
            point = self._hash(f"{node}#{i}")
            if point not in self._nodes:
                bisect.insort(self._keys, point)
                self._nodes[point] = node

    def remove_node(self, node: str) -> None:
        points = [p for p, n in self._nodes.items() if n == node]
        for point in points:
            del self._nodes[point]
            idx = bisect.bisect_left(self._keys, point)
            if idx < len(self._keys) and self._keys[idx] == point:
                self._keys.pop(idx)

    def route(self, key: str) -> Optional[str]:
        nodes = self.route_with_replicas(key, 1)
        return nodes[0] if nodes else None

    def route_with_replicas(self, key: str, replication_factor: int) -> List[str]:
        """Primary first, then the next distinct physical nodes walking the
        ring clockwise (the replica read path), capped at replication_factor."""
        nodes: List[str] = []
        if not self._keys or replication_factor <= 0:
            return nodes
        hash_key = self._hash(key)
        start = bisect.bisect_left(self._keys, hash_key)
        ordered = self._keys[start:] + self._keys[:start]
        for point in ordered:
            node = self._nodes[point]
            if node not in nodes:
                nodes.append(node)
                if len(nodes) == replication_factor:
                    break
        return nodes

    def ring_size(self) -> int:
        return len(self._keys)


class InMemoryCacheCluster:
    """In-memory v1 cluster: consistent-hash routing over cache nodes.
    Writes go to the primary and its R-1 ring successors synchronously
    (v2 makes replication asynchronous); reads try the primary first and
    fall back to the replicas in ring order (the replica read path).
    Deletes propagate to every replica."""

    def __init__(self, node_ids: List[str], replication_factor: int,
                 capacity_per_node: int, vnodes: int) -> None:
        if not node_ids:
            raise ValueError("at least one node is required")
        if not 1 <= replication_factor <= len(node_ids):
            raise ValueError(
                "replication factor must be between 1 and the node count")
        self._replication_factor = replication_factor
        self._router = ConsistentHashRouter(vnodes)
        self._nodes: Dict[str, CacheNode] = {}
        for node_id in node_ids:
            self._nodes[node_id] = CacheNode(capacity_per_node)
            self._router.add_node(node_id)

    def _replica_nodes(self, key: str) -> List[CacheNode]:
        return [self._nodes[node_id] for node_id
                in self._router.route_with_replicas(key, self._replication_factor)]

    def nodes_for(self, key: str) -> List[str]:
        """Node ids responsible for a key, primary first (test aid)."""
        return self._router.route_with_replicas(key, self._replication_factor)

    def node(self, node_id: str) -> CacheNode:
        """Direct access to a physical node (used by tests to simulate failures)."""
        return self._nodes[node_id]

    def set(self, key: str, value: str, ttl_seconds: int) -> None:
        for node in self._replica_nodes(key):
            node.set(key, value, ttl_seconds)

    def get(self, key: str) -> Optional[str]:
        for node in self._replica_nodes(key):
            value = node.get(key)
            if value is not None:
                return value
        return None

    def delete(self, key: str) -> bool:
        removed = False
        for node in self._replica_nodes(key):
            removed = node.delete(key) or removed
        return removed
