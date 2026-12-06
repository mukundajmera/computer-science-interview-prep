"""
Rate Limiter - V2 Extended

Main rate limiter class supporting pluggable RateLimitAlgorithm strategies.
Simple implementation for single-threaded use.
"""
from typing import Dict, Optional, Union
from rate_limit_config import (
    ClientState, RateLimitAlgorithm, RateLimitConfig, RateLimitResult
)
from token_bucket import TokenBucket


class RateLimiter:
    """Rate limiter with a pluggable algorithm.

    RateLimiter(config) uses a token bucket; RateLimiter(algorithm, config)
    uses the given algorithm.
    """

    def __init__(self, algorithm: Union[RateLimitAlgorithm, RateLimitConfig],
                 config: Optional[RateLimitConfig] = None):
        if config is None:
            if not isinstance(algorithm, RateLimitConfig):
                raise ValueError("A RateLimitConfig is required")
            config = algorithm
            algorithm = TokenBucket(config)
        self._algorithm = algorithm
        self._config = config
        self._client_states: Dict[str, ClientState] = {}

    def allow_request(self, client_key: str) -> RateLimitResult:
        """Check if a request from the given client should be allowed."""
        if not client_key:
            raise ValueError("Client key cannot be null or empty")
        state = self._get_or_create_state(client_key)
        return self._algorithm.try_acquire(state, self._config)

    def get_remaining_requests(self, client_key: str) -> int:
        """Get remaining requests for a client without consuming quota."""
        state = self._client_states.get(client_key)
        if state is None:
            return self._config.max_requests
        return self._algorithm.get_remaining_requests(state, self._config)

    def reset_client(self, client_key: str) -> None:
        """Reset rate limit state for a client."""
        self._client_states.pop(client_key, None)

    def _get_or_create_state(self, client_key: str) -> ClientState:
        if client_key not in self._client_states:
            self._client_states[client_key] = self._algorithm.create_initial_state()
        return self._client_states[client_key]

    @property
    def client_count(self) -> int:
        """Get the number of tracked clients."""
        return len(self._client_states)
