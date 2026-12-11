"""Pause between retry attempts, injected so tests never wait."""

import time
from typing import Callable, List, Optional

Sleeper = Callable[[int], None]


def thread_sleeper() -> Sleeper:
    """Return a sleeper that really waits on the calling thread."""

    def sleep(millis: int) -> None:
        time.sleep(millis / 1000.0)

    return sleep


def no_sleeper() -> Sleeper:
    """Return a sleeper that returns at once and records nothing."""

    def sleep(millis: int) -> None:
        return None

    return sleep


def recording_sleeper(sink: List[int]) -> Sleeper:
    """Return a sleeper that records each requested delay in ``sink`` and returns at once."""
    if sink is None:
        raise ValueError("sink must not be None")

    def sleep(millis: int) -> None:
        sink.append(int(millis))

    return sleep


def resolve(sleeper: Optional[Sleeper]) -> Sleeper:
    """Return ``sleeper`` or the no-op sleeper when it is None."""
    return sleeper if sleeper is not None else no_sleeper()
