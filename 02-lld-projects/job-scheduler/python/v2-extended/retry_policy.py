"""RetryPolicy interface for job-scheduler (v2-extended)."""

from abc import ABC, abstractmethod


class RetryPolicy(ABC):
    """Policy governing whether and when a failed job should be retried."""

    @abstractmethod
    def should_retry(self, attempt: int) -> bool:
        """Return True if a job that has failed `attempt` times should retry."""

    @abstractmethod
    def next_delay_ms(self, attempt: int) -> int:
        """Return backoff delay in ms before the next retry."""

    def describe(self) -> str:
        return f"RetryPolicy:{self.__class__.__name__}"
