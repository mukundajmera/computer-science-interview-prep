"""Immutable configuration for the Circuit Breaker Engine."""

from dataclasses import dataclass


@dataclass(frozen=True)
class CircuitBreakerConfig:
    """Validated, immutable circuit breaker settings.

    Attributes:
        failure_threshold: Consecutive failures required to open the circuit (>= 1).
        reset_timeout_ms: Milliseconds in OPEN before moving to HALF-OPEN (>= 1).
        permitted_calls_in_half_open: Maximum probe calls allowed in HALF-OPEN (>= 1).
    """

    failure_threshold: int
    reset_timeout_ms: int
    permitted_calls_in_half_open: int = 1

    def __post_init__(self) -> None:
        if self.failure_threshold < 1:
            raise ValueError("failure_threshold must be >= 1")
        if self.reset_timeout_ms < 1:
            raise ValueError("reset_timeout_ms must be >= 1")
        if self.permitted_calls_in_half_open < 1:
            raise ValueError("permitted_calls_in_half_open must be >= 1")
