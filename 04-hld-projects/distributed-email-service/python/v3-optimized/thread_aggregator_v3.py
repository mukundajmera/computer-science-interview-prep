"""v3-optimized thread aggregator.

No threading changes over v2: v2's order-independent RFC 5322 threading
(Message-ID / In-Reply-To / References with a cycle guard) already answers
PITFALLS #5, so v3 reuses it as-is. The v3 optimizations live in
email_service_v3.py (partitioned search, notifications, body offload).
"""

from thread_aggregator_v2 import ThreadAggregator as _ThreadAggregatorV2


class ThreadAggregator(_ThreadAggregatorV2):
    """v3: identical behavior to v2 (inherited)."""

    pass
