"""Runnable demo of the v3 bulkhead-and-registry pipeline."""

import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from backoff_policy_v3 import BackoffPolicy  # noqa: E402
from bulkhead_v3 import Bulkhead, BulkheadFullError  # noqa: E402
from circuit_breaker_config_v3 import CircuitBreakerConfig  # noqa: E402
from circuit_breaker_listener_v3 import CircuitBreakerListener  # noqa: E402
from circuit_breaker_registry_v3 import CircuitBreakerRegistry  # noqa: E402
from clock_v3 import Clock  # noqa: E402
from execution_wrapper_v3 import ExecutionWrapper  # noqa: E402
from sleeper_v3 import no_sleeper  # noqa: E402


class FakeClock(Clock):
    def __init__(self):
        self.now_ms = 0

    def current_time_millis(self):
        return self.now_ms


def main():
    clock = FakeClock()
    registry = CircuitBreakerRegistry(CircuitBreakerConfig(2, 1000), clock)

    events = []
    registry.add_listener(
        CircuitBreakerListener.of(lambda name, from_state, to_state: events.append(
            "%s: %s -> %s" % (name, from_state, to_state)
        ))
    )

    payments = registry.get("payments")
    search = registry.get("search")
    print("1. same name, same breaker: %s" % (registry.get("payments") is payments))
    print("   registered names: %s" % registry.names)

    bulkhead = Bulkhead(1)
    wrapper = ExecutionWrapper(search, BackoffPolicy.of(10, 40), no_sleeper(), 3, bulkhead)

    def down():
        raise RuntimeError("payments downstream is down")

    for _ in range(2):
        try:
            payments.execute(down)
        except Exception:
            pass  # expected: the breaker counts the failure

    print(
        "2. payments after two failures: %s, search untouched: %s"
        % (payments.get_state_name(), search.get_state_name())
    )

    clock.now_ms += 1000
    print("3. after the reset timeout, payments is: %s" % payments.get_state_name())
    print("   listener events: %s" % events)

    print("4. bulkhead holds one slot; taking it manually")
    held = bulkhead.try_acquire()
    try:
        wrapper.execute(lambda: "should not run")
    except BulkheadFullError as rejected:
        print("   rejected fast: %s" % rejected)
    finally:
        if held:
            bulkhead.release()
    print(
        "5. rejection counted separately: rejected=%d search state=%s search failures=%d"
        % (bulkhead.rejected_count, search.get_state_name(), search.get_consecutive_failure_count())
    )

    print("6. slot is free again: %s" % wrapper.execute(lambda: "ok"))
    print("   registry snapshot: %s" % registry.states)


if __name__ == "__main__":
    main()
