"""Runnable demo of the v2 retry-and-fallback pipeline."""

import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from backoff_policy_v2 import BackoffPolicy  # noqa: E402
from circuit_breaker_config_v2 import CircuitBreakerConfig  # noqa: E402
from circuit_breaker_v2 import CircuitBreaker  # noqa: E402
from clock_v2 import Clock  # noqa: E402
from execution_wrapper_v2 import ExecutionWrapper  # noqa: E402
from fallback_chain_v2 import FallbackChain  # noqa: E402
from sleeper_v2 import recording_sleeper  # noqa: E402


class FakeClock(Clock):
    def __init__(self):
        self.now_ms = 0

    def current_time_millis(self):
        return self.now_ms


def main():
    clock = FakeClock()
    backoff = BackoffPolicy(100, 400, 0.5, lambda: 0.5)

    # A retry counts as a call, so the flaky scenario needs a threshold above its
    # two transient failures or the breaker opens before the third attempt.
    delays = []
    breaker = CircuitBreaker(CircuitBreakerConfig(5, 1000), clock)
    wrapper = ExecutionWrapper(breaker, backoff, recording_sleeper(delays), 5)

    calls = {"count": 0}

    def flaky():
        calls["count"] += 1
        if calls["count"] <= 2:
            raise RuntimeError("transient failure %d" % calls["count"])
        return "ok after %d calls" % calls["count"]

    print("1. flaky action: " + wrapper.execute(flaky))
    print(
        "   attempts=%d delays=%s state=%s consecutiveFailures=%d"
        % (calls["count"], delays, breaker.get_state_name(), breaker.get_consecutive_failure_count())
    )

    delays = []
    always_fails = {"count": 0}
    breaker2 = CircuitBreaker(CircuitBreakerConfig(2, 1000), clock)
    wrapper2 = ExecutionWrapper(breaker2, backoff, recording_sleeper(delays), 5)

    def down():
        always_fails["count"] += 1
        raise RuntimeError("downstream is down")

    chain = FallbackChain([("cache", lambda cause: "cached-value")]).then(
        "default", lambda cause: "static-default"
    )

    print("2. failing action with fallbacks: " + wrapper2.execute(down, chain))
    print(
        "   attempts=%d delays=%s state=%s"
        % (always_fails["count"], delays, breaker2.get_state_name())
    )
    print("3. retry rule: attempt 3 was never made because the breaker opened")

    def broken_cache(cause):
        raise RuntimeError("cache is down too")

    broken_chain = FallbackChain([("cache", broken_cache), ("static", lambda cause: "static-default")])
    print("4. first fallback raises, second answers: " + wrapper2.execute(lambda: "never runs", broken_chain))
    print("   chain names=%s" % broken_chain.names)


if __name__ == "__main__":
    main()
