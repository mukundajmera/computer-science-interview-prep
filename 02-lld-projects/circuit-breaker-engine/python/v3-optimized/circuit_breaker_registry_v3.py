"""Named registry of circuit breakers with state-change listeners."""

import threading
from typing import Dict, List, Optional

from circuit_breaker_listener_v3 import CircuitBreakerListener
from circuit_breaker_v3 import CircuitBreaker
from circuit_breaker_config_v3 import CircuitBreakerConfig
from clock_v3 import Clock


class CircuitBreakerRegistry:
    """Keeps one isolated breaker per dependency name.

    One breaker for a whole service is wrong in both directions: a broken search
    endpoint opens the breaker that also guards payments, and a healthy payments
    path keeps resetting the failure count that search needs. The unit of
    protection is a dependency, so the registry is keyed by name and every name
    gets its own breaker and its own state.

    Names are created on first use, so callers do not need a startup wiring step,
    and two threads asking for the same name get the same breaker.

    Listeners are registered on the registry, not on each breaker, and receive
    every transition from every breaker it created, tagged with the breaker name.
    A listener added after a breaker exists still receives that breaker's later
    transitions, because the registry fans out through a stable hook that reads the
    current listener list.

    Time Complexity: O(1) average per ``get``.
    Space Complexity: O(B) for B named breakers.
    """

    def __init__(self, config: CircuitBreakerConfig, clock: Clock) -> None:
        if config is None:
            raise ValueError("config must not be None")
        if clock is None:
            raise ValueError("clock must not be None")
        self._config = config
        self._clock = clock
        self._breakers: Dict[str, CircuitBreaker] = {}
        self._listeners: List[CircuitBreakerListener] = []
        self._lock = threading.Lock()

    def get(self, name: str) -> CircuitBreaker:
        """Return the breaker for ``name``, creating it on first use."""
        if name is None or not str(name).strip():
            raise ValueError("breaker name must not be empty")
        key = str(name).strip()
        with self._lock:
            breaker = self._breakers.get(key)
            if breaker is None:
                breaker = CircuitBreaker(
                    self._config, self._clock, name=key, listener=self._hook()
                )
                self._breakers[key] = breaker
            return breaker

    def _hook(self) -> CircuitBreakerListener:
        return CircuitBreakerListener.of(self._publish)

    def contains(self, name: str) -> bool:
        with self._lock:
            return name is not None and str(name).strip() in self._breakers

    @property
    def names(self) -> List[str]:
        with self._lock:
            return list(self._breakers.keys())

    @property
    def states(self) -> Dict[str, str]:
        with self._lock:
            breakers = list(self._breakers.items())
        return {name: breaker.get_state_name() for name, breaker in breakers}

    def add_listener(self, listener: CircuitBreakerListener) -> None:
        """Register a listener for every breaker in this registry."""
        if listener is None:
            raise ValueError("listener must not be None")
        with self._lock:
            self._listeners.append(listener)

    def remove_listener(self, listener: CircuitBreakerListener) -> None:
        """Remove a previously added listener; later transitions skip it."""
        with self._lock:
            if listener in self._listeners:
                self._listeners.remove(listener)

    @property
    def listener_count(self) -> int:
        with self._lock:
            return len(self._listeners)

    def clear(self) -> None:
        """Remove every breaker. Listeners stay registered."""
        with self._lock:
            self._breakers.clear()

    def _publish(self, breaker_name: str, from_state: str, to_state: str) -> None:
        with self._lock:
            listeners = list(self._listeners)
        for listener in listeners:
            try:
                listener.on_state_change(breaker_name, from_state, to_state)
            except Exception:
                # One broken observer must not stop the others, or the call path.
                pass
