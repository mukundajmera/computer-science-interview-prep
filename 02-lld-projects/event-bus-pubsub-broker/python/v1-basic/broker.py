"""Central in-memory Pub-Sub Broker mediating topics, producers, and consumer groups."""

import threading
import time
from typing import Callable, Dict, List, Optional

from consumer import Consumer
from consumer_group import ConsumerGroup
from message import Message
from partition_strategy import KeyHashPartitionStrategy, PartitionStrategy
from topic import Topic


def _system_clock_millis() -> int:
    return int(time.time() * 1000)


class Broker:
    """In-memory Event Bus / Pub-Sub Broker (v1-basic).

    In v1-basic, publish() appends to the chosen partition and dispatches
    synchronously on the caller thread for deterministic testing without sleeps.
    Asynchronous worker-pool dispatch is deferred to v2.

    Supports both constructor injection (recommended for tests with a fake clock)
    and a resettable default singleton via get_instance() / reset_instance().

    Time Complexity: O(1) topic create/lookup; O(T log T) for list_topics();
    O(G) per publish where G is the number of consumer groups on the topic.
    Space Complexity: O(T * P + M + G * C) across topics, partitions, messages, and consumers.
    """

    SOLO_GROUP_PREFIX = "__solo__:"
    _instance: Optional["Broker"] = None
    _instance_lock = threading.Lock()

    def __init__(self, clock: Optional[Callable[[], int]] = None) -> None:
        self._clock: Callable[[], int] = clock if clock is not None else _system_clock_millis
        self._topics: Dict[str, Topic] = {}
        self._groups_by_topic: Dict[str, Dict[str, ConsumerGroup]] = {}
        self._state_lock = threading.RLock()
        self._seq_lock = threading.Lock()
        self._message_sequence = 0

    @classmethod
    def get_instance(cls) -> "Broker":
        """Return the process-wide default Broker singleton."""
        if cls._instance is None:
            with cls._instance_lock:
                if cls._instance is None:
                    cls._instance = cls()
        return cls._instance

    @classmethod
    def reset_instance(cls) -> None:
        """Clear the default Broker singleton so tests start from clean state."""
        with cls._instance_lock:
            cls._instance = None

    def create_topic(
        self,
        topic_name: str,
        partition_count: int,
        strategy: Optional[PartitionStrategy] = None,
    ) -> Topic:
        """Create a new topic with partition_count partitions and optional strategy.

        Defaults to KeyHashPartitionStrategy (CRC-32 with round-robin null-key fallback).
        """
        chosen_strategy = strategy if strategy is not None else KeyHashPartitionStrategy()
        topic = Topic(topic_name, partition_count, chosen_strategy)
        with self._state_lock:
            if topic_name in self._topics:
                raise ValueError("Topic already exists: " + topic_name)
            self._topics[topic_name] = topic
            self._groups_by_topic[topic_name] = {}
        return topic

    def list_topics(self) -> List[str]:
        """Return a sorted list of all active topic names."""
        with self._state_lock:
            return sorted(self._topics.keys())

    def delete_topic(self, topic_name: str) -> bool:
        """Delete a topic and detach its consumer groups; return True if it existed."""
        if not topic_name:
            return False
        with self._state_lock:
            existed = self._topics.pop(topic_name, None) is not None
            self._groups_by_topic.pop(topic_name, None)
            return existed

    def get_topic(self, topic_name: str) -> Topic:
        """Look up an existing topic by name or raise ValueError."""
        with self._state_lock:
            topic = self._topics.get(topic_name)
        if topic is None:
            raise ValueError("Topic does not exist: " + str(topic_name))
        return topic

    def publish(
        self,
        topic_name: str,
        payload: str,
        key: Optional[str] = None,
    ) -> Message:
        """Append a message to the selected partition and synchronously dispatch
        pending messages from that partition to all subscribed consumer groups.
        """
        topic = self.get_topic(topic_name)
        with self._seq_lock:
            self._message_sequence += 1
            message_id = "msg-" + str(self._message_sequence)
        timestamp_millis = self._clock()
        message = topic.publish(
            message_id=message_id,
            payload=payload,
            key=key,
            timestamp_millis=timestamp_millis,
        )

        with self._state_lock:
            topic_groups = self._groups_by_topic.get(topic_name)
            groups_snapshot = list(topic_groups.values()) if topic_groups is not None else []

        partition = topic.get_partition(message.partition_id)
        for group in groups_snapshot:
            group.deliver_pending(partition)
        return message

    def subscribe(
        self,
        topic_name: str,
        consumer: Consumer,
        group_id: Optional[str] = None,
    ) -> None:
        """Subscribe a consumer to topic_name and deliver any unread retained backlog.

        If group_id is omitted, the consumer is placed in its own dedicated solo group
        so it receives every message (broadcast semantics).
        """
        if consumer is None or not consumer.consumer_id or not consumer.consumer_id.strip():
            raise ValueError("Consumer and consumer_id must not be empty or blank")
        resolved_group_id = (
            group_id
            if group_id is not None
            else self.SOLO_GROUP_PREFIX + consumer.consumer_id
        )
        with self._state_lock:
            topic = self._topics.get(topic_name)
            if topic is None:
                raise ValueError("Topic does not exist: " + str(topic_name))
            topic_groups = self._groups_by_topic.setdefault(topic_name, {})
            group = topic_groups.get(resolved_group_id)
            if group is None:
                group = ConsumerGroup(resolved_group_id)
                topic_groups[resolved_group_id] = group
            group.add_consumer(consumer)

        for partition in topic.partitions:
            group.deliver_pending(partition)

    def unsubscribe(
        self,
        topic_name: str,
        consumer_id: str,
        group_id: Optional[str] = None,
    ) -> bool:
        """Unsubscribe consumer_id from group_id (or its solo group if group_id is None)."""
        if not topic_name or not consumer_id:
            return False
        resolved_group_id = (
            group_id
            if group_id is not None
            else self.SOLO_GROUP_PREFIX + consumer_id
        )
        with self._state_lock:
            topic_groups = self._groups_by_topic.get(topic_name)
            if topic_groups is None:
                return False
            group = topic_groups.get(resolved_group_id)
            if group is None:
                return False
        return group.remove_consumer(consumer_id)
