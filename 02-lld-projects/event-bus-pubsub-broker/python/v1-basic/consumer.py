"""Consumer interface for subscribing to messages from a Broker."""

from abc import ABC, abstractmethod

from message import Message


class Consumer(ABC):
    """Subscriber callback interface for receiving messages from a Broker.

    In v1-basic, consume() runs synchronously on the publisher thread; asynchronous
    worker dispatch is deferred to v2.
    """

    @property
    @abstractmethod
    def consumer_id(self) -> str:
        """Unique non-blank identifier for this consumer instance."""

    @abstractmethod
    def consume(self, message: Message) -> None:
        """Process a single immutable message delivered by the broker."""
