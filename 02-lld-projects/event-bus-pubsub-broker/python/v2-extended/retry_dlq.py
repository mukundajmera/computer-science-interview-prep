"""Retry with dead-letter routing on persistent failure (v2, spec item).

Builds on AcknowledgingConsumerGroup: a failed message is redelivered
by the next poll() until it succeeds or exhausts max_attempts, and is
then routed to a dead-letter partition (payload preserved, original
coordinates recorded) and acked so the group moves past the poison
message. Attempts are keyed by message id and cleared on resolution.

Cross-language: identical attempt/DLQ/ack semantics as the Java
v2-extended RetryingConsumerGroup.
"""
import threading
from dataclasses import dataclass
from typing import Dict, List, Optional

from consumer import Consumer
from manual_offset import AcknowledgingConsumerGroup
from message import Message
from partition import Partition


@dataclass(frozen=True)
class DeadLetter:
    """Record of a message routed to the dead-letter partition."""

    message_id: str
    original_topic: str
    original_partition_id: int
    original_offset: int
    attempts: int
    last_error: str


class RetryingConsumerGroup:
    """At-least-once group with bounded retries and dead-letter routing.

    poll() dispatches like the wrapped ack-group, but a consumer
    exception leaves the message un-acked for redelivery (a retry) until
    max_attempts is reached; then the message is appended to the given
    dead-letter partition, a DeadLetter record is kept, and the original
    offset is acked so later messages are not blocked behind it. If the
    dead-letter partition REJECTS the append (a BoundedPartition at
    capacity), the message is neither acked nor recorded: it stays
    pending and the batch stops, so a full DLQ blocks the group instead
    of silently losing messages.
    """

    def __init__(self, group_id: str, max_attempts: int) -> None:
        if max_attempts < 1:
            raise ValueError("max_attempts must be at least 1")
        self._group = AcknowledgingConsumerGroup(group_id)
        self._max_attempts = max_attempts
        self._attempts: Dict[str, int] = {}
        self._dead_letters: List[DeadLetter] = []
        # RLock: a consumer callback may read dead_letters() during poll().
        self._lock = threading.RLock()

    @property
    def group_id(self) -> str:
        return self._group.group_id

    @property
    def max_attempts(self) -> int:
        return self._max_attempts

    @property
    def group(self) -> AcknowledgingConsumerGroup:
        return self._group

    def add_consumer(self, consumer: Consumer) -> None:
        self._group.add_consumer(consumer)

    def get_consumers(self) -> List[Consumer]:
        return self._group.get_consumers()

    def committed_offset(self, partition_id: int) -> int:
        return self._group.committed_offset(partition_id)

    def dead_letters(self) -> List[DeadLetter]:
        """All messages routed to the dead-letter partition so far."""
        with self._lock:
            return list(self._dead_letters)

    def poll(
        self,
        partition: Partition,
        dlq_partition: Partition,
        max_messages: int = 1,
    ) -> int:
        """Dispatch up to max_messages with retry/dead-letter handling.

        Returns the number of messages successfully consumed this call.
        Stops at the first message that fails without exhausting its
        attempts (it will be redelivered, and order is preserved); a
        message exhausting max_attempts is dead-lettered and skipped.
        """
        if max_messages < 1:
            raise ValueError("max_messages must be at least 1")
        if dlq_partition is None:
            raise ValueError("dlq_partition must not be None")
        with self._lock:
            consumers = self._group.get_consumers()
            if not consumers:
                return 0
            next_offset = self._group.committed_offset(partition.id)
            pending = partition.read_from(next_offset)
            delivered = 0
            cursor = 0
            for message in pending:
                if delivered >= max_messages:
                    break
                target = consumers[cursor % len(consumers)]
                cursor += 1
                self._group.note_delivered(partition.id, message.offset)
                try:
                    target.consume(message)
                except Exception as exc:
                    attempts = self._attempts.get(message.id, 0) + 1
                    self._attempts[message.id] = attempts
                    if attempts >= self._max_attempts:
                        if not self._dead_letter(dlq_partition, message,
                                                 attempts, exc):
                            # DLQ full (bounded partition rejected the
                            # append): NOT acked, NOT recorded - the
                            # message stays pending and the batch stops,
                            # so nothing is silently lost.
                            break
                        self._group.ack(partition.id, message.offset)
                        self._attempts.pop(message.id, None)
                        continue
                    break  # retry later; preserve order behind it
                self._attempts.pop(message.id, None)
                self._group.ack(partition.id, message.offset)
                delivered += 1
            return delivered

    def _dead_letter(
        self,
        dlq_partition,
        message: Message,
        attempts: int,
        error: Exception,
    ) -> bool:
        """Route to the dead-letter partition; False when the DLQ
        rejected the append (a BoundedPartition at capacity), in which
        case nothing is recorded."""
        # Dead-letter topic naming convention: "<original topic>.DLQ".
        appended = dlq_partition.append(
            message_id=message.id,
            topic_name="{}.DLQ".format(message.topic_name),
            payload=message.payload,
            key=message.key,
            timestamp_millis=message.timestamp_millis,
        )
        if appended is None:
            return False
        self._dead_letters.append(DeadLetter(
            message_id=message.id,
            original_topic=message.topic_name,
            original_partition_id=message.partition_id,
            original_offset=message.offset,
            attempts=attempts,
            last_error="{}: {}".format(type(error).__name__, error),
        ))
        return True
