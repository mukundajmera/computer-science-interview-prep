"""
Rate Limiter - V2 Extended

Configuration, rich results and the algorithm strategy interface.
"""
from abc import ABC, abstractmethod
from dataclasses import dataclass
from typing import Dict


@dataclass
class RateLimitResult:
    """Result of a rate limit check, with retry and algorithm information."""
    allowed: bool
    remaining_requests: int
    reset_time_ms: int
    retry_after_ms: int = 0
    algorithm_used: str = "TokenBucket"

    @property
    def remaining_tokens(self) -> int:
        """Alias kept so v1-style callers still work."""
        return self.remaining_requests

    def get_headers(self) -> Dict[str, str]:
        """Rate limit headers for an HTTP response."""
        headers = {
            "X-RateLimit-Remaining": str(self.remaining_requests),
            "X-RateLimit-Reset": str(self.reset_time_ms // 1000),
        }
        if not self.allowed:
            headers["Retry-After"] = str(self.retry_after_ms // 1000)
        return headers

    def __str__(self) -> str:
        return (f"RateLimitResult(allowed={self.allowed}, remaining={self.remaining_requests}, "
                f"reset_ms={self.reset_time_ms}, retry_after_ms={self.retry_after_ms}, "
                f"algorithm={self.algorithm_used})")


@dataclass
class RateLimitConfig:
    """Configuration for rate limiting."""
    bucket_capacity: int
    refill_rate_per_ms: float
    window_size_ms: int = 1000

    @property
    def max_requests(self) -> int:
        """Maximum requests per window (same as the bucket capacity)."""
        return self.bucket_capacity

    @classmethod
    def per_second(cls, requests_per_second: int) -> 'RateLimitConfig':
        """Create a config for X requests per second."""
        return cls(
            bucket_capacity=requests_per_second,
            refill_rate_per_ms=requests_per_second / 1000.0,
            window_size_ms=1000,
        )

    @classmethod
    def per_minute(cls, requests_per_minute: int) -> 'RateLimitConfig':
        """Create a config for X requests per minute."""
        return cls(
            bucket_capacity=requests_per_minute,
            refill_rate_per_ms=requests_per_minute / 60000.0,
            window_size_ms=60000,
        )


class ClientState(ABC):
    """Base class for per-client algorithm state."""

    @property
    @abstractmethod
    def created_at(self) -> int:
        """When this state was created (ms)."""

    @property
    @abstractmethod
    def memory_usage(self) -> int:
        """Approximate memory usage in bytes."""


class RateLimitAlgorithm(ABC):
    """Strategy interface for rate limiting algorithms."""

    @property
    @abstractmethod
    def algorithm_name(self) -> str:
        """Name of this algorithm."""

    @abstractmethod
    def create_initial_state(self) -> ClientState:
        """Create initial state for a new client."""

    @abstractmethod
    def try_acquire(self, state: ClientState, config: RateLimitConfig) -> RateLimitResult:
        """Try to acquire permission for a request."""

    @abstractmethod
    def get_remaining_requests(self, state: ClientState, config: RateLimitConfig) -> int:
        """Remaining requests without consuming quota."""
