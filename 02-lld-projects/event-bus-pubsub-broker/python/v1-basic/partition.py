"""Thread-safe append-only Partition log with monotonic zero-based offsets."""

import threading
from typing import List, Optional

from message import Message


class Partition:
    """Append-only in-memory log for a single topic partition.

    Each appended message receives a strictly monotonic zero-based offset equal to
    its log index, enabling late-joining or reconnecting consumer groups to replay
    retained messages from their last delivered offset.

    Time Complexity: O(1) amortized for append; O(K) for read_from where K is the
    number of returned messages.
    Space Complexity: O(N) where N is the number of retained messages.
    """

    def __init__(self, partition_id: int) -> None:
        if partition_id < 0:
            raise ValueError("Partition id must be non-negative")
        self._id = partition_id
        self._log: List[Message] = []
        self._lock = threading.RLock()

    @property
    def id(self) -> int:
        """Zero-based partition identifier."""
        return self._id

    def append(
        self,
        message_id: str,
        topic_name: str,
        payload: str,
        key: Optional[str],
        timestamp_millis: int,
    ) -> Message:
        """Atomically assign the next offset and append a new Message to the log."""
        with self._lock:
            offset = len(self._log)
            message = Message(
                id=message_id,
                topic_name=topic_name,
                payload=payload,
                key=key,
                timestamp_millis=timestamp_millis,
                partition_id=self._id,
                offset=offset,
            )
            self._log.append(message)
            return message

    def read_from(self, start_offset: int) -> List[Message]:
        """Return a snapshot list of all messages with offset >= start_offset."""
        if start_offset < 0:
            raise ValueError("Start offset must be non-negative")
        with self._lock:
            if start_offset >= len(self._log):
                return []
            return list(self._log[start_offset:])

    def size(self) -> int:
        """Return the number of messages currently retained in this partition."""
        with self._lock:
            return len(self._log)
