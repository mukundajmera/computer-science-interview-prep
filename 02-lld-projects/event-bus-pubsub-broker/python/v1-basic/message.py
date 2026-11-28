"""Immutable message value object for the v1-basic Event Bus / Pub-Sub Broker."""

from dataclasses import dataclass
from typing import Optional


@dataclass(frozen=True)
class Message:
    """Immutable event record stored in a Partition and delivered to consumers.

    Immutability allows the same Message instance to be safely broadcast across
    multiple consumer groups and concurrent publisher threads without copying.

    Time Complexity: O(1) for construction and attribute access.
    Space Complexity: O(1) excluding payload and key string sizes.
    """

    id: str
    topic_name: str
    payload: str
    key: Optional[str]
    timestamp_millis: int
    partition_id: int
    offset: int

    def __post_init__(self) -> None:
        if not self.id or not self.id.strip():
            raise ValueError("Message id must not be empty or blank")
        if not self.topic_name or not self.topic_name.strip():
            raise ValueError("Topic name must not be empty or blank")
        if self.payload is None:
            raise ValueError("Payload must not be None")
        if self.partition_id < 0:
            raise ValueError("Partition id must be non-negative")
        if self.offset < 0:
            raise ValueError("Offset must be non-negative")
