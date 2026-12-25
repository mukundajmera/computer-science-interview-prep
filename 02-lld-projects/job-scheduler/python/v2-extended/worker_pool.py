"""WorkerPool for job-scheduler (v2-extended)."""

from concurrent.futures import Future, ThreadPoolExecutor
from typing import Any, Callable


class WorkerPool:
    """Bounded worker pool for executing due jobs concurrently."""

    def __init__(self, max_workers: int = 4) -> None:
        if max_workers <= 0:
            raise ValueError("max_workers must be positive")
        self.max_workers = max_workers
        self._executor = ThreadPoolExecutor(max_workers=max_workers)
        self._shutdown = False

    def submit(self, fn: Callable[[], Any]) -> Future:
        if self._shutdown:
            raise RuntimeError("WorkerPool is shut down")
        return self._executor.submit(fn)

    def shutdown(self, wait: bool = True) -> None:
        self._shutdown = True
        self._executor.shutdown(wait=wait)

    def describe(self) -> str:
        return f"WorkerPool:max_workers={self.max_workers},shutdown={self._shutdown}"
