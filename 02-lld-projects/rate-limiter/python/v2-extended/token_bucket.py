"""
Rate Limiter - V2 Extended

Token Bucket algorithm - core implementation.
Tokens are added at a constant rate and consumed by requests.
"""
import time
from typing import Optional
from rate_limit_config import (
    ClientState, RateLimitAlgorithm, RateLimitConfig, RateLimitResult
)


class TokenBucketState(ClientState):
    """State for a single client's token bucket."""

    def __init__(self, initial_tokens: float):
        now = int(time.time() * 1000)
        self.tokens = initial_tokens
        self.last_refill_time_ms = now
        self._created_at = now

    @property
    def created_at(self) -> int:
        return self._created_at

    @property
    def memory_usage(self) -> int:
        return 48


class TokenBucket(RateLimitAlgorithm):
    """
    Token Bucket rate limiting algorithm.

    Properties:
    - Allows burst up to bucket capacity
    - Smooth rate limiting over time
    - O(1) time and space per operation
    """

    ALGORITHM_NAME = "TokenBucket"

    def __init__(self, config: Optional[RateLimitConfig] = None):
        self.config = config

    @property
    def algorithm_name(self) -> str:
        return self.ALGORITHM_NAME

    def create_initial_state(self) -> TokenBucketState:
        """Create initial state for a new client (full bucket when a default config is known)."""
        initial = self.config.bucket_capacity if self.config is not None else -1.0
        return TokenBucketState(initial)

    def _refill_tokens(self, state: TokenBucketState, config: RateLimitConfig,
                       current_time_ms: int) -> None:
        """Refill tokens based on elapsed time."""
        if state.tokens < 0:
            # State created without a config: start with a full bucket.
            state.tokens = config.bucket_capacity
            state.last_refill_time_ms = current_time_ms
            return
        elapsed_ms = current_time_ms - state.last_refill_time_ms
        if elapsed_ms > 0:
            tokens_to_add = elapsed_ms * config.refill_rate_per_ms
            state.tokens = min(config.bucket_capacity, state.tokens + tokens_to_add)
            state.last_refill_time_ms = current_time_ms

    def try_acquire(self, state: ClientState, config: Optional[RateLimitConfig] = None) -> RateLimitResult:
        """Try to acquire a token for a request."""
        config = config if config is not None else self.config
        current_time_ms = int(time.time() * 1000)
        self._refill_tokens(state, config, current_time_ms)

        if state.tokens >= 1.0:
            state.tokens -= 1.0
            return RateLimitResult(
                allowed=True,
                remaining_requests=int(state.tokens),
                reset_time_ms=self._calculate_reset_time(config, current_time_ms),
                retry_after_ms=0,
                algorithm_used=self.ALGORITHM_NAME,
            )
        wait_time_ms = int((1.0 - state.tokens) / config.refill_rate_per_ms)
        return RateLimitResult(
            allowed=False,
            remaining_requests=0,
            reset_time_ms=current_time_ms + wait_time_ms,
            retry_after_ms=wait_time_ms,
            algorithm_used=self.ALGORITHM_NAME,
        )

    def get_remaining_requests(self, state: ClientState, config: Optional[RateLimitConfig] = None) -> int:
        """Remaining tokens without consuming."""
        config = config if config is not None else self.config
        self._refill_tokens(state, config, int(time.time() * 1000))
        return int(state.tokens)

    def get_remaining_tokens(self, state: ClientState) -> int:
        """v1-style name for get_remaining_requests with the default config."""
        return self.get_remaining_requests(state, self.config)

    def _calculate_reset_time(self, config: RateLimitConfig, current_time_ms: int) -> int:
        """When the bucket would be full."""
        return current_time_ms + int(config.bucket_capacity / config.refill_rate_per_ms)
