"""Resilience pipeline: breaker admission per attempt, backoff between attempts, fallback chain."""

from typing import Callable, Optional, TypeVar

from backoff_policy_v3 import BackoffPolicy
from bulkhead_v3 import Bulkhead, BulkheadFullError
from circuit_breaker_v3 import CircuitBreaker
from exceptions_v3 import CircuitBreakerOpenException
from fallback_chain_v3 import FallbackChain
from sleeper_v3 import Sleeper, no_sleeper

T = TypeVar("T")


class ExecutionWrapper:
    """Runs an action with retries and a fallback chain.

    Execution order for one call:

    1. The first attempt goes through ``CircuitBreaker.execute``, so an OPEN
       breaker rejects it immediately and nothing is retried.
    2. After a failed attempt the wrapper checks the breaker before waiting: if
       the failure opened it, the loop stops instead of sleeping into another
       rejection. A retry must never be spent on an OPEN breaker.
    3. Otherwise it waits ``BackoffPolicy.delay_ms`` through the injected sleeper
       and tries again, up to ``max_attempts``.
    4. If every attempt fails, or the breaker opens mid-run, the fallback chain
       runs and its first answer is returned. With no chain, the last failure is
       raised, which is the ``CircuitBreakerOpenException`` when the breaker was
       the reason the loop stopped.

    Difference from v1 worth knowing before you use it: v1 recorded one breaker
    failure for the whole retry run, because the retries happened inside a single
    ``breaker.execute`` call. v2 records every attempt, because each attempt is a
    real call to the downstream service. Retries therefore count toward the
    breaker's threshold, and a retry storm can trip the breaker, which is the
    behaviour you want: it is the breaker's job to stop a storm.

    Time Complexity: O(attempts) wrapper overhead plus the delays it takes.
    Space Complexity: O(1).
    """

    def __init__(
        self,
        circuit_breaker: CircuitBreaker,
        backoff_policy: Optional[BackoffPolicy] = None,
        sleeper: Optional[Sleeper] = None,
        max_attempts: int = 1,
        bulkhead: Optional[Bulkhead] = None,
    ) -> None:
        if circuit_breaker is None:
            raise ValueError("circuit_breaker must not be None")
        if max_attempts < 1:
            raise ValueError("max_attempts must be >= 1")
        self._circuit_breaker = circuit_breaker
        self._backoff_policy = backoff_policy if backoff_policy is not None else BackoffPolicy.of(1, 1)
        self._sleeper = sleeper if sleeper is not None else no_sleeper()
        self._max_attempts = int(max_attempts)
        self._bulkhead = bulkhead

    def execute(
        self,
        action: Callable[[], T],
        chain: Optional[FallbackChain[T]] = None,
    ) -> T:
        """Run ``action`` with retries, then the fallback chain when the attempts fail."""
        if action is None:
            raise ValueError("action must not be None")
        fallbacks = chain if chain is not None else FallbackChain.empty()

        last_failure = None  # type: Optional[BaseException]
        for attempt in range(1, self._max_attempts + 1):
            if attempt > 1:
                if self._circuit_breaker.get_state_name() == "OPEN":
                    last_failure = CircuitBreakerOpenException(
                        "Circuit breaker is OPEN after attempt {0}; not retrying".format(attempt - 1)
                    )
                    break
                self._sleeper(self._backoff_policy.delay_ms(attempt - 1))
            slot_held = False
            if self._bulkhead is not None:
                if not self._bulkhead.try_acquire():
                    # Rejected without reaching the dependency: fail fast rather
                    # than retry into a bulkhead that is still full.
                    last_failure = BulkheadFullError(
                        "bulkhead full for {0} ({1} concurrent calls)".format(
                            self._circuit_breaker.name, self._bulkhead.max_concurrent
                        ),
                        self._bulkhead.max_concurrent,
                    )
                    break
                slot_held = True
            try:
                return self._circuit_breaker.execute(action)
            except CircuitBreakerOpenException as open_error:
                last_failure = open_error
                break
            except Exception as failure:
                last_failure = failure
            finally:
                if slot_held:
                    self._bulkhead.release()

        if not fallbacks:
            if last_failure is None:
                raise RuntimeError("action never ran")
            raise last_failure
        return fallbacks.execute(last_failure)

    @property
    def circuit_breaker(self) -> CircuitBreaker:
        return self._circuit_breaker

    @property
    def backoff_policy(self) -> BackoffPolicy:
        return self._backoff_policy

    @property
    def max_attempts(self) -> int:
        return self._max_attempts

    @property
    def bulkhead(self) -> Optional[Bulkhead]:
        return self._bulkhead
