"""RetryPolicy for payment-system (v2-extended)."""


class RetryPolicy:
    """Governs transient gateway error retries with exponential backoff."""

    def __init__(
        self,
        max_retries: int = 2,
        base_delay_ms: int = 100,
        multiplier: float = 2.0,
    ) -> None:
        if max_retries < 0:
            raise ValueError("max_retries must be non-negative")
        if base_delay_ms < 0:
            raise ValueError("base_delay_ms must be non-negative")
        if multiplier < 1.0:
            raise ValueError("multiplier must be >= 1.0")
        self.max_retries = max_retries
        self.base_delay_ms = base_delay_ms
        self.multiplier = multiplier

    def should_retry(self, attempt: int, transient: bool = True) -> bool:
        return transient and attempt <= self.max_retries

    def next_delay_ms(self, attempt: int) -> int:
        if attempt <= 0:
            return 0
        return int(self.base_delay_ms * (self.multiplier ** (attempt - 1)))

    def describe(self) -> str:
        return f"RetryPolicy:max_retries={self.max_retries},base_delay_ms={self.base_delay_ms}"
