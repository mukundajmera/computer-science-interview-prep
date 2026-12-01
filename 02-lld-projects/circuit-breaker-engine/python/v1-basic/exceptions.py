"""Custom exceptions for the Circuit Breaker Engine."""


class CircuitBreakerOpenException(Exception):
    """Raised when a call is rejected because the circuit is OPEN or out of HALF-OPEN permits."""
