"""ExponentialBackoffPolicy for job-scheduler (v2-extended)."""

from retry_policy import RetryPolicy


class ExponentialBackoffPolicy(RetryPolicy):
    """Retry policy using capped exponential backoff."""

    def __init__(
        self,
        max_retries: int = 3,
        base_delay_ms: int = 100,
        multiplier: float = 2.0,
        max_delay_ms: int = 30000,
    ) -> None:
        if max_retries < 0:
            raise ValueError("max_retries must be non-negative")
        if base_delay_ms < 0:
            raise ValueError("base_delay_ms must be non-negative")
        if multiplier < 1.0:
            raise ValueError("multiplier must be >= 1.0")
        if max_delay_ms < base_delay_ms:
            raise ValueError("max_delay_ms must be >= base_delay_ms")
        self.max_retries = max_retries
        self.base_delay_ms = base_delay_ms
        self.multiplier = multiplier
        self.max_delay_ms = max_delay_ms

    def should_retry(self, attempt: int) -> bool:
        return attempt <= self.max_retries

    def next_delay_ms(self, attempt: int) -> int:
        if attempt <= 0:
            return 0
        delay = int(self.base_delay_ms * (self.multiplier ** (attempt - 1)))
        return min(delay, self.max_delay_ms)

    def describe(self) -> str:
        return (
            f"ExponentialBackoffPolicy:max_retries={self.max_retries},"
            f"base_delay_ms={self.base_delay_ms}"
        )
