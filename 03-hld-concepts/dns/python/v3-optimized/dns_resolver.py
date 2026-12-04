"""DNS resolver with a cache, round-robin answers, negative caching and health-aware failover.

v2 remembers a miss for `negative_ttl_seconds`, so repeated lookups of a missing
name stop reaching the records until the miss expires. v3 adds failover:
`mark_unhealthy(domain, ip)` takes an address out of rotation, drops a cached
answer that points at it, and `mark_healthy` puts it back. When every address
of a name is unhealthy the answer is None. The clock is a parameter so tests
can move time without sleeping.
"""

from dataclasses import dataclass
from typing import Callable, Dict, List, Optional
import time


@dataclass
class CacheEntry:
    ip: str
    expires_at: float


class DnsResolver:
    def __init__(self, records: Dict[str, List[str]], negative_ttl_seconds: float = 30,
                 clock: Callable[[], float] = time.time):
        if not records:
            raise ValueError("records cannot be empty")
        if isinstance(negative_ttl_seconds, bool) or negative_ttl_seconds < 0:
            raise ValueError("negative_ttl_seconds must be >= 0")
        self._records = records
        self._negative_ttl_seconds = negative_ttl_seconds
        self._clock = clock
        self._cache: Dict[str, CacheEntry] = {}
        self._negative: Dict[str, float] = {}
        self._indices: Dict[str, int] = {}
        self._unhealthy: Dict[str, set] = {}

    def mark_unhealthy(self, domain: str, ip: str) -> None:
        """Take one address out of rotation and drop a cached answer that uses it."""
        self._unhealthy.setdefault(domain, set()).add(ip)
        cached = self._cache.get(domain)
        if cached and cached.ip == ip:
            del self._cache[domain]

    def mark_healthy(self, domain: str, ip: str) -> None:
        """Put an address back into rotation."""
        self._unhealthy.get(domain, set()).discard(ip)

    def resolve(self, domain: str, ttl_seconds: int = 60) -> Optional[str]:
        now = self._clock()
        cached = self._cache.get(domain)
        if cached and cached.expires_at > now:
            return cached.ip

        missing_until = self._negative.get(domain)
        if missing_until is not None and missing_until > now:
            return None

        addresses = self._records.get(domain)
        if not addresses:
            self._negative[domain] = now + self._negative_ttl_seconds
            return None

        self._negative.pop(domain, None)
        down = self._unhealthy.get(domain, set())
        healthy = [a for a in addresses if a not in down]
        if not healthy:
            return None
        idx = self._indices.get(domain, 0)
        ip = healthy[idx % len(healthy)]
        self._indices[domain] = idx + 1
        self._cache[domain] = CacheEntry(ip=ip, expires_at=now + ttl_seconds)
        return ip


if __name__ == "__main__":
    resolver = DnsResolver({"api.example.com": ["10.0.0.1", "10.0.0.2"]}, negative_ttl_seconds=5)
    print(resolver.resolve("api.example.com", ttl_seconds=1))
    print(resolver.resolve("missing.example.com"))
    print(resolver.resolve("missing.example.com"))
    resolver.mark_unhealthy("api.example.com", "10.0.0.1")
    print(resolver.resolve("api.example.com", ttl_seconds=1))
